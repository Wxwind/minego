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
    public static final class Column<T> {
        private final String title;
        private final float width;
        private final Consumer<T> draw;
        private final Comparator<T> order;
        private String id;
        private float min=0,max=Float.MAX_VALUE;
        private boolean fixed,frozen,rowHeader,sortable;
        private Align align=Align.START;
        public Column(String title,float width,Consumer<T> draw,Comparator<T> order) {
            this.title=Objects.requireNonNull(title);
            this.draw=Objects.requireNonNull(draw);
            if (!(width>=0 && Float.isFinite(width))) throw new IllegalArgumentException("Invalid column width");
            this.width=width;
            this.order=order;
            sortable=order!=null;
            id=title;
        }
        public String title() { return title; }
        public String id() { return id; }
        public float width() { return width; }
        public Comparator<T> order() { return order; }
        public Consumer<T> draw() { return draw; }
        public Column<T> id(String name) { id=name.isEmpty()?title:name; return this; }
        public Column<T> minWidth(float px) { min=Math.max(0,px); return this; }
        public Column<T> maxWidth(float px) { max=px<=0?Float.MAX_VALUE:px; return this; }
        public Column<T> fixed(boolean on) { fixed=on; return this; }
        public Column<T> frozen(boolean on) { frozen=on; return this; }
        public Column<T> rowHeader(boolean on) { rowHeader=on; return this; }
        public Column<T> sortable(boolean on) { sortable=on; return this; }
        public Column<T> align(Align value) { align=value; return this; }
        private float clamp(float v) { return Math.clamp(v,min,Math.max(min,max)); }
        public static <T> Column<T> text(String title, float width, Function<T,String> value) {
            return new Column<>(title, width, item -> Ui.text(value.apply(item)).truncateMiddle(), Comparator.comparing(value, String.CASE_INSENSITIVE_ORDER));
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
    private static <T,K> void indent(Branch<T,K> branch, Signal<Set<K>> expanded,float indent) {
        Ui.box().style(S.width(branch.depth*indent), S.height(1));
        if (branch.expandable)
            Ui.button(() -> Component.literal(expanded.get().contains(branch.key) ? "−" : "+"))
                    .style(S.size(16,16), S.padding(3)).expanded(() -> expanded.get().contains(branch.key))
                    .onClick(() -> toggle(expanded,branch.key));
        else Ui.box().style(S.width(16),S.height(1));
    }
    public static <T,K> VirtualList<Branch<T,K>,K> tree(Supplier<List<T>> roots, Function<T,K> key,
            Function<T,List<T>> children, Signal<Set<K>> expanded, Consumer<T> render) {
        var list=Ui.list(() -> flatten(roots.get(),key,children,expanded.get(),null),Branch::key,
                (Branch<T,K> branch) -> render.accept(branch.item));
        list.tree((branch,width) -> indent(branch,expanded,width),expanded);
        return list;
    }
    public record TableLayout(List<String> order,Map<String,Float> widths) {
        public TableLayout { order=List.copyOf(order); widths=Map.copyOf(widths); }
    }
    public record SortOrder(int column,boolean descending) {}
    public record ColumnRange(String from,String to) {}
    public record CellsStyle(int cell,int cellText,int row,int stripe) {}
    @FunctionalInterface public interface CellMenu<T> { void fill(Menu menu,T item,int column); }
    public static final class Table<T,K> extends Container {
        private final Signal<List<SortOrder>> order=new Signal<>(List.of());
        private final Signal<Set<K>> expanded;
        private final VirtualList<Branch<T,K>,K> body;
        private final List<Column<T>> original;
        private List<Column<T>> columns;
        private Signal<TableLayout> layout;
        private final Signal<Integer> layoutRevision=new Signal<>(0);
        private final float[] positions;
        private final Strip heading;
        private final top.wxwind.minego.runtime.UiRuntime runtime=Ui.current();
        private Signal<SortOrder> external;
        private Signal<List<SortOrder>> externalMany;
        private Signal<ColumnRange> range;
        private CellsStyle colors;
        private BiConsumer<Menu,Integer> headerMenu;
        private BiConsumer<Node,Integer> headerCell;
        private CellMenu<T> cellMenu;
        private boolean virtual;
        private int frozen;
        private boolean explicitFrozen;
        private Map<String,Float> widths=Map.of();
        private long edgeTime=-1;
        private int edgeColumn=-1;
        private void sizeColumns(float room) {
            int n=columns.size(),count=0;
            float[] sizes=new float[n];
            for (int i=0;i<n;i++) {
                Column<T> c=columns.get(i);
                float v=widths.getOrDefault(c.id,c.width);
                if (v<=0 || !Float.isFinite(v)) { count++; sizes[i]=-1; }
                else { sizes[i]=c.clamp(v); room-=sizes[i]; }
            }
            while (count>0) {
                float share=Math.max(0,room/count);
                int before=count;
                for (int i=0;i<n;i++) if (sizes[i]<0) {
                    float size=columns.get(i).clamp(share);
                    if (size!=share) { sizes[i]=size; room-=size; count--; }
                }
                if (before==count) {
                    for (int i=0;i<n;i++) if (sizes[i]<0) sizes[i]=share;
                    break;
                }
            }
            for (int i=0;i<n;i++) positions[i+1]=positions[i]+sizes[i];
        }
        @Override protected void arrangeChildren(top.wxwind.minego.layout.Rect area) {
            sizeColumns(area.width());
            body.rowWidth(positions[columns.size()]);
            super.arrangeChildren(area);
        }
        private void pinColumns() {
            if (explicitFrozen) return;
            frozen=0;
            while (frozen<columns.size() && columns.get(frozen).frozen) frozen++;
        }
        private float height=20, indent=16;
        private Consumer<Branch<T,K>> prefix;
        public Table(Supplier<List<T>> rows, Function<T,K> key, Function<T,List<T>> children,
                     Signal<Set<K>> expanded, List<Column<T>> columns) {
            super(Flow.COLUMN);
            original=this.columns=List.copyOf(columns);
            this.expanded=expanded;
            if (columns.isEmpty()) throw new IllegalArgumentException("At least one column required");
            positions=new float[columns.size()+1];
            for (int i=0;i<columns.size();i++) positions[i+1]=positions[i]+columns.get(i).width();
            float width=positions[columns.size()];
            pinColumns();
            if (columns.stream().map(Column::id).distinct().count()!=columns.size())
                throw new IllegalArgumentException("Column IDs must be unique");
            baseStyle(S.width(columns.stream().anyMatch(c -> c.width==0)?Length.FILL:Length.px(width)),S.height(140),S.clip(true));
            List<Strip> head=new ArrayList<>();
            children(() -> head.add(new Strip(null)));
            heading=head.getFirst();
            heading.style(S.width(Length.FILL),S.height(18),S.clip(true));
            body=makeBody(rows,key,children);
            body.rowHeight(height).rowWidth(width).style(S.width(Length.FILL),S.height(Length.FILL));
            body.onKey(this::cellKey);
            body.onSideScroll=heading::relayout;
            body.editorRoot(row -> {
                if (range==null || range.peek()==null) return row;
                int i=column(range.peek().to);
                for (Node cell:row.children().getFirst().children()) if (Objects.equals(cell.key(),i)) return cell;
                return null;
            });
        }
        private VirtualList<Branch<T,K>,K> makeBody(Supplier<List<T>> rows,Function<T,K> key,Function<T,List<T>> children) {
            var result=new ArrayList<VirtualList<Branch<T,K>,K>>();
            children(() -> result.add(Ui.list(() -> flatten(rows.get(),key,children,expanded.get(),comparator()),
                    Branch::key,branch -> new Strip(branch).style(S.width(Length.FILL),S.height(height)))));
            return result.getFirst();
        }
        private Comparator<T> comparator() {
            layoutRevision.get();
            Comparator<T> result=null;
            for (SortOrder by : order.get()) {
                if (by.column<0 || by.column>=columns.size()) continue;
                Comparator<T> c=original.get(by.column).order;
                if (c==null) continue;
                if (by.descending) c=c.reversed();
                result=result==null?c:result.thenComparing(c);
            }
            return result;
        }
        private String arrow(int i) {
            List<SortOrder> sorted=order.get();
            for (int n=0;n<sorted.size();n++) {
                SortOrder by=sorted.get(n);
                if (by.column==original.indexOf(columns.get(i)))
                    return (by.descending?" ↓":" ↑")+(sorted.size()>1?String.valueOf(n+1):"");
            }
            return "";
        }
        private void publishSort(List<SortOrder> next) {
            order.set(List.copyOf(next));
            if (externalMany!=null) externalMany.set(order.peek());
            if (external!=null) external.set(next.isEmpty()?null:next.getFirst());
        }
        public Table<T,K> sort(Signal<SortOrder> value) {
            external=value;
            if (externalMany!=null) publishSort(order.peek());
            new top.wxwind.minego.reactive.Binding<>(owner(),value::get,v -> {
                if (external!=value || Objects.equals(v,order.peek().isEmpty()?null:order.peek().getFirst())) return;
                publishSort(v==null?List.of():List.of(v));
            });
            return this;
        }
        public Table<T,K> sortBy(Signal<List<SortOrder>> value) {
            externalMany=value;
            new top.wxwind.minego.reactive.Binding<>(owner(),value::get,v -> {
                if (externalMany==value) publishSort(v);
            });
            return this;
        }
        private void clickColumn(int index) {
            if (columns.get(index).rowHeader) { body.keyPressed(65,0,2); selectAllColumns(); return; }
            if (!columns.get(index).sortable) return;
            int source=original.indexOf(columns.get(index));
            boolean add=externalMany!=null && (runtime.modifiers()&11)!=0;
            List<SortOrder> next=new ArrayList<>(order.peek());
            for (int n=0;n<next.size();n++) if (next.get(n).column==source) {
                if (!add) { sortBy(index,!next.get(n).descending); return; }
                if (next.get(n).descending) next.remove(n);
                else next.set(n,new SortOrder(source,true));
                publishSort(next);
                return;
            }
            if (!add) next.clear();
            next.add(new SortOrder(source,false));
            publishSort(next);
        }
        public void sortBy(int index,boolean descending) {
            if (columns.get(index).sortable && !columns.get(index).rowHeader)
                publishSort(List.of(new SortOrder(original.indexOf(columns.get(index)),descending)));
        }
        private int column(String name) {
            for (int i=0;i<columns.size();i++) if (columns.get(i).id.equals(name)) return i;
            return -1;
        }
        public List<String> selectedColumns() {
            if (range==null || range.get()==null) return List.of();
            int a=column(range.get().from),b=column(range.get().to);
            if (a<0 || b<0) return List.of();
            return columns.subList(Math.min(a,b),Math.max(a,b)+1).stream().map(Column::id).toList();
        }
        public void selectColumns(String from,String to) {
            if (range!=null && column(from)>=0 && column(to)>=0) range.set(new ColumnRange(from,to));
        }
        public boolean cellSelected(K key,int col) {
            return body.chosen(key) && selectedColumns().contains(columns.get(col).id);
        }
        private void selectAllColumns() {
            selectColumns(columns.getFirst().id,columns.getLast().id);
        }
        private void chooseColumn(int i,boolean extend) {
            if (columns.get(i).rowHeader) { selectAllColumns(); return; }
            String to=columns.get(i).id;
            selectColumns(extend && range.peek()!=null ? range.peek().from : to,to);
            if (i>=frozen) {
                float x=body.offsetX();
                if (positions[i]<x+positions[frozen]) x=positions[i]-positions[frozen];
                else if (positions[i+1]>x+body.viewport().width()) x=positions[i+1]-body.viewport().width();
                body.scrollTo(x,body.offset());
            }
        }
        private boolean cellKey(Node.KeyEvent event) {
            if (range==null || event.key()!=262 && event.key()!=263) return false;
            int i=range.peek()==null?-1:column(range.peek().to);
            chooseColumn(Math.clamp(i+(event.key()==262 != rtl()?1:-1),0,columns.size()-1),(event.modifiers()&1)!=0);
            return true;
        }
        private final class Strip extends Container {
            private final Branch<T,K> branch;
            private final Map<Integer,Node> cells=new HashMap<>();
            Strip(Branch<T,K> branch) { super(Flow.BOX); this.branch=branch; }
            void clear() { cells.values().forEach(Node::close); cells.clear(); relayout(); }
            @Override protected void arrangeChildren(top.wxwind.minego.layout.Rect area) {
                float x=body.offsetX(), width=branch==null?area.width():body.viewport().width();
                int first=0,last=columns.size();
                if (virtual) {
                    int start=Arrays.binarySearch(positions,x+positions[frozen]);
                    first=Math.max(frozen,start<0?-start-2:start);
                    int end=Arrays.binarySearch(positions,x+width);
                    last=Math.min(last,end<0?-end-1:end);
                }
                final int lo=first,hi=last;
                cells.entrySet().removeIf(e -> {
                    int i=e.getKey();
                    if (i<frozen || i>=lo && i<hi) return false;
                    e.getValue().close();
                    return true;
                });
                List<Node> order=new ArrayList<>();
                for (int i=Math.max(frozen,first);i<last;i++) placeCell(area,i,order);
                for (int i=0;i<frozen;i++) placeCell(area,i,order);
                if (!children().equals(order)) reorder(order);
            }
            void placeCell(top.wxwind.minego.layout.Rect area,int i,List<Node> order) {
                Node cell=cells.get(i);
                if (cell==null) {
                    runtime.children(this,() -> cells.put(i,makeCell(i)));
                    cell=cells.get(i);
                }
                order.add(cell);
                float w=positions[i+1]-positions[i];
                float x=positions[i]+(i<frozen?body.offsetX():0)-(branch==null?body.offsetX():0);
                cell.arrange(new top.wxwind.minego.layout.Rect(rtl()?area.right()-x-w:area.x()+x,area.y(),w,area.height()));
            }
            Node makeCell(int i) {
                Column<T> col=columns.get(i);
                if (branch==null) {
                    Node cell=Ui.button(() -> Component.literal(col.title+arrow(i))).style(S.padding(4),S.clip(true));
                    boolean[] resize={false},moved={false};
                    float[] start={0};
                    cell.onPointer(e -> {
                        if (e.button()!=0) return;
                        if (e.kind()==PointerKind.PRESS) {
                            resize[0]=rtl()?e.x()<4:e.x()>=cell.bounds().width()-4;
                            start[0]=e.window().x();
                            moved[0]=false;
                        } else if (e.kind()==PointerKind.RELEASE) {
                            float delta=(e.window().x()-start[0])*(rtl()?-1:1);
                            moved[0]=Math.abs(delta)>=4;
                            if (!moved[0]) {
                                if (resize[0] && edgeColumn==i && runtime.now()-edgeTime<500_000_000L) {
                                    fitColumn(i);
                                    edgeColumn=-1;
                                } else if (resize[0]) { edgeTime=runtime.now(); edgeColumn=i; }
                                return;
                            }
                            if (resize[0]) resizeColumn(i,Math.max(12,cell.bounds().width()+delta));
                            else {
                                float center=(positions[i]+positions[i+1])/2+delta;
                                int dest=0;
                                while (dest<columns.size() && center>(positions[dest]+positions[dest+1])/2) dest++;
                                moveColumn(i,dest);
                            }
                        }
                    }).onClick(() -> {
                        if (!moved[0] && !resize[0]) clickColumn(i);
                        resize[0]=moved[0]=false;
                    });
                    if (headerMenu!=null) cell.contextMenu(m -> headerMenu.accept(m,i));
                    if (headerCell!=null) headerCell.accept(cell,i);
                    return cell;
                }
                Node cell=Ui.row().style(S.clip(true),S.align(Align.CENTER));
                cell.key(i).style(S.justify(col.align==Align.CENTER?Justify.CENTER:col.align==Align.END?Justify.END:Justify.START));
                if (i<frozen) cell.themedStyle(t -> S.of(S.background(t.background())));
                if (range!=null) {
                    cell.checked(() -> cellSelected(branch.key,i)).themedStyle(t -> S.of(
                            S.background(i<frozen?t.background():colors!=null && body.index(branch.key)%2==1 && !body.chosen(branch.key)?colors.stripe:0),S.checked(S.background(colors==null || colors.cell==0?t.accent():colors.cell),
                                    S.textColor(colors==null || colors.cellText==0?t.accentText():colors.cellText))));
                    cell.onPointer(e -> {
                        if (e.button()!=0) return;
                        if (e.kind()==PointerKind.PRESS) {
                            body.focus(true);
                            body.choose(body.index(branch.key),e.modifiers(),false);
                            chooseColumn(i,(e.modifiers()&1)!=0);
                        } else if (e.kind()==PointerKind.MOVE && body.itemCount()>0) {
                            body.dragEdge(branch.key,e.window(),() -> {
                            body.extendTo(body.at(e.window()));
                            float pos=body.windowToLocal(e.window().x(),e.window().y()).x();
                            if (rtl()) pos=body.viewport().width()-pos;
                            if (pos>=positions[frozen]) pos+=body.offsetX();
                            int n=Arrays.binarySearch(positions,pos);
                            chooseColumn(Math.clamp(n<0?-n-2:n,0,columns.size()-1),true);
                            });
                        } else body.stopEdge();
                    });
                }
                if (cellMenu!=null) cell.contextMenu(m -> cellMenu.fill(m,branch.item,i))
                        .onMenuPress(p -> {
                            if (range==null) body.menuChoose(branch.key);
                            else if (!body.keepsMenuSelection() && !cellSelected(branch.key,i)) {
                                body.choose(body.index(branch.key),0,false);
                                chooseColumn(i,false);
                            }
                        });
                cell.children(() -> {
                    if (i==0 && (branch.expandable || branch.depth>0)) {
                        if (prefix!=null) prefix.accept(branch);
                        else DataViews.indent(branch,expanded,indent);
                    }
                    col.draw.accept(branch.item);
                });
                return cell;
            }
        }
        public VirtualList<Branch<T,K>,K> body() { return body; }
        public Table<T,K> columns(Signal<TableLayout> state) {
            layout=state;
            new top.wxwind.minego.reactive.Binding<>(owner(),state::get,v -> {
                if (layout==state) applyLayout(v);
            });
            return this;
        }
        private void applyLayout(TableLayout value) {
            List<Column<T>> next=new ArrayList<>();
            Set<String> used=new HashSet<>();
            for (String name:value.order) for (Column<T> col:original)
                if (col.id.equals(name) && used.add(name)) next.add(col);
            for (Column<T> col:original) if (!used.contains(col.id)) next.add(col);
            if (next.size()!=original.size()) throw new IllegalArgumentException("Column IDs must be unique");
            columns=List.copyOf(next);
            widths=value.widths;
            pinColumns();
            sizeColumns(bounds().width());
            heading.clear();
            body.rowWidth(positions[columns.size()]);
            body.resetRows();
            layoutRevision.update(n -> n+1);
        }
        private void saveLayout(List<String> names,int resized,float width) {
            Map<String,Float> widths=new HashMap<>(this.widths);
            if (resized>=0) widths.put(columns.get(resized).id,columns.get(resized).clamp(width));
            TableLayout next=new TableLayout(names,widths);
            if (layout!=null) layout.set(next); else applyLayout(next);
        }
        public void fitColumn(int i) {
            float width=heading.cells.containsKey(i)?heading.cells.get(i).measureWithin(Float.POSITIVE_INFINITY,18).width():12;
            for (Node row:body.children().getFirst().children()) for (Node strip:row.children())
                for (Node cell:strip.children()) if (Objects.equals(i,cell.key()))
                    width=Math.max(width,cell.measureWithin(Float.POSITIVE_INFINITY,height).width());
            resizeColumn(i,Math.max(12,width));
        }
        public void resizeColumn(int i,float width) {
            if (columns.get(i).fixed) return;
            if (!(width>0 && Float.isFinite(width))) throw new IllegalArgumentException("Positive width required");
            saveLayout(columns.stream().map(Column::id).toList(),i,width);
        }
        public void moveColumn(int from,int slot) {
            if (columns.get(from).fixed || from==slot || slot==from+1) return;
            List<String> names=new ArrayList<>(columns.stream().map(Column::id).toList());
            String name=names.remove(from);
            names.add(slot>from?slot-1:slot,name);
            saveLayout(names,-1,0);
        }
        public Table<T,K> typeToEdit() { body.typeToEdit(); return this; }
        public boolean editChosen() { return body.editChosen(); }
        public Table<T,K> toggleAt(BiPredicate<T,top.wxwind.minego.layout.Point> fn) {
            body.toggleAt((b,p) -> fn.test(b.item,p)); return this;
        }
        public Table<T,K> virtualColumns() { virtual=true; relayout(); return this; }
        public Table<T,K> frozenColumns(int n) { explicitFrozen=true; frozen=Math.clamp(n,0,columns.size()); body.resetRows(); return this; }
        public Table<T,K> headerCell(BiConsumer<Node,Integer> fn) { headerCell=fn; heading.clear(); return this; }
        public Table<T,K> headerMenu(BiConsumer<Menu,Integer> fn) { headerMenu=fn; heading.clear(); return this; }
        public Table<T,K> cellMenu(CellMenu<T> fn) { cellMenu=fn; body.resetRows(); return this; }
        public Table<T,K> cellSelect(Signal<ColumnRange> cells) { range=cells; body.resetRows(); return this; }
        public Table<T,K> cellsStyle(CellsStyle value) {
            colors=value;
            if (value.row!=0) body.selectionColor(value.row);
            body.resetRows();
            return this;
        }
        public Table<T,K> select(Signal<K> value) { body.select(value); return this; }
        public Table<T,K> selectMany(Signal<Set<K>> value) { body.selectMany(value); return this; }
        public Table<T,K> indent(float px) { indent=Math.max(0,px); body.resetRows(); return this; }
        public Table<T,K> prefix(Consumer<Branch<T,K>> fn) { prefix=fn; body.resetRows(); return this; }
        public Table<T,K> rowHeight(float h) { body.rowHeight(h); height=h; body.resetRows(); return this; }
        public Table<T,K> rowLabel(Function<T,String> fn) { body.rowLabel(b -> fn.apply(b.item)); return this; }
        public Table<T,K> onActivate(Consumer<T> fn) { body.onActivate(b -> fn.accept(b.item)); return this; }
        public Table<T,K> header(Predicate<T> fn) { body.header(b -> fn.test(b.item)); return this; }
        public Table<T,K> reorder(BiConsumer<List<Integer>,Integer> fn) { body.reorder(fn); return this; }
        public Table<T,K> dragRows(Function<List<Integer>,Object> fn) { body.dragRows(fn); return this; }
        public Table<T,K> dragLabel(Function<List<Integer>,String> fn) { body.dragLabel(fn); return this; }
        public Table<T,K> roundRows() { body.rowStyle(S.radius(4)); return this; }
        public Table<T,K> dragSelect() { body.dragSelect(); return this; }
        public Table<T,K> menuKeepsSelection() { body.menuKeepsSelection(); return this; }
        public Table<T,K> toggles() { body.toggles(); return this; }
        public Table<T,K> keepOffset(boolean keep) { body.keepOffset(keep); return this; }
        public Table<T,K> scrollbars(boolean show) { body.scrollbars(show); return this; }
        public Table<T,K> scrollbarAxes(boolean x,boolean y) { body.scrollbarAxes(x,y); return this; }
        public Table<T,K> scrollbarInsets(top.wxwind.minego.layout.Insets insets) { body.scrollbarInsets(insets); return this; }
        public Table<T,K> scrollbarStyle(ScrollbarStyle style) { body.scrollbarStyle(style); return this; }
        public Table<T,K> keepScrollbars(boolean keep) { body.keepScrollbars(keep); return this; }
    }
}
