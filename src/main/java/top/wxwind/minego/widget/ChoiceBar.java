package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.style.*;

/** Choice indices follow the displayed order. Reorder destinations are insertion slots. */
public final class ChoiceBar extends Container {
    private record Drag(ChoiceBar bar,Node tab) {}
    private final Signal<Integer> selected;
    private final Signal<Boolean> closable = new Signal<>(false);
    private final Signal<List<Node>> items = new Signal<>(List.of());
    private final Semantics.Role role;
    private IntConsumer close;
    private BiConsumer<Integer,Integer> move;
    private boolean equal, restoring,plain;
    public ChoiceBar unstyled() { plain=true; themedStyle(null); return this; }
    public Node tab(String name,Runnable content) { item(name,content); return children().getLast(); }
    public Node closeButton() {
        Node n=Ui.current().parent();
        while (n!=null && n.parent()!=this) n=n.parent();
        if (n==null) throw new IllegalStateException("Expected a tab");
        Node tab=n;
        return Ui.buttonBase().keepFocus().onPointer(e -> {}).onClick(() -> close(tab)).focusable(false);
    }

    public ChoiceBar(Signal<Integer> selected, Semantics.Role role) {
        super(Flow.ROW);
        this.selected = selected;
        this.role = role;
        themedStyle(t -> S.of(S.gap(t.space(.5f)),S.radius(t.radius()))).focusGroup(Orientation.HORIZONTAL);
        onDropOperation(Drag.class,(d,mods) -> d.bar==this ? DragDrop.Operation.MOVE : DragDrop.Operation.NONE);
        onDrop(Drag.class,this::drop);
    }
    public ChoiceBar fillEqually() {
        equal = true;
        baseStyle(S.width(Length.FILL));
        for (Node item : children()) item.baseStyle(S.width(Length.FILL));
        return this;
    }
    public Node choice(int i) { return i<0 || i>=children().size() ? null : children().get(i); }
    public ChoiceBar item(String name,Runnable content) {
        children(() -> {
            Node n = Ui.row().label(Component.literal(name)).role(role).focusable(true);
            if (plain) n.baseStyle(S.align(Align.CENTER));
            else n.themedStyle(t -> S.of(S.padding(t.spacing(),2*t.spacing()),S.radius(t.radiusBy(-2)),
                    S.align(Align.CENTER),S.gap(t.spacing()),S.background(t.surface()),S.textColor(t.text()),
                    S.hover(S.background(t.surfaceHover())),S.checked(S.background(t.accent()),S.textColor(t.accentText()))));
            if (equal) n.baseStyle(S.width(Length.FILL));
            n.children(() -> {
                content.run();
                if (!plain && role==Semantics.Role.TAB) Ui.show(closable::get,() ->
                        Ui.button("×").style(S.padding(1)).keepFocus().onPointer(e -> {})
                                .onClick(() -> close(n)).focusable(false));
            });
            n.checked(() -> items.get().indexOf(n)==selected.get()).onClick(() -> choose(n));
            n.onFocus(on -> { if (on && !restoring && n.focusVisible()) choose(n); });
            n.onKey(e -> {
                if (close==null || e.modifiers()!=0 || e.key()!=259 && e.key()!=261) return false;
                close(n);
                return true;
            });
            n.dragFrom(() -> move==null ? null : new Drag(this,n));
        });
        items.set(List.copyOf(children()));
        return this;
    }
    public ChoiceBar onClose(IntConsumer fn) { close=fn; closable.set(fn!=null); return this; }
    public ChoiceBar reorder(BiConsumer<Integer,Integer> fn) { move=fn; return this; }

    /** Reconcile keyed tabs without remounting surviving content. */
    public <K> ChoiceBar bind(Supplier<List<K>> source, Function<K,String> name, Consumer<K> content) {
        Map<K,Node> cache = new LinkedHashMap<>();
        new Binding<>(owner(),source,keys -> {
            if (new HashSet<>(keys).size()!=keys.size()) throw new IllegalArgumentException("Duplicate choice key");
            Set<K> removed = new HashSet<>(cache.keySet());
            removed.removeAll(keys);
            for (K key : removed) cache.remove(key).close();
            for (K key : keys) if (!cache.containsKey(key)) {
                item(name.apply(key),() -> content.accept(key));
                cache.put(key,children().getLast());
            }
            List<Node> order = keys.stream().map(cache::get).toList();
            super.reorder(order);
            items.set(order);
            relayout();
        });
        return this;
    }
    private void choose(Node n) {
        int i = children().indexOf(n);
        if (i>=0 && selected.peek()!=i) { selected.set(i); setChanged(); }
    }
    private void close(Node n) {
        int i = children().indexOf(n), s = selected.peek(), count = children().size();
        if (close==null || i<0) return;
        int next = i<s || i==s && i==count-1 && i>0 ? s-1 : s;
        Node target = i==s ? choice(i<count-1 ? i+1 : i-1) : choice(s);
        boolean focused = n.focusWithin();
        close.accept(i);
        selected.set(next);
        if (i==s) setChanged();
        if (focused && target!=null && target.interactive()) {
            restoring=true;
            try { target.focus(); } finally { restoring=false; }
        }
    }
    private void drop(Drag d,Point p) {
        int from = children().indexOf(d.tab), to = 0;
        if (d.bar!=this || from<0 || move==null) return;
        for (Node n : children()) {
            Rect r = n.screenBounds();
            if (n.visible() && ((p.x()<r.x()+r.width()/2)!=rtl())) break;
            to++;
        }
        int prev = selected.peek();
        if (to!=from && to!=from+1) move.accept(from,to);
        selected.set(to>from ? to-1 : to);
        if (prev!=from) setChanged();
    }
}
