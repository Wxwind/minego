package top.wxwind.minego.node;

import java.util.*;
import java.util.function.*;
import top.wxwind.minego.layout.Point;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.widget.TextInput;

/** Per-view value drags. Drop coordinates are in the window, as in MyGo ui/drop.go. */
public final class DragDrop {
    public enum Operation { NONE, COPY, MOVE }
    static final class Target {
        BiFunction<Object, Integer, Operation> operation;
        BiConsumer<Object, Point> drop, move;
        BiConsumer<Object, Boolean> over;
    }
    static final class Hooks {
        top.wxwind.minego.style.Style look;
        Supplier<?> source;
        Supplier<String> label;
        Consumer<Boolean> dragging;
        Consumer<Point> missed;
        float distance = 4;
        final Map<Class<?>, Target> types = new LinkedHashMap<>();
        Target target(Class<?> type) {
            return types.computeIfAbsent(Objects.requireNonNull(type), k -> new Target());
        }
    }
    private Node source;
    private Point from, at;
    private Object value;
    private Target over;

    public boolean active() { return value != null; }
    public void press(Node hit, double x, double y) {
        for (Node n = hit; n != null; n = n.parent()) {
            Hooks hooks = n.dragHooks();
            if (!n.passesPointer() && hooks != null && hooks.source != null) {
                source = n;
                from = new Point((float)x, (float)y);
                return;
            }
            if (n instanceof TextInput || n.hasPointer()) break;
        }
    }
    private Target target(Node node, Point p) {
        if (!node.interactive() || !node.withinClip(p.x(), p.y())) return null;
        List<Node> children = node.paintOrder();
        for (int i = children.size() - 1; i >= 0; --i) {
            Target child = target(children.get(i), p);
            if (child != null) return child;
        }
        Hooks hooks = node.dragHooks();
        if (hooks != null && !node.passesPointer() && node.localContains(p.x(), p.y()))
            for (var entry : hooks.types.entrySet())
                if (entry.getValue().drop != null && entry.getKey().isInstance(value)) return entry.getValue();
        return null;
    }
    private Target accepted(Node root, Point p) {
        Target t = target(root, p);
        if (t == null || t.operation == null) return t;
        Operation op = t.operation.apply(value, source.inputModifiers());
        return op == Operation.COPY || op == Operation.MOVE ? t : null;
    }
    public boolean move(Node root, double x, double y, Runnable cancelPress) {
        if (source == null) return false;
        at = new Point((float)x, (float)y);
        if (!active()) {
            Hooks h = source.dragHooks();
            if (Math.hypot(x - from.x(), y - from.y()) < h.distance) return false;
            Object candidate = h.source == null ? null : h.source.get();
            if (candidate == null || source == null) {
                source = null;
                return false;
            }
            cancelPress.run();
            if (source == null) return true;
            value = candidate;
            if (h.dragging != null) h.dragging.accept(true);
        }
        if (!active()) return true;
        Target next = accepted(root, at);
        if (next != over) {
            Target prior = over;
            over = null;
            if (prior != null && prior.over != null) prior.over.accept(value, false);
            if (!active()) return true;
            over = next;
            if (next != null && next.over != null) next.over.accept(value, true);
        }
        if (over != null && over.move != null) over.move.accept(value, at);
        return true;
    }
    public void removed(Node subtree) {
        if (source != null && source.attachedTo(subtree)) finish(null, 0, 0);
    }
    public void finish(Node root, double x, double y) {
        if (!active()) {
            source = null;
            return;
        }
        Point end = new Point((float)x, (float)y);
        Target drop = root == null ? null : accepted(root, end);
        Hooks h = source.dragHooks();
        Target prior = over;
        Object item = value;
        source = null;
        value = null;
        over = null;
        try {
            if (prior != null && prior.over != null) prior.over.accept(item, false);
        } finally {
            if (h.dragging != null) h.dragging.accept(false);
        }
        if (drop != null && drop.drop != null) drop.drop.accept(item, end);
        else if (root != null && h.missed != null) h.missed.accept(end);
    }
    public void paint(PaintContext context) {
        if (!active()) return;
        var pose = context.graphics().pose();
        pose.pushPose();
        var look = source.dragHooks().look;
        context.pushOpacity(look != null && look.opacity() != null ? 1 : .75f);
        try {
            pose.translate(at.x() - from.x(), at.y() - from.y(), 0);
            String label=source.dragHooks().label==null?null:source.dragHooks().label.get();
            if (label==null || label.isBlank()) source.paintDrag(context,look);
            else context.graphics().drawString(context.font(),label,(int)from.x(),(int)from.y(),source.theme().text(),true);
        } finally {
            context.popOpacity();
            pose.popPose();
        }
    }
}
