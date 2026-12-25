package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

/** Tree and table adapters share the same keyed virtual viewport. */
public final class DataViews {
    private DataViews() {}
    public record Column<T>(String title, float width, Consumer<T> draw, Comparator<T> order) {
        public Column {
            Objects.requireNonNull(title);
            Objects.requireNonNull(draw);
            if (!(width > 0 && Float.isFinite(width))) throw new IllegalArgumentException("Positive column width required");
        }
        public static <T> Column<T> text(String title, float width, Function<T,String> value) {
            return new Column<>(title, width, item -> Ui.text(value.apply(item)).truncateMiddle()
                    .style(S.maxWidth(width)), Comparator.comparing(value, String.CASE_INSENSITIVE_ORDER));
        }
    }
    public record Branch<T,K>(T item, K key, int depth, boolean expandable) {}
    private record Pending<T>(T item, int depth) {}
    private static <T,K> List<Branch<T,K>> flatten(List<T> roots, Function<T,K> key,
            Function<T,List<T>> children, Set<K> expanded, Comparator<T> order) {
        var work = new ArrayDeque<Pending<T>>();
        push(work, roots, 0, order);
        var rows = new ArrayList<Branch<T,K>>();
        var seen = new HashSet<K>();
        while (!work.isEmpty()) {
            var next = work.pop();
            K id = key.apply(next.item);
            if (!seen.add(id)) continue;
            List<T> sub = children.apply(next.item);
            boolean more = sub != null && !sub.isEmpty();
            rows.add(new Branch<>(next.item,id,next.depth,more));
            if (more && expanded.contains(id)) push(work,sub,next.depth+1,order);
        }
        return rows;
    }
    private static <T> void push(Deque<Pending<T>> work, List<T> rows, int depth, Comparator<T> order) {
        List<T> ordered = order == null ? rows : rows.stream().sorted(order).toList();
        for (T item : ordered.reversed()) work.push(new Pending<>(item,depth));
    }
    private static <K> void toggle(Signal<Set<K>> expanded, K id) {
        var next = new LinkedHashSet<>(expanded.peek());
        if (!next.remove(id)) next.add(id);
        expanded.set(Set.copyOf(next));
    }
    private static <T,K> void indent(Branch<T,K> branch, Signal<Set<K>> expanded) {
        Ui.box().style(S.width(branch.depth*10), S.height(1));
        if (branch.expandable)
            Ui.button(() -> Component.literal(expanded.get().contains(branch.key) ? "−" : "+"))
                    .style(S.size(16,16), S.padding(3)).expanded(() -> expanded.get().contains(branch.key))
                    .onClick(() -> toggle(expanded,branch.key));
        else Ui.box().style(S.width(16),S.height(1));
    }
    public static <T,K> VirtualList<Branch<T,K>,K> tree(Supplier<List<T>> roots, Function<T,K> key,
            Function<T,List<T>> children, Signal<Set<K>> expanded, Consumer<T> render) {
        return Ui.list(() -> flatten(roots.get(), key, children, expanded.get(), null), Branch::key,
                branch -> Ui.row().style(S.align(Align.CENTER)).children(() -> {
                    indent(branch,expanded);
                    render.accept(branch.item);
                }));
    }
    public static final class Table<T,K> extends Container {
        private final Signal<Integer> sort = new Signal<>(0);
        private VirtualList<Branch<T,K>,K> body;
        private final List<Column<T>> columns;
        public Table(Supplier<List<T>> rows, Function<T,K> key, Function<T,List<T>> children,
                     Signal<Set<K>> expanded, List<Column<T>> columns) {
            super(Flow.COLUMN);
            this.columns = List.copyOf(columns);
            if (columns.isEmpty()) throw new IllegalArgumentException("At least one column required");
            float width = (float)columns.stream().mapToDouble(Column::width).sum();
            baseStyle(S.size(width,140),S.clip(true));
            children(() -> {
                Ui.row().children(() -> {
                    for (int i = 0; i < this.columns.size(); i++) {
                        int index = i;
                        Column<T> col = this.columns.get(i);
                        Ui.button(() -> Component.literal(col.title + (Math.abs(sort.get()) != index+1
                                ? "" : sort.get() > 0 ? " ↑" : " ↓")))
                                .style(S.size(col.width,18),S.padding(4)).disabled(col.order == null)
                                .onClick(() -> sortBy(index, sort.peek() == index+1));
                    }
                });
                body = Ui.list(() -> flatten(rows.get(), key, children, expanded.get(), comparator()), Branch::key,
                        branch -> Ui.row().children(() -> {
                            for (int j=0;j<this.columns.size();j++) {
                                int index = j;
                                Column<T> col = this.columns.get(j);
                                Ui.row().style(S.size(col.width,20),S.clip(true),S.align(Align.CENTER)).children(() -> {
                                    if (index == 0 && branch.depth >= 0 && (branch.expandable || branch.depth > 0))
                                        indent(branch,expanded);
                                    col.draw.accept(branch.item);
                                });
                            }
                        }));
                body.style(S.width(Length.FILL), S.height(Length.FILL));
            });
        }
        private Comparator<T> comparator() {
            int i = sort.get();
            if (i == 0) return null;
            Comparator<T> c = columns.get(Math.abs(i)-1).order;
            return i > 0 ? c : c.reversed();
        }
        public void sortBy(int index, boolean descending) {
            if (columns.get(index).order == null) return;
            sort.set((index+1)*(descending ? -1 : 1));
        }
        public VirtualList<Branch<T,K>,K> body() { return body; }
        public Table<T,K> select(Signal<K> selected) { body.select(selected); return this; }
    }
}
