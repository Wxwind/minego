package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;

import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

import top.wxwind.minego.runtime.UiRuntime;
import top.wxwind.minego.runtime.Cleanup;

/** Fixed-height rows. Only visible cells plus one row of overscan are mounted. */
public final class VirtualList<T,K> extends ScrollView {
    private record Cell<T>(T value, Node node) {}
    private final UiRuntime rt = Ui.current();
    private final Function<T,K> key;
    private final Consumer<T> render;
    private Surface surface;
    private List<T> data = List.of();
    private float cellWidth, rowHeight = 20;
    private int columns = 1;
    private Signal<K> selected;
    public VirtualList(Supplier<? extends List<T>> items, Function<T,K> key, Consumer<T> render) {
        this.key = key;
        this.render = render;
        rt.children(this, () -> surface = new Surface());
        new Binding<>(owner(), items::get, values -> {
            Set<K> seen = new HashSet<>();
            List<T> next = new ArrayList<>();
            for (T item : values) if (seen.add(key.apply(item))) next.add(item);
            data = List.copyOf(next);
            surface.relayout();
        }, null);
    }
    public VirtualList<T,K> rowHeight(float h) { return cellSize(0,h); }
    public VirtualList<T,K> cellSize(float w, float h) {
        if (!(w >= 0 && h > 0 && Float.isFinite(w+h))) throw new IllegalArgumentException("Invalid cell size");
        cellWidth = w; rowHeight = h; surface.relayout(); return this;
    }
    public VirtualList<T,K> select(Signal<K> value) {
        selected = value;
        surface.reset();
        return this;
    }
    public int mountedCount() { return surface.live.size(); }
    public int itemCount() { return data.size(); }
    public int columnCount() { return columns; }
    public Node mounted(K id) { Cell<T> c = surface.live.get(id); return c == null ? null : c.node; }
    public void scrollToIndex(int i) {
        if (i >= 0 && i < data.size()) scrollTo((i / columns)*rowHeight);
    }
    @Override protected boolean managesChildren() { return true; }
    @Override public boolean focusable() { return interactive() && (selected != null || super.focusable()); }
    @Override public boolean keyPressed(int keyCode, int scan, int modifiers) {
        if (selected == null || modifiers != 0 || data.isEmpty()) return super.keyPressed(keyCode, scan, modifiers);
        int index = -1;
        for (int i=0; i<data.size(); i++) if (Objects.equals(key.apply(data.get(i)),selected.peek())) { index=i; break; }
        int next = switch (keyCode) {
            case 268 -> 0;
            case 269 -> data.size()-1;
            case 264 -> index < 0 ? 0 : index+columns;
            case 265 -> index-columns;
            case 262 -> index+1;
            case 263 -> index-1;
            default -> Integer.MIN_VALUE;
        };
        if (next == Integer.MIN_VALUE) return super.keyPressed(keyCode, scan, modifiers);
        next = Math.clamp(next,0,data.size()-1);
        choose(key.apply(data.get(next)));
        float y = (next/columns)*rowHeight;
        if (y < offset()) scrollTo(y);
        else if (y+rowHeight > offset()+bounds().height()) scrollTo(y+rowHeight-bounds().height());
        return true;
    }
    private void choose(K id) {
        if (selected == null || Objects.equals(id,selected.peek())) return;
        selected.set(id);
        setChanged();
    }
    private final class Surface extends Node {
        private Map<K, Cell<T>> live = new LinkedHashMap<>();
        void reset() {
            for (Node child : children()) child.close();
            live.clear();
            relayout();
        }
        @Override protected boolean managesChildren() { return true; }
        private int count(float w) {
            return cellWidth == 0 || !Float.isFinite(w) ? 1 : Math.max(1, (int)(w/cellWidth));
        }
        @Override protected Size measureContent(Constraints c) {
            int n = count(c.maxWidth());
            return new Size(Float.isFinite(c.maxWidth()) ? c.maxWidth() : Math.max(1,cellWidth),
                    c.height(Math.ceilDiv(data.size(),n)*rowHeight));
        }
        @Override protected void arrangeChildren(Rect area) {
            columns = count(area.width());
            int first = Math.max(0,(int)Math.floor(offset()/rowHeight)-1)*columns;
            int end = Math.min(data.size(), ((int)Math.ceil((offset()+VirtualList.this.bounds().height())/rowHeight)+1)*columns);
            Map<K,Cell<T>> next = new LinkedHashMap<>();
            List<Node> staged = new ArrayList<>();
            try {
                for (int i=first; i<end; i++) {
                    T item = data.get(i);
                    K id = key.apply(item);
                    Cell<T> cell = live.get(id);
                    if (cell == null || !Objects.equals(cell.value,item) || !cell.node.valid()) {
                        rt.children(this, () -> {
                            Container holder = Ui.box();
                            staged.add(holder);
                            if (selected != null) holder.onClick(() -> { VirtualList.this.focus(true); choose(id); })
                                    .focusable(false).checked(() -> Objects.equals(selected.get(),id))
                                    .themedStyle(t -> S.of(S.checked(S.background(t.hover()))));
                            rt.owned(holder.owner(),holder,() -> render.accept(item));
                        });
                        cell = new Cell<>(item, staged.getLast());
                    }
                    next.put(id,cell);
                }
            } catch (RuntimeException | Error failure) {
                Cleanup cleanup = new Cleanup();
                staged.forEach(n -> cleanup.attempt(n::close));
                cleanup.suppressOn(failure);
                throw failure;
            }
            Cleanup cleanup = new Cleanup();
            live.forEach((k,c) -> { if (next.get(k) != c) cleanup.attempt(c.node::close); });
            live = next;
            List<Node> order = next.values().stream().map(Cell::node).toList();
            if (!children().equals(order)) reorder(order);
            float width = area.width()/columns;
            int i = first;
            for (Cell<T> cell : next.values()) {
                int col = i%columns;
                cell.node.arrange(new Rect(area.x()+(rtl()?columns-1-col:col)*width,
                        area.y()+(i/columns)*rowHeight,width,rowHeight));
                i++;
            }
            cleanup.finish();
        }
    }
}
