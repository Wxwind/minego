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

/** Keyed rows, measured lazily or placed at a fixed stride. */
public final class VirtualList<T,K> extends ScrollView {
    private record Cell<T>(T value, Node node) {}
    private final UiRuntime rt = Ui.current();
    private final Map<K,Integer> indicesByKey=new HashMap<>();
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
        watchLayout(this::notifyEnd);
        watchLayout(() -> active.set(focusWithin()));
        onDropOperation(Drag.class,(d,mods) -> d.source==this?DragDrop.Operation.MOVE:DragDrop.Operation.NONE);
        onDrop(Drag.class,this::drop);
        new Binding<>(owner(), items::get, values -> {
            Set<K> seen = new HashSet<>();
            List<T> next = new ArrayList<>();
            for (T item : values) if (seen.add(key.apply(item))) next.add(item);
            replace(next);
        }, null);
    }
    public VirtualList<T,K> rowHeight(float h) { return h<=0?estimatedRowHeight(rowHeight):cellSize(0,h); }
    public VirtualList<T,K> cellSize(float w, float h) {
        if (!(w >= 0 && h > 0 && Float.isFinite(w+h))) throw new IllegalArgumentException("Invalid cell size");
        variable=false; cellWidth = w; rowHeight = h; surface.relayout(); return this;
    }
    public VirtualList<T,K> select(Signal<K> value) {
        many=null; selected = value;
        surface.reset();
        return this;
    }
    public int mountedCount() { return surface.live.size(); }
    public int itemCount() { return data.size(); }
    public int columnCount() { return columns; }
    public Node mounted(K id) { Cell<T> c = surface.live.get(id); return c == null ? null : c.node; }
    private Signal<Set<K>> many;
    private K cursor, anchor, lastClicked;
    private long clickTime=-1;
    private BiPredicate<T,Point> toggleAt;
    private String typed="";
    private long typedAt;
    private Function<Node,Node> editorRoot=Function.identity();
    private boolean typeEdit;
    private boolean toggles, dragSelect, dragging, keepMenu, variable=true, userScrolled, near;
    private int overscan=2, nearEnd, firstVisible, lastVisible;
    private final List<top.wxwind.minego.node.Container> linkedHeaders=new ArrayList<>();
    public VirtualList<T,K> scrollWith(Node header) {
        if (!(header instanceof top.wxwind.minego.node.Container c) || header==this)
            throw new IllegalArgumentException("Expected a header container");
        if (!linkedHeaders.contains(c)) linkedHeaders.add(c);
        syncHeaders();
        return this;
    }
    private void syncHeaders() {
        linkedHeaders.removeIf(h -> !h.valid());
        for (var h:linkedHeaders) h.syncHorizontalContent(rowWidth,offsetX());
    }
    private float rowWidth;
    private Supplier<Boolean> keepOffset=() -> false;
    private boolean hasHeaders;
    private Predicate<T> header=item -> false;
    private Consumer<T> activate;
    private Predicate<T> made;
    private Function<T,String> label;
    private Attr[] rowStyle={};
    private Integer selectionColor, selectionText;
    private IntConsumer endReached;
    private BiConsumer<List<Integer>,Integer> reorderRows;
    private Set<K> dragBase=Set.of();
    private final Map<K,Float> heights=new HashMap<>();
    private float[] tops;
    private boolean sizesDirty=true;
    private float measuredWidth=-1;
    private int pendingIndex=-1;
    private Align pendingAlign;
    private Supplier<List<Integer>> keep=List::of;
    public record Hold(int index,float y) {}
    private Supplier<Hold> holdRow;
    private Hold previousHold;
    public VirtualList<T,K> holdRow(Supplier<Hold> fn) { holdRow=fn; return this; }
    private Consumer<Float> onWidth;
    private float lastWidth=-1;
    private boolean accent;
    private final Signal<Boolean> active=new Signal<>(false);
    public VirtualList<T,K> keep(Supplier<List<Integer>> rows) { keep=rows; relayout(); return this; }
    public VirtualList<T,K> onWidth(Consumer<Float> fn) { onWidth=onWidth==null?fn:onWidth.andThen(fn); return this; }
    @Override public VirtualList<T,K> keepFocus() { super.keepFocus(); return this; }
    @Override public VirtualList<T,K> followEnd() { super.followEnd(); return this; }
    @Override public VirtualList<T,K> followAnimation(top.wxwind.minego.motion.Animation a) { super.followAnimation(a); return this; }
    public VirtualList<T,K> keepAccent() { accent=true; surface.reset(); return this; }
    public record Visible(int first,int last) {}
    private record Drag(Object source,List<Integer> rows) {}
    public Visible visibleRows() { return new Visible(firstVisible,lastVisible); }
    public float contentHeight() { return top(data.size()); }
    public boolean atEnd() { return offset()>=maxOffset(); }
    public void scrollToEnd() { scrollTo(Float.MAX_VALUE); }
    public void scrollBy(float dy) { scrollTo(offset()+dy); }
    public float scrollX() { return offsetX(); }
    public VirtualList<T,K> rowWidth(float width) { if (rowWidth!=width) { rowWidth=Math.max(0,width); syncHeaders(); relayout(); } return this; }
    @Override protected float contentWidth(float available) { return Math.max(rowWidth,available); }
    public VirtualList<T,K> overscan(int n) { overscan=Math.max(0,n); surface.relayout(); return this; }
    public VirtualList<T,K> estimatedRowHeight(float h) {
        if (!(h>0 && Float.isFinite(h))) throw new IllegalArgumentException("Positive estimate required");
        rowHeight=h; cellWidth=0; variable=true; heights.clear(); sizesDirty=true; surface.relayout(); return this;
    }
    public VirtualList<T,K> rowStyle(Attr... style) { rowStyle=style.clone(); surface.reset(); return this; }
    public VirtualList<T,K> selectionColor(int argb) { selectionColor=argb; surface.reset(); return this; }
    public VirtualList<T,K> selectionTextColor(int argb) { selectionText=argb; surface.reset(); return this; }
    public VirtualList<T,K> moveAnimation(top.wxwind.minego.motion.Animation animation) {
        Attr[] next=Arrays.copyOf(rowStyle,rowStyle.length+1);
        next[rowStyle.length]=S.animate(top.wxwind.minego.motion.Transition.builder().position().animation(animation).build());
        return rowStyle(next);
    }
    public VirtualList<T,K> rowLabel(Function<T,String> fn) { label=fn; surface.reset(); return this; }
    public VirtualList<T,K> itemLabel(Function<T,String> fn) { return rowLabel(fn); }
    public VirtualList<T,K> madeWhileShown(Predicate<T> fn) { made=fn; surface.relayout(); return this; }
    public VirtualList<T,K> header(Predicate<T> fn) { hasHeaders=true; header=fn; surface.reset(); return this; }
    public VirtualList<T,K> keepOffset(boolean keep) { return keepOffset(() -> keep); }
    public VirtualList<T,K> keepOffset(Supplier<Boolean> keep) { keepOffset=keep; return this; }
    public VirtualList<T,K> onActivate(Consumer<T> fn) { activate=fn; surface.reset(); return this; }
    public VirtualList<T,K> nearEnd(int n) { nearEnd=Math.max(0,n); return this; }
    public VirtualList<T,K> endReached(IntConsumer fn) { endReached=fn; return this; }
    public VirtualList<T,K> menuKeepsSelection() { keepMenu=true; return this; }
    public VirtualList<T,K> toggleAt(BiPredicate<T,Point> test) { toggleAt=test; return this; }
    public VirtualList<T,K> toggles() { toggles=true; return this; }
    public VirtualList<T,K> dragSelect() { dragSelect=true; return this; }
    public boolean dragSelecting() { return dragging; }
    public VirtualList<T,K> reorder(BiConsumer<List<Integer>,Integer> fn) {
        if (fn!=null && dragRows!=null) throw new IllegalStateException("Cannot combine reorder and dragRows");
        reorderRows=fn; surface.reset(); return this;
    }
    public VirtualList<T,K> selectMany(Signal<Set<K>> set) {
        selected=null; many=set; cursor=anchor=null; surface.reset(); return this;
    }
    private K id(int i) { return key.apply(data.get(i)); }
    int index(K id) {
        return id==null?-1:indicesByKey.getOrDefault(id,-1);
    }
    private void prefix() {
        if (!variable || !sizesDirty) return;
        tops=new float[data.size()+1];
        for (int i=0;i<data.size();i++) tops[i+1]=tops[i]+heights.getOrDefault(id(i),rowHeight);
        sizesDirty=false;
    }
    private float top(int i) {
        if (!variable) return (i==data.size()?Math.ceilDiv(i,columns):i/columns)*rowHeight;
        prefix();
        return tops[i];
    }
    private float height(int i) { return variable ? top(i+1)-top(i) : rowHeight; }
    private int line(float y) {
        if (!variable) return Math.min(data.size(),Math.max(0,(int)Math.floor(y/rowHeight))*columns);
        prefix();
        int at=Arrays.binarySearch(tops,y);
        return at>=0?at:Math.max(0,-at-2);
    }
    private void replace(List<T> next) {
        int first=line(offset());
        K old=first<data.size()?id(first):null;
        float delta=offset()-top(first);
        if (data.size()!=next.size()) near=false;
        K goalKey=pendingIndex>=0 && pendingIndex<data.size()?id(pendingIndex):null;
        data=List.copyOf(next);
        indicesByKey.clear();
        for (int i=0;i<data.size();i++) indicesByKey.put(id(i),i);
        sizesDirty=true;
        if (variable) heights.keySet().retainAll(indicesByKey.keySet());
        surface.relayout();
        if (goalKey!=null) pendingIndex=index(goalKey);
        if (pendingIndex<0 && old!=null && !keepOffset.get() && !followingEnd()) {
            int i=index(old);
            if (i>=0 && !Objects.equals(old,first<data.size()?id(first):null)) scrollTo(top(i)+delta);
        }
    }
    private void notifyEnd() {
        boolean now=lastVisible>0 && lastVisible>=data.size()-nearEnd;
        boolean fire=userScrolled && now && !near;
        if (userScrolled || !now) near=now;
        userScrolled=false;
        if (fire && endReached!=null) endReached.accept(lastVisible-1);
    }
    @Override public boolean scroll(double x,double y,double dx,double dy) {
        pendingIndex=-1;
        boolean moved=super.scroll(x,y,dx,dy);
        userScrolled|=moved && dy!=0;
        return moved;
    }
    @Override public boolean pointerDragged(double x,double y,int button,double dx,double dy) {
        float old=offset();
        boolean moved=super.pointerDragged(x,y,button,dx,dy);
        userScrolled|=old!=offset();
        return moved;
    }
    public void scrollToIndex(int i) { scrollToIndex(i,Align.START,null); }
    public void scrollToIndex(int i,Align align) { scrollToIndex(i,align,null); }
    public void scrollToIndex(int i,Align align,top.wxwind.minego.motion.Animation animation) {
        if (i<0 || i>=data.size()) return;
        pendingIndex=i;
        pendingAlign=align;
        scrollTo(goal(i,align),animation);
    }
    private float goal(int i,Align align) {
        float y=top(i), h=height(i), view=viewport().height();
        if (align==Align.CENTER) return y+(h-view)/2;
        if (align==Align.END) return y+h-view;
        if (align==Align.START) return y;
        return Math.max(y+h-view,Math.min(y,offset()));
    }
    public void reveal(int i,float y,float h) {
        if (i<0 || i>=data.size()) return;
        float a=top(i)+y;
        scrollTo(Math.min(a,Math.max(offset(),a+h-viewport().height())));
    }
    @Override protected boolean managesChildren() { return true; }
    @Override public boolean focusable() {
        return interactive() && (selected!=null || many!=null || activate!=null || super.focusable());
    }
    void editorRoot(Function<Node,Node> root) { editorRoot=root; }
    public VirtualList<T,K> typeToEdit() { typeEdit=true; return this; }
    private TextEditor<?> editor(Node node) {
        if (node==null || !node.interactive()) return null;
        if (node instanceof TextEditor<?> field && !field.readOnly()) return field;
        for (Node child:node.children()) {
            TextEditor<?> result=editor(child);
            if (result!=null) return result;
        }
        return null;
    }
    private TextEditor<?> chosenEditor() {
        int i=currentIndex();
        if (i<0 || mounted(id(i))==null) return null;
        return editor(editorRoot.apply(mounted(id(i))));
    }
    public boolean editChosen() {
        TextEditor<?> field=chosenEditor();
        if (field==null) return false;
        field.focus();
        return true;
    }
    @Override public boolean charTyped(char ch,int mods) {
        if (Character.isISOControl(ch) || (mods&10)!=0 || data.isEmpty()) return false;
        if (typeEdit) {
            TextEditor<?> field=chosenEditor();
            if (field==null) return false;
            field.focus();
            field.setTextSelection(0,Integer.MAX_VALUE);
            return field.charTyped(ch,mods);
        }
        if (label==null) return false;
        long now=rt.now();
        if (now-typedAt>1_000_000_000L) typed="";
        typedAt=now;
        char c=Character.toLowerCase(ch);
        boolean cycle=typed.chars().allMatch(v -> v==c);
        typed+=c;
        String prefix=cycle?String.valueOf(c):typed;
        int start=Math.max(0,currentIndex()+(cycle?1:0));
        for (int k=0;k<data.size();k++) {
            int i=(start+k)%data.size();
            T item=data.get(i);
            if (!header.test(item) && label.apply(item).regionMatches(true,0,prefix,0,prefix.length())) {
                choose(i,0,false); scrollToIndex(i,null); return true;
            }
        }
        return false;
    }
    private int currentIndex() { return index(selected!=null ? selected.peek() : cursor); }
    public void extendTo(int i) { if (many!=null && i>=0 && i<data.size()) choose(i,1,false); }
    @Override public boolean keyPressed(int code,int scan,int mods) {
        if (data.isEmpty() || (selected==null && many==null && activate==null)) return scrollKey(code,scan,mods);
        int i=currentIndex();
        if (code==291 && mods==0) return editChosen();
        if (many!=null && (mods&10)!=0 && code==65) {
            Set<K> all=new LinkedHashSet<>();
            for (int j=0;j<data.size();j++) if (!header.test(data.get(j))) all.add(id(j));
            update(all);
            return true;
        }
        if (i>=0 && code==257 && activate!=null) { activate.accept(data.get(i)); return true; }
        if (i>=0 && many!=null && code==32) { choose(i,2,false); return true; }
        int next=switch(code) {
            case 268 -> 0;
            case 269 -> data.size()-1;
            case 264 -> i<0?0:i+columns;
            case 265 -> i-columns;
            case 262 -> i+(rtl()?-1:1);
            case 263 -> i+(rtl()?1:-1);
            default -> Integer.MIN_VALUE;
        };
        if (next==Integer.MIN_VALUE) return scrollKey(code,scan,mods);
        next=Math.clamp(next,0,data.size()-1);
        int step=code==268?1:code==269?-1:next<i?-1:1;
        while (next>=0 && next<data.size() && header.test(data.get(next))) next+=step;
        if (next<0 || next>=data.size()) return true;
        if (many!=null && (mods&10)!=0 && (mods&1)==0) cursor=id(next);
        else choose(next,mods,false);
        scrollToIndex(next,null);
        userScrolled=true;
        return true;
    }
    private boolean scrollKey(int code,int scan,int mods) {
        boolean moved=super.keyPressed(code,scan,mods);
        userScrolled|=moved;
        return moved;
    }
    private void update(Set<K> values) {
        if (!many.peek().equals(values)) { many.set(Set.copyOf(values)); setChanged(); }
    }
    void choose(int i,int mods,boolean pointer) {
        if (i<0 || i>=data.size() || header.test(data.get(i))) return;
        K k=cursor=id(i);
        if (many!=null) {
            int from=(mods&1)!=0 ? index(anchor) : -1;
            boolean add=(mods&10)!=0 || pointer && toggles && from<0;
            Set<K> next=new LinkedHashSet<>(add?many.peek():Set.of());
            if (from>=0) {
                for (int j=Math.min(i,from);j<=Math.max(i,from);j++) if (!header.test(data.get(j))) next.add(id(j));
            } else {
                anchor=k;
                if (!next.remove(k)) next.add(k);
            }
            update(next);
        } else if (selected!=null && !Objects.equals(k,selected.peek())) {
            selected.set(k);
            setChanged();
        }
    }
    boolean chosen(K k) {
        return many!=null ? many.get().contains(k) : selected!=null && Objects.equals(k,selected.get());
    }
    private Function<List<Integer>,Object> dragRows;
    private Function<List<Integer>,String> dragLabel;
    public VirtualList<T,K> dragRows(Function<List<Integer>,Object> fn) {
        if (fn!=null && reorderRows!=null) throw new IllegalStateException("Cannot combine reorder and dragRows");
        dragRows=fn; surface.reset(); return this;
    }
    public VirtualList<T,K> dragLabel(Function<List<Integer>,String> fn) { dragLabel=fn; return this; }
    private Object rowDrag(K k) {
        if (reorderRows==null && dragRows==null) return null;
        List<Integer> rows=new ArrayList<>();
        if (many!=null && many.peek().contains(k)) {
            for (int i=0;i<data.size();i++) if (many.peek().contains(id(i))) rows.add(i);
        } else rows.add(index(k));
        List<Integer> snapshot=List.copyOf(rows);
        dragText=dragLabel==null?null:dragLabel.apply(snapshot);
        if (dragRows!=null) return dragRows.apply(snapshot);
        return new Drag(this,snapshot);
    }
    int at(Point p) {
        Point local=windowToLocal(p.x(),p.y());
        int i=line(local.y()+bounds().y()-viewport().y()+offset());
        if (columns>1) {
            int col=Math.clamp((int)(local.x()*columns/viewport().width()),0,columns-1);
            i+=rtl()?columns-1-col:col;
        }
        return Math.clamp(i,0,data.size()-1);
    }
    private void drop(Drag d,Point p) {
        if (d.source!=this || reorderRows==null || data.isEmpty()) return;
        int i=at(p);
        float y=toLayout(p.x(),p.y()).y()-viewport().y()+offset();
        if (cellWidth>0) {
            float x=windowToLocal(p.x(),p.y()).x();
            if (rtl()) x=viewport().width()-x;
            if (y>=contentHeight() || x>=(i%columns+.5f)*viewport().width()/columns) i++;
        } else if (y>=top(i)+height(i)/2) i++;
        int start=d.rows.getFirst(),last=d.rows.getLast();
        if (last-start+1==d.rows.size() && i>=start && i<=last+1) return;
        reorderRows.accept(d.rows,i);
    }
    Runnable onSideScroll;
    @Override protected void scrolledX() { syncHeaders(); if (onSideScroll!=null) onSideScroll.run(); }
    void resetRows() { surface.reset(); }
    boolean keepsMenuSelection() { return keepMenu; }
    void menuChoose(K k) { if (!keepMenu && !chosen(k)) choose(index(k),0,false); }
    private float indent=16;
    private BiConsumer<T,Float> treePrefix;
    private Consumer<T> prefix;
    public VirtualList<T,K> indent(float px) { indent=Math.max(0,px); surface.reset(); return this; }
    public VirtualList<T,K> prefix(Consumer<T> fn) { prefix=fn; surface.reset(); return this; }
    void tree(BiConsumer<T,Float> arrow,Signal<Set<K>> expanded) {
        treePrefix=arrow;
        onKey(event -> {
            int index=currentIndex();
            if (index<0 || event.key()!=262 && event.key()!=263) return false;
            var row=(DataViews.Branch<?,?>)data.get(index);
            boolean right=event.key()==262 != rtl();
            K k=id(index);
            if (row.expandable() && expanded.peek().contains(k)!=right) {
                Set<K> set=new HashSet<>(expanded.peek());
                if (right) set.add(k); else set.remove(k);
                expanded.set(Set.copyOf(set));
            } else {
                if (right && !row.expandable()) return true;
                int next=index+(right?1:-1);
                while (!right && next>=0 && ((DataViews.Branch<?,?>)data.get(next)).depth()>=row.depth()) next--;
                if (next>=0 && next<data.size()) { choose(next,event.modifiers(),false); scrollToIndex(next,null); }
            }
            return true;
        });
    }
    private void renderRow(T item) {
        if (treePrefix==null) render.accept(item);
        else Ui.row().style(S.align(Align.CENTER)).children(() -> {
            if (prefix!=null) prefix.accept(item); else treePrefix.accept(item,indent);
            render.accept(item);
        });
    }
    private String dragText;
    private K heldKey;
    private Point pointer;
    private Runnable extend;
    private top.wxwind.minego.motion.FrameLoop edgeLoop;
    void dragEdge(K k,Point at,Runnable update) {
        heldKey=k; pointer=at; extend=update;
        update.run();
        if (edgeLoop==null) edgeLoop=owner().own(top.wxwind.minego.motion.AnimationEngine.current().onFrame(frame -> {
            if (extend==null || data.isEmpty() || index(heldKey)<0) return false;
            Point local=windowToLocal(pointer.x(),pointer.y());
            float dx=edge(local.x(),viewport().width()),dy=edge(local.y(),viewport().height());
            float amount=Math.min(.05f,frame.deltaSeconds())*12;
            boolean moved=dx!=0 && moveX(dx*amount*(rtl()?-1:1));
            if (dy!=0 && move(dy*amount,false)) { moved=true; userScrolled=true; }
            if (moved) extend.run();
            return moved;
        }));
        edgeLoop.start();
    }
    private static float edge(float v,float size) {
        float band=Math.min(12,size/4);
        return Math.clamp(v<band?v-band:v>size-band?v-size+band:0,-40,40);
    }
    void stopEdge() {
        if (edgeLoop!=null) edgeLoop.stop();
        dragging=false; heldKey=null; extend=null; relayout();
    }
    private void wire(Container holder,K k,T item) {
        holder.style(() -> {
            Theme t=holder.observeTheme();
            return S.of(S.radius(t.radius()),S.checked(
                S.background(selectionColor!=null?selectionColor:accent || active.get()?t.accent():t.inactiveAccent()),
                S.textColor(selectionText==null?t.accentText():selectionText))).merge(S.of(rowStyle));
        });
        if (label!=null) holder.label(net.minecraft.network.chat.Component.literal(label.apply(item)));
        if (header.test(item)) return;
        if (reorderRows!=null || dragRows!=null) holder.dragFrom(() -> rowDrag(k)).dragLabel(() -> dragText);
        if (many==null && selected==null && activate==null) return;
        Point[] press={new Point(0,0)};
        holder.checked(() -> chosen(k)).onClick(() -> {
            if (!keepsFocus()) VirtualList.this.focus(true);
            if (!dragSelect || reorderRows!=null || many==null) choose(index(k),rt.modifiers() | (toggleAt!=null && toggleAt.test(item,press[0])?2:0),true);
            long now=rt.now();
            if (activate!=null && Objects.equals(lastClicked,k) && now-clickTime<500_000_000L) {
                lastClicked=null; activate.accept(item);
            } else { lastClicked=k; clickTime=now; }
        }).focusable(false).onMenuPress(p -> {
            menuChoose(k);
        }).onPointer(e -> {
            if (e.kind()==PointerKind.PRESS) press[0]=new Point(e.x(),e.y());
            if (!dragSelect || many==null || reorderRows!=null || e.button()!=0) return;
            if (e.kind()==PointerKind.PRESS) {
                dragBase=(e.modifiers()&10)!=0 ? many.peek() : Set.of();
                choose(index(k),e.modifiers() | (toggleAt!=null && toggleAt.test(item,press[0])?2:0),true);
            } else if (e.kind()==PointerKind.MOVE && !data.isEmpty()) {
                dragging=true;
                dragEdge(k,e.window(),() -> {
                int i=at(e.window()),from=index(anchor);
                if (from<0) return;
                Set<K> set=new LinkedHashSet<>(dragBase);
                for (int n=Math.min(i,from);n<=Math.max(i,from);n++) if (!header.test(data.get(n))) set.add(id(n));
                cursor=id(i);
                update(set);
                });
            } else stopEdge();
        });
    }
    private final class Surface extends Node {
        private Map<K, Cell<T>> live = new LinkedHashMap<>();
        void reset() {
            for (Node child : List.copyOf(children())) child.close();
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
                    c.height(variable?contentHeight():Math.ceilDiv(data.size(),n)*rowHeight));
        }
        @Override protected void arrangeChildren(Rect area) {
            columns = count(area.width());
            if (lastWidth!=viewport().width()) {
                lastWidth=viewport().width();
                if (onWidth!=null) onWidth.accept(lastWidth);
            }
            if (variable && measuredWidth!=area.width()) {
                heights.clear(); sizesDirty=true; measuredWidth=area.width();
            }
            if (!scrolling() && pendingIndex>=0 && pendingIndex<data.size()) {
                float desired=Math.clamp(goal(pendingIndex,pendingAlign),0,maxOffset());
                if (desired!=offset()) rt.afterLayout(() -> scrollTo(desired));
            }
            float bottom=offset()+viewport().height();
            firstVisible=line(offset());
            lastVisible=line(bottom);
            if (lastVisible<data.size() && top(lastVisible)<bottom) lastVisible=Math.min(data.size(),lastVisible+columns);
            int first=(int)Math.max(0,firstVisible-(long)overscan*columns);
            int end=(int)Math.min(data.size(),lastVisible+(long)overscan*columns);
            int pinned=-1;
            if (hasHeaders) for (int i=Math.min(firstVisible,data.size()-1);i>=0;i--)
                if (header.test(data.get(i))) { pinned=i; break; }
            boolean changed=false;
            Map<K,Integer> indices=new HashMap<>();
            Map<K,Cell<T>> next = new LinkedHashMap<>();
            List<Node> staged = new ArrayList<>();
            try {
                Rect clip=made==null ? null : VirtualList.this.visiblePart(VirtualList.this.screenBounds(),Insets.ZERO);
                List<Integer> kept=keep.get();
                if (heldKey!=null) { kept=new ArrayList<>(kept); kept.add(index(heldKey)); }
                for (int n=first;n<=end+kept.size();n++) {
                    boolean sticky=n==end+kept.size();
                    int i=sticky?pinned:n<end?n:kept.get(n-end);
                    if (i<0 || i>=data.size() || !sticky && i==pinned || next.containsKey(VirtualList.this.id(i))) continue;
                    T item = data.get(i);
                    if (clip!=null && !sticky && n<end && made.test(item)) {
                        float y=area.y()+top(i);
                        if (clip.height()<=0 || y+height(i)<clip.y()-clip.height() || y>clip.bottom()+clip.height()) continue;
                    }
                    K id = key.apply(item);
                    indices.put(id,i);
                    Cell<T> cell = live.get(id);
                    if (cell == null || !Objects.equals(cell.value,item) || !cell.node.valid()) {
                        rt.children(this, () -> {
                            Container holder = Ui.box();
                            staged.add(holder);
                            wire(holder,id,item);
                            rt.owned(holder.owner(),holder,() -> renderRow(item));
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
            for (var entry : next.entrySet()) {
                int i=indices.get(entry.getKey());
                int col=i%columns;
                Node node=entry.getValue().node;
                float h=height(i);
                if (variable) {
                    float measured=Math.max(1,node.measureWithin(width,Float.POSITIVE_INFINITY).height());
                    heights.put(entry.getKey(),measured);
                    changed|=h!=measured;
                    h=measured;
                }
                float y=area.y()+top(i);
                if (i==pinned) {
                    y=Math.max(y,viewport().y());
                    for (int k=firstVisible+1;k<end;k++) if (header.test(data.get(k))) {
                        y=Math.min(y,area.y()+top(k)-h); break;
                    }
                }
                node.arrange(new Rect(area.x()+(rtl()?columns-1-col:col)*width,y,width,h));
            }
            Hold hold=holdRow==null?null:holdRow.get();
            if (changed) {
                int anchor=hold==null ? firstVisible:hold.index();
                if (anchor>=0 && anchor<data.size() && offset()>0 && pendingIndex<0 && !scrolling() && !followingEnd()) {
                    float before=top(anchor);
                    sizesDirty=true;
                    float delta=top(anchor)-before;
                    if (hold!=null && previousHold!=null && previousHold.index()==anchor) delta+=hold.y()-previousHold.y();
                    float goal=offset()+delta;
                    if (delta!=0) rt.afterLayout(() -> scrollTo(goal));
                } else sizesDirty=true;
                rt.afterLayout(this::relayout);
            }
            else if (!scrolling()) pendingIndex=-1;
            previousHold=hold;
            cleanup.finish();
        }
    }
}
