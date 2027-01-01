package top.wxwind.minego.node;

import com.mojang.math.Axis;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.motion.StyleAnimator;
import top.wxwind.minego.motion.AnimatedFloat;
import top.wxwind.minego.motion.Animation;
import top.wxwind.minego.motion.Animations;
import top.wxwind.minego.Ui;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.widget.ScrollView;
import top.wxwind.minego.widget.Placement;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.runtime.Cleanup;
import top.wxwind.minego.runtime.Owner;
import top.wxwind.minego.runtime.UiRuntime;
import top.wxwind.minego.style.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.*;

/**
 * Base for custom controls. Construction mounts the node on the current parent.
 * Measure content without padding, paint in layout coordinates, and convert
 * screen coordinates with {@link #toLayout} when handling pointer input.
 */
public class Node {
    private enum Life { MOUNTED, EXITING, DISPOSED }
    private final Owner owner;
    private final List<Node> children = new ArrayList<>();
    private final UiRuntime runtime;
    private final long id;
    public long id() { return valid() ? id : 0; }
    private Node parent;
    private boolean mounted;
    // Freeze only ancestor presentation. Do not keep the former tree alive during exit.
    private record Layer(Rect bounds, Transform pose, float opacity, Rect clip) {}
    private List<Layer> exitLayers = List.of();
    private Rect bounds = Rect.ZERO;
    private Style base = Style.EMPTY, resolved = Style.EMPTY;
    private int dirty = Dirty.ALL;
    private Life life = Life.MOUNTED;
    private boolean selfEnabled = true;
    private boolean visible = true, enabled = true, checked, hovered, pressed, focused, focusable, clip;
    private Runnable click;
    public enum PointerKind { PRESS, MOVE, RELEASE, CANCEL }
    public record PointerEvent(PointerKind kind, float x, float y, Point window, int button, int modifiers) {
        public float pressure() { return kind == PointerKind.PRESS || kind == PointerKind.MOVE ? .5f : 0; }
    }
    public record KeyEvent(int key, int scan, int modifiers) {}
    public record ScrollEvent(float x, float y, double dx, double dy, int modifiers) {}
    public enum InputKind { KEY_DOWN, KEY_UP, TEXT, POINTER_DOWN, POINTER_UP }
    public record InputEvent(InputKind kind, KeyEvent key, String text, PointerEvent pointer) {}
    @FunctionalInterface public interface HitTest { boolean contains(float x, float y, Rect bounds); }
    private static final class Handlers {
        Consumer<Boolean> press, hover, focus;
        Consumer<PointerEvent> pointer;
        BiConsumer<Float, Float> move;
        Predicate<KeyEvent> key, keyUp;
        Predicate<ScrollEvent> scroll;
        Runnable leave, inside, outside, change;
        Consumer<InputEvent> observe;
        HitTest hit;
        BiConsumer<PaintContext, Rect> draw, drawOver;
    }
    private Handlers handlers;
    private TextSelection selection;
    private boolean excludeSelection;
    private List<String> highlights = List.of();
    public Node selectable() {
        excludeSelection = false;
        if (selection == null) selection = new TextSelection(this);
        return this;
    }
    public Node copyData(Function<List<TextSelection.Part>,String> format) {
        selectable();
        selection.format=format;
        return this;
    }
    public String copyText() {
        TextSelection owner=selectionOwner();
        return owner==null?"":owner.copyText();
    }
    public Node unselectable() {
        excludeSelection = true;
        if (selection != null) selection.clear();
        return this;
    }
    boolean excludedFromSelection() { return excludeSelection; }
    protected TextSelection selectionOwner() {
        for (Node n = this; n != null; n = n.parent) {
            if (n.excludeSelection) break;
            if (n.selection != null) return n.selection;
        }
        return null;
    }
    public List<TextSelection.Part> selectedTexts() {
        TextSelection owner = selectionOwner();
        return owner == null ? List.of() : owner.parts();
    }
    public boolean selecting() {
        TextSelection owner = selectionOwner();
        return owner != null && owner.selecting();
    }
    public Node highlightText(String term) { return highlightText(() -> List.of(term)); }
    public Node highlightText(Supplier<List<String>> terms) {
        new Binding<>(owner, terms, v -> { highlights = List.copyOf(v); repaint(); });
        return this;
    }
    protected List<String> highlightTerms() {
        for (Node n = this; n != null; n = n.parent) if (!n.highlights.isEmpty()) return n.highlights;
        return List.of();
    }
    private Consumer<Menu> contextMenu;
    private Signal<Boolean> contextOpen;
    private Point contextPoint;
    public Node contextMenu(Signal<Boolean> open,Consumer<Menu> build) {
        contextMenu=build;
        contextOpen=open;
        new Binding<>(owner,open::get,on -> {
            if (!on || open!=contextOpen) return;
            if (!interactive()) { open.set(false); return; }
            Rect bounds=screenBounds();
            Point at=contextPoint==null?new Point(bounds.x(),bounds.bottom()):contextPoint;
            contextPoint=null;
            Menu menu=new Menu(this,null,open);
            menu.builder=build;
            menu.keys=true;
            runtime.openMenu(this,menu,at);
        });
        return this;
    }
    private Signal<Boolean> menuOpen;
    private Consumer<Point> menuPress;
    private boolean modal;
    private java.util.Map<Long, Runnable> shortcuts;
    public Node modal() {
        if (!modal) runtime.trackModal(owner);
        modal = true;
        return this;
    }
    public Node topModal() {
        if (!visible || invisible() || !enabled || ignore || !valid()) return null;
        for (int i = children.size() - 1; i >= 0; i--) {
            Node found = children.get(i).topModal();
            if (found != null) return found;
        }
        return modal ? this : null;
    }
    public enum Direction { INHERIT, LTR, RTL }
    private Direction direction = Direction.INHERIT;
    private Float baseline;
    private Align snapAlign;
    public Node direction(Direction value) { direction = Objects.requireNonNull(value); refreshDirection(); relayout(); return this; }
    private void refreshDirection() {
        resolveStyle();
        for (Node child:children) if (child.direction==Direction.INHERIT) child.refreshDirection();
    }
    public boolean rtl() {
        for (Node n = this; n != null; n = n.parent)
            if (n.direction != Direction.INHERIT) return n.direction == Direction.RTL;
        return false;
    }
    public Node baseline(float y) {
        if (!Float.isFinite(y)) throw new IllegalArgumentException("Invalid baseline");
        baseline = y;
        relayout();
        return this;
    }
    float outerBaseline(float height) {
        float top = resolved.margin() == null ? 0 : resolved.margin().top();
        return baseline == null ? height : top + baseline;
    }
    public Node snapAlign(Align value) { snapAlign = value; relayout(); return this; }
    public Align snapAlign() { return snapAlign; }
    public boolean isModal() { return modal; }
    public Node overlayShortcut(int modifiers, int key, Runnable fn) {
        if (shortcuts == null) shortcuts = new java.util.HashMap<>();
        shortcuts.put(((long)modifiers << 32) | Integer.toUnsignedLong(key), fn);
        return this;
    }
    public boolean runShortcut(int modifiers, int key) {
        if (shortcuts == null) return false;
        Runnable fn = shortcuts.get(((long)modifiers << 32) | Integer.toUnsignedLong(key));
        if (fn == null) return false;
        fn.run();
        return true;
    }
    public Node contextMenu(Consumer<Menu> build) { contextMenu = build; return this; }
    public Node popoverMenu(Consumer<Menu> build) { return contextMenu(build); }
    public Node popoverMenuButton(Consumer<Menu> build) {
        return popoverMenuButton(new Signal<>(false),Placement.DEFAULT,build);
    }
    public boolean popoverMenuOpen() { return menuOpen!=null && menuOpen.get(); }
    public Node popoverMenuButton(Signal<Boolean> open,Placement place,Consumer<Menu> build) {
        menuOpen=open;
        expanded(open::get);
        boolean[] last={false}, keyboardOpen={false};
        onPointer(e -> {
            if (e.kind()==PointerKind.PRESS && e.button()==0) {
                pressTaken=true;
                open.set(true);
            }
        });
        onKey(e -> {
            if (e.modifiers()!=0 || e.key()!=264 && e.key()!=265) return false;
            keyboardOpen[0]=true;
            last[0]=e.key()==265;
            open.set(true);
            return true;
        });
        onClick(() -> {
            keyboardOpen[0]=runtime.keyboardInput();
            open.set(!open.peek());
        });
        new Binding<>(owner,open::get,on -> {
            if (!on) return;
            if (!interactive()) { open.set(false); return; }
            Menu menu=new Menu(this,place,open);
            menu.last=last[0];
            last[0]=false;
            menu.builder=build;
            menu.keys=keyboardOpen[0];
            keyboardOpen[0]=false;
            Rect r=screenBounds();
            runtime.openMenu(this,menu,new Point(r.x(),r.bottom()));
        });
        return this;
    }
    public Node onMenuPress(Consumer<Point> fn) {
        menuPress = menuPress == null ? fn : menuPress.andThen(fn);
        return this;
    }
    public boolean editsText() {
        return this instanceof top.wxwind.minego.widget.TextEditor<?> || selection!=null && !excludeSelection;
    }
    public boolean openMenu(Point at, boolean pointer) {
        Consumer<Menu> build=contextMenu;
        if (editsText() && interactive()) {
            focus(true);
            if (build==null) build=Menu::editItems;
        }
        return showMenu(at,pointer,build);
    }
    private boolean showMenu(Point at, boolean pointer, Consumer<Menu> build) {
        if (build == null || !interactive()) return false;
        if (pointer && menuPress != null) menuPress.accept(at);
        if (contextOpen!=null) { contextPoint=at; contextOpen.set(true); return true; }
        Menu menu = new Menu(this,null,null);
        menu.builder=build;
        menu.keys=true;
        runtime.openMenu(this, menu, at);
        return true;
    }
    private boolean pressTaken;
    private Point dragOffset;
    public boolean pressTaken() { return pressTaken; }
    protected final void takePress() { pressTaken = true; }
    protected final void inViewScope(Runnable action) { runtime.resume(owner, action); }
    public static final class DraggableOptions {
        public Orientation axis=Orientation.BOTH;
        public Rect bounds;
        public boolean rigid;
        public UnaryOperator<Point> snap;
        public Animation animation=Animations.SMOOTH;
        public Signal<Boolean> dragging;
        public Consumer<Point> onDragEnd,onSettle;
        public Signal<Point> shown;
    }
    public Node draggable(Signal<Point> offset,DraggableOptions options) {
        Rect limit=options.bounds;
        if (limit!=null && (limit.width()<0 || limit.height()<0))
            throw new IllegalArgumentException("Negative drag bounds");
        var x=owner.own(new AnimatedFloat(offset.peek().x(),options.animation));
        var y=owner.own(new AnimatedFloat(offset.peek().y(),options.animation));
        class Drag implements Consumer<PointerEvent> {
            Point from,initial;
            boolean moving,pending;
            final top.wxwind.minego.motion.AnimationEngine clock=top.wxwind.minego.motion.AnimationEngine.current();
            long lastMove;
            Rect viewport() {
                Node root=Node.this;
                while (root.parent!=null) root=root.parent;
                return root.bounds();
            }
            Point constrain(Point p,boolean held) {
                if (limit==null) return p;
                if (held && !options.rigid) return new Point(
                        Ui.rubberband(p.x(),limit.x(),limit.right(),viewport().width()),
                        Ui.rubberband(p.y(),limit.y(),limit.bottom(),viewport().height()));
                return new Point(Math.clamp(p.x(),limit.x(),limit.right()),Math.clamp(p.y(),limit.y(),limit.bottom()));
            }
            void target(Point p) {
                if (moving) return;
                Point next=constrain(p,false);
                x.set(next.x());
                y.set(next.y());
            }
            @Override public void accept(PointerEvent e) {
                if (e.button()!=0) return;
                if (e.kind()==PointerKind.PRESS) {
                    from=e.window();
                    initial=new Point(x.peek(),y.peek());
                } else if (from!=null && e.kind()==PointerKind.MOVE) {
                    float dx=options.axis==Orientation.VERTICAL?0:e.window().x()-from.x();
                    float dy=options.axis==Orientation.HORIZONTAL?0:e.window().y()-from.y();
                    if (!moving && dx==0 && dy==0) return;
                    pressTaken=moving=true;
                    pending=false;
                    if (options.dragging!=null) options.dragging.set(true);
                    Point held=constrain(new Point(initial.x()+dx,initial.y()+dy),true);
                    lastMove=clock.now();
                    x.jump(held.x());
                    y.jump(held.y());
                    offset.set(held);
                } else if (from!=null) {
                    from=null;
                    if (!moving) return;
                    moving=false;
                    Point velocity=clock.now()-lastMove>100000000L?new Point(0,0):new Point(x.velocity(),y.velocity());
                    Point goal=new Point(x.peek(),y.peek());
                    if (options.snap!=null && e.kind()==PointerKind.RELEASE)
                        goal=options.snap.apply(constrain(new Point(Ui.project(goal.x(),velocity.x()),
                                Ui.project(goal.y(),velocity.y())),false));
                    goal=constrain(goal,false);
                    if (options.dragging!=null) options.dragging.set(false);
                    if (options.onDragEnd!=null) options.onDragEnd.accept(velocity);
                    pending=true;
                    offset.set(goal);
                    target(goal);
                    settled();
                }
            }
            void settled() {
                if (pending && x.settled().peek() && y.settled().peek()) {
                    pending=false;
                    if (options.onSettle!=null) options.onSettle.accept(new Point(x.peek(),y.peek()));
                }
            }
        }
        var drag=new Drag();
        new Binding<>(owner,offset::get,drag::target);
        new Binding<>(owner,() -> new Point(x.get(),y.get()),p -> {
            dragOffset=p;
            if (options.shown!=null) options.shown.set(p);
            mark(Dirty.PAINT | Dirty.INPUT);
        });
        new Binding<>(owner,() -> x.settled().get() && y.settled().get(),rest -> { if (rest) drag.settled(); });
        return onPointer(drag);
    }
    public Node draggable(Signal<Point> offset) { return draggable(offset, Orientation.BOTH, null, null); }
    public Node draggable(Signal<Point> offset, Orientation axes, Rect limit, UnaryOperator<Point> snap) {
        new Binding<>(owner, offset::get, p -> {
            dragOffset = p;
            mark(Dirty.PAINT | Dirty.INPUT);
        });
        return onPointer(new Consumer<>() {
            Point from, initial;
            @Override public void accept(PointerEvent e) {
                if (e.button() != 0) return;
                if (e.kind() == PointerKind.PRESS) {
                    from = e.window();
                    initial = offset.peek();
                } else if (from != null && e.kind() == PointerKind.MOVE) {
                    float dx = axes == Orientation.VERTICAL ? 0 : e.window().x() - from.x();
                    float dy = axes == Orientation.HORIZONTAL ? 0 : e.window().y() - from.y();
                    if (dx != 0 || dy != 0) pressTaken = true;
                    offset.set(clamp(new Point(initial.x() + dx, initial.y() + dy)));
                } else if (from != null) {
                    from = null;
                    if (pressTaken && snap != null && e.kind() == PointerKind.RELEASE)
                        offset.set(clamp(snap.apply(offset.peek())));
                }
            }
            private Point clamp(Point p) {
                if (limit == null) return p;
                return new Point(Math.clamp(p.x(), limit.x(), limit.right()), Math.clamp(p.y(), limit.y(), limit.bottom()));
            }
        });
    }
    public Node scrub(Signal<Double> value, double low, double high, double step) {
        return scrub(value, low, high, step, false, 2, null);
    }
    public Node scrub(Signal<Double> value, double low, double high, double step, boolean vertical,
                      float pixels, BiConsumer<Double, Double> end) {
        if (!(low <= high && step > 0 && pixels > 0) || !Double.isFinite(step) || !Float.isFinite(pixels))
            throw new IllegalArgumentException("Invalid scrub range or step");
        int scale = Math.max(0, java.math.BigDecimal.valueOf(step).stripTrailingZeros().scale());
        return onPointer(new Consumer<>() {
            double last, remainder, initial;
            @Override public void accept(PointerEvent e) {
                if (e.button() != 0) return;
                double at = vertical ? -e.window().y() : e.window().x();
                if (e.kind() == PointerKind.PRESS) {
                    initial = value.peek();
                    last = at;
                    remainder = 0;
                } else if (e.kind() == PointerKind.MOVE) {
                    boolean alt = (e.modifiers() & 4) != 0;
                    remainder += (at - last) / (alt ? pixels * 10 : pixels);
                    last = at;
                    long count = (long)remainder;
                    if (count == 0) return;
                    remainder -= count;
                    pressTaken = true;
                    double delta = count * step * (!alt && (e.modifiers() & 1) != 0 ? 10 : 1);
                    double next = Math.clamp(value.peek() + delta, low, high);
                    next = java.math.BigDecimal.valueOf(next).setScale(scale, java.math.RoundingMode.HALF_UP).doubleValue();
                    if (next != value.peek()) {
                        value.set(next);
                        setChanged();
                    }
                } else if (end != null && initial != value.peek() && e.kind() == PointerKind.RELEASE)
                    end.accept(initial, value.peek());
            }
        });
    }
    private Tooltip tooltip;
    private Tooltip tip() {
        if (tooltip == null) tooltip = new Tooltip();
        return tooltip;
    }
    public Node tooltip(Component value) { tip().text = value; return this; }
    public Node tooltip(Supplier<Component> value) {
        new Binding<>(owner, value, this::tooltip);
        return this;
    }
    public Node tooltipTruncated() { tip().onlyTruncated = true; return this; }
    public Node tooltipBase(Supplier<Component> text,Consumer<Container> render) {
        tip().render=render;
        return tooltip(text);
    }
    public Node tooltipAtPointer() { return tooltipAtPointer(Orientation.BOTH); }
    public Node tooltipAtPointer(Orientation axes) { tip().axes=axes; tip().anchor=Tooltip.Anchor.POINTER; return this; }
    public Node tooltipFollowsPointer() { return tooltipFollowsPointer(Orientation.BOTH); }
    public Node tooltipFollowsPointer(Orientation axes) { tip().axes=axes; tip().anchor=Tooltip.Anchor.FOLLOW; return this; }
    public Node tooltipPlacement(Tooltip.Side side, Align align, float offset) {
        tip().side = Objects.requireNonNull(side);
        tip().align = Objects.requireNonNull(align);
        tip().offset = offset;
        return this;
    }
    public Tooltip tooltipOptions() { return tooltip; }
    public Node tooltipHit(double x,double y) {
        return pick(x,y,false,true);
    }
    private Signal<Boolean> cut;
    public Readable<Boolean> truncated() {
        if (!valid()) return new Signal<>(false);
        if (cut == null) {
            cut = new Signal<>(textCut());
            watchLayout(() -> cut.set(textCut()));
        }
        return cut;
    }
    protected boolean textCut() {
        for (Node child : children) if (child.visible && child.textCut()) return true;
        return false;
    }
    private DragDrop.Hooks drag;
    int inputModifiers() { return runtime.modifiers(); }
    public Node dragLabel(Supplier<String> fn) { dragConfig().label=fn; return this; }
    public Node dragLook(Attr... attrs) { dragConfig().look = S.of(attrs); return this; }
    void paintDrag(PaintContext context, Style look) {
        Style saved = resolved;
        try {
            if (look != null) resolved = saved.merge(look);
            paint(context);
        } finally {
            resolved = saved;
        }
    }
    public <T> Node onDropOperation(Class<T> type, BiFunction<T, Integer, DragDrop.Operation> fn) {
        dragConfig().target(type).operation = fn == null ? null : (v, m) -> fn.apply(type.cast(v), m);
        return this;
    }
    DragDrop.Hooks dragHooks() { return drag; }
    private DragDrop.Hooks dragConfig() {
        if (drag == null) drag = new DragDrop.Hooks();
        return drag;
    }
    public Node drag(Object value) { return dragFrom(() -> value); }
    public Node dragFrom(Supplier<?> value) { dragConfig().source = value; return this; }
    public Node dragStartDistance(float distance) {
        dragConfig().distance = distance > 0 && Float.isFinite(distance) ? distance : 4;
        return this;
    }
    public Node onDragging(Consumer<Boolean> fn) { dragConfig().dragging = fn; return this; }
    public Node onDragMissed(Consumer<Point> fn) { dragConfig().missed = fn; return this; }
    public <T> Node onDrop(Class<T> type, BiConsumer<T, Point> fn) {
        dragConfig().target(type).drop = fn == null ? null : (v, p) -> fn.accept(type.cast(v), p);
        return this;
    }
    public <T> Node onDragOver(Class<T> type, BiConsumer<T, Boolean> fn) {
        dragConfig().target(type).over = fn == null ? null : (v, over) -> fn.accept(type.cast(v), over);
        return this;
    }
    public <T> Node onDragMove(Class<T> type, BiConsumer<T, Point> fn) {
        dragConfig().target(type).move = fn == null ? null : (v, p) -> fn.accept(type.cast(v), p);
        return this;
    }
    private Handlers handlers() {
        if (handlers == null) handlers = new Handlers();
        return handlers;
    }
    private boolean pass, ignore, tabStop = true;
    private boolean styleGroup;
    private Style groupHover, groupPressed, groupFocused;
    public Node group() { styleGroup = true; updateGroupChildren(); return this; }
    public Node groupHover(Attr... attrs) { groupHover = S.of(attrs); resolveStyle(); return this; }
    public Node groupPressed(Attr... attrs) { groupPressed = S.of(attrs); resolveStyle(); return this; }
    public Node groupFocused(Attr... attrs) { groupFocused = S.of(attrs); resolveStyle(); return this; }
    private void updateGroupChildren() {
        for (Node child : children) {
            if (child.groupHover != null || child.groupPressed != null || child.groupFocused != null)
                child.resolveStyle();
            if (!child.styleGroup) child.updateGroupChildren();
        }
    }
    private boolean dimDisabled = true;
    private boolean debug;
    public Node debug() { debug = true; repaint(); return this; }
    public interface Placer {
        Size contentSize();
        void place(float width, float height);
    }
    private Placer placer;
    public Node placer(Placer value) { placer = value; relayout(); return this; }
    public void place(float x, float y, float width, float height) {
        if (parent == null || !valid()) return;
        Insets p = parent.style().padding() == null ? Insets.ZERO : parent.style().padding();
        arrange(new Rect(parent.bounds.x() + p.left() + x, parent.bounds.y() + p.top() + y,
                Math.max(0, width), Math.max(0, height)));
    }
    public Node dimDisabled(boolean value) { dimDisabled = value; repaint(); return this; }
    private Supplier<Style> childExit;
    public Node childExit(Attr... attrs) {
        Style target = S.of(attrs);
        childExit = attrs.length == 0 ? null : () -> target;
        return this;
    }
    public Node childExit(Supplier<Style> target) { childExit = target; return this; }
    private boolean keepFocus, ring = true;
    private Float ringOffset;
    private Integer ringColor;
    private Consumer<Boolean> focusBinding;
    public Node keepFocus() { keepFocus = true; return this; }
    public boolean keepsFocus() {
        for (Node n = this; n != null; n = n.parent) if (n.keepFocus) return true;
        return false;
    }
    public Node focusRing(boolean show) { ring = show; repaint(); return this; }
    public Node focusRingOffset(float offset) { ringOffset = offset; repaint(); return this; }
    public Node focusRingColor(int color) { ringColor = color; repaint(); return this; }
    public boolean focusVisible() { return focused && runtime.keyboardInput(); }
    public <T> Node focusBind(Signal<T> signal, T key) {
        Objects.requireNonNull(key);
        focusable(true);
        focusBinding = active -> {
            if (active) signal.set(key);
            else if (Objects.equals(signal.peek(), key)) signal.set(null);
        };
        new Binding<>(owner, signal::get, value -> {
            if (Objects.equals(value, key)) focus();
            else if (focused && value == null) runtime.clearFocus(this);
        });
        return this;
    }
    public enum Orientation { HORIZONTAL, VERTICAL, BOTH }
    private Orientation group;
    private java.lang.ref.WeakReference<Node> lastStop;
    public Node focusGroup(Orientation value) { group = value; return this; }
    public Orientation focusGroup() { return group; }
    public Node enclosingGroup() {
        Node outer = null;
        for (Node n = parent; n != null; n = n.parent) {
            if (n.group != null) outer = n;
            if (n.modal) break;
        }
        return outer;
    }
    public Node groupEntry() {
        for (Node child : children) {
            if (!child.interactive() || !child.tabStop()) continue;
            Semantics state = child.semantics();
            if (state.selected() && (state.role() == Semantics.Role.TAB || state.role() == Semantics.Role.RADIO))
                return child;
        }
        Node stop = lastStop == null ? null : lastStop.get();
        if (stop != null && stop.attachedTo(this) && stop.interactive() && stop.tabStop()) return stop;
        return firstStop();
    }
    private Node firstStop() {
        for (Node child : children) {
            if (!child.interactive()) continue;
            if (child.tabStop()) return child;
            Node nested = child.firstStop();
            if (nested != null) return nested;
        }
        return null;
    }
    public Node hitTest(HitTest fn) { handlers().hit = fn; return this; }
    public Node observeInput(Consumer<InputEvent> fn) { handlers().observe = fn; return this; }
    public Node onChange(Runnable fn) {
        if (fn == null) return this;
        Runnable prior = handlers().change;
        handlers.change = prior == null ? fn : () -> { prior.run(); fn.run(); };
        return this;
    }
    public void setChanged() {
        if (!disposed() && handlers != null && handlers.change != null) handlers.change.run();
    }
    public void observe(InputKind kind, KeyEvent key, String text) {
        if (parent != null && !modal) parent.observe(kind, key, text);
        if (handlers != null && handlers.observe != null && interactive())
            handlers.observe.accept(new InputEvent(kind, key, text, null));
    }
    public void observePointer(PointerKind kind, double x, double y, int button) {
        if (parent != null && !modal) parent.observePointer(kind, x, y, button);
        if (handlers == null || handlers.observe == null || !interactive()) return;
        InputKind input = kind == PointerKind.PRESS ? InputKind.POINTER_DOWN : InputKind.POINTER_UP;
        handlers.observe.accept(new InputEvent(input, null, null, pointerEvent(kind, x, y, button)));
    }
    public Node onPress(Consumer<Boolean> fn) { handlers().press = fn; return this; }
    public Node onHover(Consumer<Boolean> fn) { handlers().hover = fn; return this; }
    public Node onFocus(Consumer<Boolean> fn) { handlers().focus = fn; return this; }
    public Node onFocusLeave(Runnable fn) { handlers().leave = fn; return this; }
    public Node onPressInside(Runnable fn) { handlers().inside = fn; return this; }
    public Node onPressOutside(Runnable fn) { handlers().outside = fn; return this; }
    public Node onPointerMove(BiConsumer<Float, Float> fn) { handlers().move = fn; return this; }
    public Node onPointer(Consumer<PointerEvent> fn) {
        if (fn == null) return this;
        Consumer<PointerEvent> prior = handlers().pointer;
        handlers.pointer = prior == null ? fn : fn.andThen(prior);
        return this;
    }
    public Node onKey(Predicate<KeyEvent> fn) {
        if (fn == null) return this;
        Predicate<KeyEvent> prior = handlers().key;
        handlers.key = prior == null ? fn : fn.or(prior);
        return this;
    }
    public Node onShortcut(int modifiers, int key, Runnable fn) {
        return onKey(e -> {
            if (e.key() != key || e.modifiers() != modifiers) return false;
            fn.run();
            return true;
        });
    }
    public Node onKeyUp(Predicate<KeyEvent> fn) { handlers().keyUp = fn; return this; }
    public Node onScroll(Predicate<ScrollEvent> fn) { handlers().scroll = fn; return this; }
    public Node ignoreInput(boolean value) {
        ignore = value;
        if (value) runtime.removing(this);
        return this;
    }
    public Node ignoreInput(Supplier<Boolean> value) {
        new Binding<>(owner, value, this::ignoreInput);
        return this;
    }
    public Node passThrough(boolean value) { pass = value; return this; }
    public Node passThrough(Supplier<Boolean> value) {
        new Binding<>(owner, value, this::passThrough);
        return this;
    }
    public boolean passesPointer() { return pass; }
    public Node tabStop(boolean value) { tabStop = value; return focusable(true); }
    public boolean tabStop() { return tabStop && focusable(); }
    public void focus() { focus(false); }
    public void focus(boolean preventScroll) { runtime.requestFocus(this, preventScroll); }
    public Node autoFocus() { return autoFocus(false); }
    public Node autoFocus(boolean preventScroll) { runtime.autoFocus(this, preventScroll); return this; }
    public boolean focusWithin() { return runtime.focusWithin(this); }
    public boolean pressed() { return pressed; }
    public boolean hasPress() { return handlers != null && handlers.press != null; }
    public boolean hasPointer() { return handlers != null && handlers.pointer != null; }
    public Point windowToLocal(double x, double y) {
        Point p = toLayout(x, y);
        return new Point(p.x() - bounds.x(), p.y() - bounds.y());
    }
    public Point localToWindow(float x, float y) { return toScreen(bounds.x() + x, bounds.y() + y); }
    public void dispatchPointer(PointerKind kind, double x, double y, int button) {
        if (kind == PointerKind.PRESS) pressTaken = false;
        if (!hasPointer()) return;
        handlers.pointer.accept(pointerEvent(kind, x, y, button));
    }
    private PointerEvent pointerEvent(PointerKind kind, double x, double y, int button) {
        Point p = windowToLocal(x, y);
        return new PointerEvent(kind, p.x(), p.y(), new Point((float)x, (float)y), button, runtime.modifiers());
    }
    public void dispatchMove(double x, double y) {
        if (pass || handlers == null || handlers.move == null) return;
        Point p = windowToLocal(x, y);
        handlers.move.accept(p.x(), p.y());
    }
    public boolean dispatchKey(KeyEvent event, boolean up) {
        Predicate<KeyEvent> fn = handlers == null ? null : up ? handlers.keyUp : handlers.key;
        return fn != null && fn.test(event);
    }
    public boolean dispatchScroll(double x, double y, double dx, double dy) {
        if (pass || handlers == null || handlers.scroll == null) return false;
        Point p = windowToLocal(x, y);
        return handlers.scroll.test(new ScrollEvent(p.x(), p.y(), dx, dy, runtime.modifiers()));
    }
    public void dispatchFocusLeave() {
        if (handlers != null && handlers.leave != null) handlers.leave.run();
    }
    public void collectPressObservers(Node hit, double x, double y, List<Runnable> observers) {
        if (!visible || invisible() || !enabled || ignore || life != Life.MOUNTED) return;
        if (handlers != null && (handlers.inside != null || handlers.outside != null)) {
            boolean inside = hit == null ? withinClip(x, y) && localContains(x, y) : hit.attachedTo(this);
            Runnable fn = inside ? handlers.inside : handlers.outside;
            if (fn != null) observers.add(() -> { if (interactive()) fn.run(); });
        }
        for (Node child : children) child.collectPressObservers(hit, x, y, observers);
    }
    private String debugName;
    private Semantics semantics = new Semantics(Semantics.Role.NONE, null, null, false, false);
    private final StyleAnimator animator;

    public Node() {
        runtime = UiRuntime.current();
        id = runtime.nextId();
        owner = new Owner(runtime.owner());
        animator = new StyleAnimator(this::present);
        runtime.mount(this);
    }
    protected Node(Owner owner) {
        runtime = UiRuntime.current();
        id = runtime.nextId();
        this.owner = owner;
        animator = new StyleAnimator(this::present);
    }
    public Owner owner() {
        return owner;
    }
    public Node parent() {
        return parent;
    }
    // Stable sort for drawing and picking only. Layout and keyboard order stay unchanged.
    List<Node> paintOrder() {
        for (Node n:children) if (n.resolved.zIndex()!=null && n.resolved.zIndex()!=0) {
            var sorted=new ArrayList<>(children);
            sorted.sort(java.util.Comparator.comparing((Node child) -> child.windowLayer)
                    .thenComparingInt(child -> child.resolved.zIndex()==null?0:child.resolved.zIndex()));
            return sorted;
        }
        return children;
    }
    public List<Node> children() {
        return List.copyOf(children);
    }
    public Rect bounds() {
        return bounds;
    }
    public boolean valid() { return life == Life.MOUNTED && !owner.closed(); }
    public Rect layoutBounds() { return bounds; }
    public Node hidden(Supplier<Boolean> value) { return visible(() -> !value.get()); }
    public Node hidden(boolean value) { return hidden(() -> value); }
    public void relayout() { mark(Dirty.MEASURE | Dirty.LAYOUT); }
    public void repaint() { mark(Dirty.PAINT); }
    public Node draw(BiConsumer<PaintContext, Rect> fn) { handlers().draw = fn; repaint(); return this; }
    public Node drawOver(BiConsumer<PaintContext, Rect> fn) { handlers().drawOver = fn; repaint(); return this; }
    public void scrollIntoView() { scrollIntoView(null, false); }
    public void scrollIntoView(Align align, boolean nearest) {
        reveal(null, align, nearest,null);
    }
    public void scrollIntoView(Align align,boolean nearest,Animation motion) {
        reveal(null,align,nearest,motion);
    }
    public void reveal(Rect local) { reveal(Objects.requireNonNull(local), null, false,null); }
    private void reveal(Rect local, Align align, boolean nearest, Animation motion) {
        if (!valid()) return;
        Node root = this;
        while (root.parent != null) root = root.parent;
        if ((root.dirty & (Dirty.MEASURE | Dirty.LAYOUT)) != 0) {
            runtime.afterLayout(() -> revealNow(local, align, nearest,motion));
        } else revealNow(local, align, nearest,motion);
    }
    private void revealNow(Rect local, Align align, boolean nearest, Animation motion) {
        if (!valid()) return;
        Rect r = local == null ? bounds : new Rect(bounds.x() + local.x(), bounds.y() + local.y(),
                local.width(), local.height());
        for (Node n = parent; n != null; n = n.parent) {
            if (n instanceof Container scroll && (scroll instanceof ScrollView ||
                    scroll.style().overflow()==Style.Overflow.SCROLL_X || scroll.style().overflow()==Style.Overflow.SCROLL_Y ||
                    scroll.style().overflow()==Style.Overflow.SCROLL)) {
                Align placement=align;
                if (n==parent && local==null && snapAlign!=null && n instanceof ScrollView v && v.snapsChildren())
                    placement=snapAlign;
                r=scroll.revealRect(r,placement,motion);
                if (nearest) break;
            }
        }
    }
    private Signal<Size> measuredSize;
    protected final void watchLayout(Runnable update) { runtime.watchGeometry(owner, update); }
    private Signal<Boolean> moving;
    public Readable<Boolean> transitioning() {
        if (!valid()) return new Signal<>(false);
        if (moving == null) {
            moving = new Signal<>(animationActive());
            watchLayout(() -> moving.set(animationActive()));
        }
        return moving;
    }
    public Size measureWithin(float width, float height) {
        return measure(Constraints.loose(width, height));
    }
    public Readable<Size> size() {
        if (!valid()) return new Signal<>(Size.ZERO);
        if (measuredSize == null) {
            measuredSize = new Signal<>(new Size(bounds.width(), bounds.height()));
            runtime.watchGeometry(owner, () -> measuredSize.set(new Size(bounds.width(), bounds.height())));
        }
        return measuredSize;
    }
    private record ViewOptions(Insets margin, float amount) {}
    private java.util.Map<ViewOptions, Signal<Boolean>> visibility;
    public Readable<Boolean> inView() { return inView(Insets.ZERO, 0); }
    public Readable<Boolean> inView(Insets margin, float amount) {
        if (!Float.isFinite(amount) || amount < 0 || amount > 1) throw new IllegalArgumentException("amount");
        if (!valid()) return new Signal<>(false);
        if (visibility == null) visibility = new java.util.HashMap<>();
        return visibility.computeIfAbsent(new ViewOptions(Objects.requireNonNull(margin), amount), options -> {
            Signal<Boolean> result = new Signal<>(false);
            Runnable update = () -> {
                Rect box = screenBounds(), part = visiblePart(box, margin);
                float area = part.width() * part.height();
                result.set(area > 0 && area >= amount * box.width() * box.height());
            };
            update.run();
            runtime.watchGeometry(owner, update);
            return result;
        });
    }
    protected final Rect visiblePart(Rect box, Insets margin) {
        if (!visible || invisible() || !valid() || parent == null) return Rect.ZERO;
        float x = box.x(), y = box.y(), right = box.right(), bottom = box.bottom();
        for (Node n = parent; n != null; n = n.parent) {
            if (!n.visible || n.invisible() || !n.valid()) return Rect.ZERO;
            if (n.parent != null && !n.clipsChildren()) continue;
            Rect clip = n.screenBounds();
            x = Math.max(x, clip.x() - margin.left());
            y = Math.max(y, clip.y() - margin.top());
            right = Math.min(right, clip.right() + margin.right());
            bottom = Math.min(bottom, clip.bottom() + margin.bottom());
        }
        return right <= x || bottom <= y ? Rect.ZERO : new Rect(x, y, right - x, bottom - y);
    }
    public Rect shown() {
        Rect r = visiblePart(screenBounds(), Insets.ZERO);
        if (r == Rect.ZERO) return Rect.ZERO;
        Point a = windowToLocal(r.x(), r.y()), b = windowToLocal(r.right(), r.bottom());
        return new Rect(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()),
                Math.abs(b.x() - a.x()), Math.abs(b.y() - a.y()));
    }
    public Style style() {
        return resolved;
    }
    public boolean disposed() {
        return life == Life.DISPOSED;
    }
    public boolean invisible() { return Boolean.TRUE.equals(resolved.invisible()); }
    public boolean visible() {
        return visible;
    }
    public boolean enabled() {
        return enabled;
    }
    public boolean attachedTo(Node root) {
        for (Node n = this; n != null; n = n.parent)
            if (n == root)
                return true;
        return false;
    }
    public Node debugName(String value) {
        debugName = value;
        return this;
    }
    public String debugName() {
        return debugName == null ? getClass().getSimpleName() : debugName;
    }
    public Node semantics(Semantics value) {
        semantics = value;
        return this;
    }
    private Component label, description;
    public enum Current { NONE, ITEM, PAGE, STAGE, LOCATION, DATE, TIME }
    private AccessState access;
    private Object automationKey;
    private AccessState access() {
        if (access == null) access = new AccessState();
        return access;
    }
    public Node key(Object value) {
        if (value != null && parent != null)
            for (Node n : parent.children)
                if (n != this && Objects.equals(n.automationKey, value))
                    throw new IllegalArgumentException("Duplicate sibling key " + value);
        automationKey = value;
        return this;
    }
    public Object key() { return automationKey; }
    public Node accessHidden(boolean value) { access().hidden=value; return this; }
    public boolean accessHidden() {
        for (Node n=this;n!=null;n=n.parent) if (n.invisible() || n.access!=null && n.access.hidden) return true;
        return false;
    }
    public Node accessDisabled(boolean value) { access().disabled=value; return this; }
    public Node accessMixed(boolean value) { access().mixed=value; return this; }
    public boolean accessMixed() { return access!=null && access.mixed; }
    public Node accessSelected(boolean value) { access().selected=value; return this; }
    public Node readOnly(boolean value) { access().readOnly=value; return this; }
    public Node activeDescendant(Node node) {
        if (node!=null && node.runtime!=runtime) throw new IllegalArgumentException("Different view");
        access().active=node;
        return this;
    }
    public Node activeDescendant() {
        Node n=access==null?null:access.active;
        return n!=null && n.valid() && n.visible() && !n.accessHidden()?n:null;
    }
    public Node labelledBy(Node node) { access().labelledBy=node; return this; }
    public Node keyShortcuts(Component keys) { access().shortcuts=keys; return this; }
    public Node positionInSet(int index,int size) { access().position=index; access.size=size; return this; }
    public Node busy(boolean value) { access().busy = value; return this; }
    public Node busy(Supplier<Boolean> value) { new Binding<>(owner, value, this::busy); return this; }
    public Node expanded(boolean value) { access().expanded = value; return this; }
    public Node expanded(Supplier<Boolean> value) { new Binding<>(owner, value, this::expanded); return this; }
    public Node current(Current value) { access().current = Objects.requireNonNull(value); return this; }
    public Node multiline(boolean value) { access().multiline = value; return this; }
    public Node step(double value) {
        if (!Double.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid step");
        access().step = value;
        return this;
    }
    public Node value(Component value) { access().value = value; return this; }
    public Node value(Supplier<Component> value) { new Binding<>(owner, value, this::value); return this; }
    public Node invalid(boolean value) { access().invalid = value; repaint(); return this; }
    public Node invalid(Supplier<Boolean> value) { new Binding<>(owner, value, this::invalid); return this; }
    public boolean invalid() { return access != null && access.invalid(); }
    protected void validationMessage(Component message) { access().validation = message; repaint(); }
    public Node error(Component message) { access().error = message; repaint(); return this; }
    public Node error(Supplier<Component> message) { new Binding<>(owner, message, this::error); return this; }
    public Node describedBy(Node node) { access().descriptions.add(node); return this; }
    public Node errorMessage(Node message) { access().message = message; return this; }
    private boolean inferLabel,accordion,disclosure;
    public Node labelFromChildren() { inferLabel=true; return this; }
    private void collectLabels(List<String> names) {
        for (Node child:children()) if (child.visible() && child.valid() && !child.accessHidden()) {
            Component text=child.accessLabel();
            if (text!=null && !text.getString().isBlank()) names.add(text.getString());
            else child.collectLabels(names);
        }
    }
    Component accessLabel() {
        if (accessHidden()) return null;
        if (access!=null && access.labelledBy!=null && access.labelledBy.valid() && !access.resolving) {
            access.resolving=true;
            try {
                Component name=access.labelledBy.accessLabel();
                if (name!=null) return name;
            } finally { access.resolving=false; }
        }
        if (label!=null || !inferLabel) return label==null?semantics.label():label;
        List<String> names=new ArrayList<>();
        collectLabels(names);
        return Component.literal(String.join(" ",names));
    }
    public Node accordionRoot() { accordion=true; return this; }
    private void disclosures(List<Node> buttons) {
        for (Node child:children()) if (child.interactive() && !child.accordion) {
            if (child.disclosure) buttons.add(child); else child.disclosures(buttons);
        }
    }
    public Node disclosure() {
        disclosure=true;
        return onKey(e -> {
            if (e.modifiers()!=0 || e.key()!=264 && e.key()!=265 && e.key()!=268 && e.key()!=269) return false;
            Node group=parent;
            while (group!=null && !group.accordion) group=group.parent;
            if (group==null) return false;
            List<Node> buttons=new ArrayList<>();
            group.disclosures(buttons);
            int i=buttons.indexOf(this);
            if (i<0) return false;
            int next=switch(e.key()) {
                case 268 -> 0;
                case 269 -> buttons.size()-1;
                case 264 -> Math.min(i+1,buttons.size()-1);
                default -> Math.max(0,i-1);
            };
            buttons.get(next).focus();
            return true;
        });
    }
    private Semantics.Role role;
    private boolean reportsChecked;
    public Node label(Component value) { label = value; return this; }
    public Node description(Component value) { description = value; return this; }
    public Node label(Supplier<Component> value) {
        new Binding<>(owner, value, this::label);
        return this;
    }
    public Node description(Supplier<Component> value) {
        new Binding<>(owner, value, this::description);
        return this;
    }
    public Node role(Semantics.Role value) { role = value; return this; }
    public Semantics semantics() {
        if (access == null && role == null && label == null && description == null && !reportsChecked && enabled) return semantics;
        Component detail = description == null ? semantics.description() : description;
        if (detail==null && tooltip!=null && tooltip.text!=null && !tooltip.text.equals(accessLabel())) detail=tooltip.text;
        return new Semantics(role == null ? semantics.role() : role, accessLabel(),
                access == null ? detail : access.describe(detail),
                access!=null && access.selected!=null?access.selected:reportsChecked ? checked : semantics.selected(),
                !enabled || semantics.disabled() || access!=null && access.disabled);
    }
    public Node semantics(Supplier<Semantics> value) {
        new Binding<>(owner, value,
                v -> semantics = v == null ? new Semantics(Semantics.Role.NONE, null, null, false, false) : v);
        return this;
    }
    private Style defaults;
    private Theme localTheme, inactiveTheme;
    private boolean selectionStyle;
    protected Point localPointer() { return toLayout(runtime.pointerX(), runtime.pointerY()); }

    /** Only drawing follows window activation. Application code keeps its configured palette. */
    public Theme drawnTheme() {
        if (runtime.windowActive()) return theme();
        for (Node n = this; n != null; n = n.parent) {
            if (n.localTheme != null || n.parent == null) {
                if (n.inactiveTheme == null) n.inactiveTheme = n.theme().inactive();
                return n.inactiveTheme;
            }
        }
        return theme();
    }
    public void refreshAppearance() {
        if (themedDefaults != null || selectionStyle) resolveStyle();
        for (Node child : children) child.refreshAppearance();
        repaint();
    }
    private Function<Theme, Style> themedDefaults;
    private Align alignSelf, justifySelf;
    private boolean spacer;
    public Node alignSelf(Align value) { alignSelf = value; relayout(); return this; }
    public Node justifySelf(Align value) { justifySelf = value; relayout(); return this; }
    public Align alignSelf() { return alignSelf; }
    public Align justifySelf() { return justifySelf; }
    public Node spacer() { spacer = true; relayout(); return this; }
    boolean flexibleSpace() { return spacer; }
    public Theme theme() {
        for (Node n = this; n != null; n = n.parent) if (n.localTheme != null) return n.localTheme;
        return Theme.light();
    }
    public Node themeScope(Supplier<Theme> source) {
        new Binding<>(owner, source, t -> { localTheme = t; inactiveTheme = null; refreshTheme(); });
        return this;
    }
    public Node themedStyle(Function<Theme, Style> fn) {
        themedDefaults = fn;
        resolveStyle();
        return this;
    }
    private Signal<Theme> observedTheme;
    public Theme observeTheme() {
        if (observedTheme == null) observedTheme = new Signal<>(theme());
        return observedTheme.get();
    }
    private void refreshTheme() {
        if (observedTheme != null) observedTheme.set(theme());
        if (themedDefaults != null || selectionStyle || defaults != null) resolveStyle();
        for (Node child : children) if (child.localTheme == null) child.refreshTheme();
        mark(Dirty.ALL);
    }
    protected <V> V inherited(Function<Style,V> property,V fallback) {
        for (Node n=this;n!=null;n=n.parent) {
            V value=property.apply(n.resolved);
            if (value!=null) return value;
        }
        return fallback;
    }
    protected float textOffset(float available,float width) {
        Align alignment=inherited(Style::textAlign,Align.START);
        float spare=available-width;
        if (alignment==Align.CENTER) return spare/2;
        return (alignment==Align.END)!=rtl()?spare:0;
    }
    protected Component styledText(Component text) {
        Boolean bold=inherited(Style::bold,null),italic=inherited(Style::italic,null);
        Boolean underline=inherited(Style::underline,null),strike=inherited(Style::strikethrough,null);
        if (bold==null && italic==null && underline==null && strike==null) return text;
        var base=net.minecraft.network.chat.Style.EMPTY;
        if (bold!=null) base=base.withBold(bold);
        if (italic!=null) base=base.withItalic(italic);
        if (underline!=null) base=base.withUnderlined(underline);
        if (strike!=null) base=base.withStrikethrough(strike);
        return Component.empty().withStyle(base).append(text);
    }
    public float inheritedFontSize() {
        for (Node n = this; n != null; n = n.parent) {
            if (n.resolved.fontSize() != null) return n.resolved.fontSize();
            if (n.localTheme != null) return n.localTheme.fontSize();
        }
        return Theme.light().fontSize();
    }
    public int inheritedTextColor() {
        for (Node n = this; n != null; n = n.parent) {
            if (n.resolved.textColor() != null) return n.resolved.textColor();
            if (n.localTheme != null) return n.localTheme.text();
        }
        return 0xffffffff;
    }
    public Node baseStyle(Attr... attrs) {
        defaults = defaults == null ? S.of(attrs) : defaults.merge(S.of(attrs));
        resolveStyle();
        return this;
    }
    public Node style(Attr... attrs) {
        return style(S.of(attrs));
    }
    public Node style(Style value) {
        base = value == null ? Style.EMPTY : value;
        resolveStyle();
        return this;
    }
    public Node style(Supplier<Style> value) {
        new Binding<>(owner, value, this::style);
        return this;
    }
    public Node visible(Supplier<Boolean> value) {
        new Binding<>(owner, value, v -> {
            visible = v;
            if (!v) runtime.removing(this);
            mark(Dirty.ALL);
        });
        return this;
    }
    public Node enabled(Supplier<Boolean> value) {
        new Binding<>(owner, value, v -> {
            selfEnabled = v;
            cascadeEnabled(parent == null || parent.enabled);
            if (!enabled) runtime.removing(this);
        });
        return this;
    }
    private void cascadeEnabled(boolean inherited) {
        boolean next = selfEnabled && inherited;
        if (next == enabled) return;
        enabled = next;
        resolveStyle();
        mark(Dirty.INPUT | Dirty.PAINT);
        for (Node child : children) child.cascadeEnabled(next);
    }
    public Node disabled(Supplier<Boolean> value) {
        return enabled(() -> !value.get());
    }
    public Node disabled(boolean value) { return disabled(() -> value); }
    public Node selected(boolean value) { return selected(() -> value); }
    public Node selected(Supplier<Boolean> value) {
        selectionStyle = true;
        return checked(value);
    }
    public Node checked(boolean value) { return checked(() -> value); }
    public Node checked(Supplier<Boolean> value) {
        reportsChecked = true;
        new Binding<>(owner, value, v -> {
            checked = v;
            resolveStyle();
        });
        return this;
    }
    public Node focusable(boolean value) {
        focusable = value;
        if (!value && focused) runtime.removing(this);
        return this;
    }
    public boolean focusable() {
        return focusable && visible && !invisible() && enabled && life == Life.MOUNTED;
    }
    public Node onClick(Runnable value) {
        click = value;
        focusable = true;
        return this;
    }
    public Runnable clickHandler() {
        return click;
    }
    @SuppressWarnings("unchecked")
    public <T extends Node> T ref(Ref<T> ref) {
        ref.set((T) this);
        owner.cleanup(() -> {
            if (ref.get() == this)
                ref.set(null);
        });
        return (T) this;
    }
    public Node children(Runnable content) {
        UiRuntime.current().children(this, content);
        return this;
    }
    private boolean windowLayer;
    public Node windowLayer() {
        if (parent != runtime.windowRoot()) throw new IllegalStateException("Expected window root");
        windowLayer = true;
        return this;
    }
    public void append(Node child) {
        if (life != Life.MOUNTED || owner.closed())
            throw new IllegalStateException("Cannot append to an inactive parent");
        if (this instanceof top.wxwind.minego.widget.Text)
            throw new IllegalArgumentException("Text cannot contain child nodes");
        if (child == this || isAncestorOf(child))
            throw new IllegalArgumentException("A UI node cannot contain itself or an ancestor");
        if (child.runtime != runtime)
            throw new IllegalArgumentException("Cannot move a UI node between runtimes");
        if (child.life != Life.MOUNTED)
            throw new IllegalStateException("Cannot mount node in " + child.life + " state: " + child.debugName());
        if (child.mounted && child.parent != this) {
            if (managesChildren() || child.managesChildren())
                throw new IllegalArgumentException("Cannot reparent a structural node or insert into its managed children");
            child.owner.moveTo(owner);
        }
        attach(child);
    }
    protected boolean managesChildren() { return false; }

    private void attach(Node child) {
        boolean moving = child.mounted;
        if (child.parent != null) child.unlink();
        child.mounted = true;
        child.parent = this;
        int index = children.size();
        if (!child.windowLayer) while (index > 0 && children.get(index-1).windowLayer) index--;
        children.add(index,child);
        if (moving) child.refreshTheme();
        mark(Dirty.MEASURE | Dirty.LAYOUT | Dirty.PAINT);
        child.cascadeEnabled(enabled);
        if (moving && !child.interactive()) runtime.removing(child);
    }
    public void reparentTo(Node next) {
        if (next == null)
            throw new IllegalArgumentException("parent");
        next.append(this);
    }
    public boolean reparentBefore(Node next, Node before) {
        if (next == null || before == null || before.parent != next || !before.valid()
                || !valid() || !next.valid() || next.runtime != runtime || next.attachedTo(this)
                || next.managesChildren() || managesChildren() || !owner.canMoveTo(next.owner)) return false;
        if (before == this) return true;
        next.append(this);
        next.children.remove(this);
        next.children.add(next.children.indexOf(before), this);
        return true;
    }
    protected void reorder(List<Node> order) {
        if (order.size() != children.size() || !new java.util.HashSet<>(order).containsAll(children)
                || new java.util.HashSet<>(order).size() != order.size())
            throw new IllegalArgumentException("Order must contain every current child exactly once");
        children.clear();
        children.addAll(order);
        mark(Dirty.LAYOUT | Dirty.PAINT | Dirty.INPUT);
    }
    public void detach() {
        if (parent == null) return;
        runtime.removing(this);
        unlink();
    }
    private void unlink() {
        if (parent == null) return;
        Node old = parent;
        parent = null;
        old.children.remove(this);
        old.mark(Dirty.MEASURE | Dirty.LAYOUT | Dirty.PAINT);
    }
    public void remove() {
        leave();
    }
    public void leave() {
        leave(false);
    }
    public void leaveRetained() {
        leave(true);
    }
    private void leave(boolean retainOwner) {
        if (life != Life.MOUNTED)
            return;
        if (!hasExit()) {
            close();
            return;
        }
        List<Layer> layers = new ArrayList<>();
        for (Node p = parent; p != null; p = p.parent) {
            layers.add(new Layer(p.bounds, p.pose(), p.resolved.opacity() == null ? 1 : p.resolved.opacity(),
                    p.clipsChildren() ? p.screenBounds() : null));
        }
        exitLayers = layers;
        Style override = resolved.exit() != null && parent != null && parent.childExit != null
                ? top.wxwind.minego.Ui.untrack(parent.childExit) : null;
        life = Life.EXITING;
        Cleanup cleanup = new Cleanup();
        cleanup.attempt(() -> runtime.removing(this));
        unlink();
        cleanup.attempt(() -> beginExit(override));
        if (!retainOwner) cleanup.attempt(owner::close);
        if (subtreeAnimationActive()) runtime.exit(this);
        else cleanup.attempt(this::close);
        cleanup.finish();
    }

    public boolean revive() {
        if (life != Life.EXITING || owner.closed()) return false;
        runtime.cancelExit(this);
        exitLayers = List.of();
        life = Life.MOUNTED;
        restoreSubtree();
        return true;
    }
    /** Reinsert a retained row into the structural parent which owns it. */
    protected final boolean reviveChild(Node child) {
        if (child.owner.parent() != owner || !child.revive()) return false;
        attach(child);
        return true;
    }
    private boolean hasExit() {
        return (resolved.exit() != null && resolved.transition() != null)
                || children.stream().anyMatch(Node::hasExit);
    }
    private void restoreSubtree() {
        resolveStyle();
        children.forEach(Node::restoreSubtree);
    }
    private void beginExit(Style override) {
        if (resolved.exit() != null)
            animator.retarget(base.merge(override == null ? resolved.exit() : override));
        for (Node child : children) child.beginExit(null);
    }
    private boolean isAncestorOf(Node value) {
        for (Node n = this; n != null; n = n.parent)
            if (n == value)
                return true;
        return false;
    }
    public Size measure(Constraints constraints) {
        if (!visible)
            return Size.ZERO;
        Style s = resolved;
        Insets p = s.padding() == null ? Insets.ZERO : s.padding();
        float maxW = constraints.maxWidth(), maxH = constraints.maxHeight();
        if (s.maxWidth()!=null) maxW=Math.min(maxW,s.maxWidth());
        if (s.maxHeight()!=null) maxH=Math.min(maxH,s.maxHeight());
        if (s.width() != null)
            maxW = Math.min(maxW, resolveLength(s.width(), constraints.maxWidth(), maxW));
        if (s.height() != null)
            maxH = Math.min(maxH, resolveLength(s.height(), constraints.maxHeight(), maxH));
        Size intrinsic = placer != null ? placer.contentSize() : measureContent(
                Constraints.loose(Math.max(0, maxW - p.horizontal()), Math.max(0, maxH - p.vertical())));
        float w = resolveLength(s.width(), constraints.maxWidth(), intrinsic.width() + p.horizontal()),
              h = resolveLength(s.height(), constraints.maxHeight(), intrinsic.height() + p.vertical());
        if (s.aspectRatio()!=null && s.aspectRatio()>0) {
            if (s.width()!=null && s.height()==null) h=w/s.aspectRatio();
            else if (s.height()!=null && s.width()==null) w=h*s.aspectRatio();
        }
        if (s.minWidth() != null)
            w = Math.max(w, s.minWidth());
        if (s.maxWidth() != null)
            w = Math.min(w, s.maxWidth());
        if (s.minHeight() != null)
            h = Math.max(h, s.minHeight());
        if (s.maxHeight() != null)
            h = Math.min(h, s.maxHeight());
        return new Size(constraints.width(w), constraints.height(h));
    }
    public Size measureOuter(Constraints constraints) {
        if (!visible)
            return Size.ZERO;
        Insets m = resolved.margin() == null ? Insets.ZERO : resolved.margin();
        Size size = measure(new Constraints(0, Math.max(0, constraints.maxWidth() - m.horizontal()), 0,
                Math.max(0, constraints.maxHeight() - m.vertical())));
        return new Size(size.width() + m.horizontal(), size.height() + m.vertical());
    }
    public void arrangeOuter(Rect outer) {
        Insets m = resolved.margin() == null ? Insets.ZERO : resolved.margin();
        float dx=0,dy=0;
        if (resolved.position()!=Style.Position.ABSOLUTE) {
            dx=resolved.left()!=null?resolved.left():resolved.right()!=null?-resolved.right():0;
            dy=resolved.top()!=null?resolved.top():resolved.bottom()!=null?-resolved.bottom():0;
        }
        arrange(new Rect(outer.x()+dx + m.left(), outer.y()+dy + m.top(), Math.max(0, outer.width() - m.horizontal()),
                Math.max(0, outer.height() - m.vertical())));
    }
    protected Size measureContent(Constraints constraints) {
        float w = 0, h = 0;
        for (Node child : children) {
            Size s = child.measureOuter(constraints);
            w = Math.max(w, s.width());
            h = Math.max(h, s.height());
        }
        return new Size(w, h);
    }
    public void arrange(Rect value) {
        Rect old = bounds;
        bounds = value;
        if (placer == null) arrangeChildren(value);
        else {
            Insets p = resolved.padding() == null ? Insets.ZERO : resolved.padding();
            runtime.resume(owner, () -> placer.place(Math.max(0, value.width() - p.horizontal()),
                    Math.max(0, value.height() - p.vertical())));
        }
        if (!old.equals(value)) {
            if (runtime.layoutAnimations() && old.width() > 0 && old.height() > 0)
                animator.moveFrom(old.x() - value.x(), old.y() - value.y());
            mark(Dirty.PAINT | Dirty.INPUT);
        }
        dirty &= ~(Dirty.MEASURE | Dirty.LAYOUT);
    }
    protected void arrangeChildren(Rect value) {
        Insets p = resolved.padding() == null ? Insets.ZERO : resolved.padding();
        Rect inner = new Rect(value.x() + p.left(), value.y() + p.top(),
                Math.max(0, value.width() - p.horizontal()), Math.max(0, value.height() - p.vertical()));
        for (Node child : children) {
            Size size = child.measureOuter(Constraints.loose(inner.width(), inner.height()));
            child.arrangeOuter(new Rect(inner.x(), inner.y(), size.width(), size.height()));
        }
    }
    public final void paint(PaintContext context) {
        if (!visible || invisible() || life == Life.DISPOSED)
            return;
        paintWithLayers(context, exitLayers.size() - 1);
    }
    private void paintWithLayers(PaintContext context, int index) {
        if (index >= 0) {
            Layer layer = exitLayers.get(index);
            pushTransform(context, layer.bounds(), layer.pose());
            context.pushOpacity(layer.opacity());
            try {
                if (layer.clip() != null) context.pushClip(layer.clip());
                try { paintWithLayers(context, index - 1); }
                finally { if (layer.clip() != null) context.popClip(); }
            } finally {
                context.popOpacity();
                popTransform(context);
            }
            return;
        }
        pushTransform(context, bounds, pose());
        float alpha = resolved.opacity() == null ? 1 : resolved.opacity();
        if (!selfEnabled && dimDisabled && !theme().disableAutoDimming()) alpha *= theme().disabledOpacity();
        context.pushOpacity(alpha);
        try {
            if (context.opacity() <= 0)
                return;
            paintSelf(context);
            if (handlers != null && handlers.draw != null) handlers.draw.accept(context, bounds);
            boolean clipped = clipsChildren();
            if (clipped)
                context.pushClip(screenBounds());
            try {
                for (Node child : paintOrder()) child.paint(context);
            } finally {
                if (clipped)
                    context.popClip();
            }
            paintOverlay(context);
            if (invalid()) context.border(bounds, 0, theme().danger(), 1, resolved.radius() == null ? 0 : resolved.radius());
            if (debug) {
                Insets p = resolved.padding() == null ? Insets.ZERO : resolved.padding();
                Insets m = resolved.margin() == null ? Insets.ZERO : resolved.margin();
                context.border(new Rect(bounds.x() - m.left(), bounds.y() - m.top(),
                        bounds.width() + m.horizontal(), bounds.height() + m.vertical()), 0, 0xffff9922, 1, 0);
                context.border(bounds, 0, 0xff3399ff, 1, 0);
                context.border(new Rect(bounds.x() + p.left(), bounds.y() + p.top(),
                        Math.max(0, bounds.width() - p.horizontal()), Math.max(0, bounds.height() - p.vertical())),
                        0, 0xff55cc55, 1, 0);
            }
            if (handlers != null && handlers.drawOver != null) handlers.drawOver.accept(context, bounds);
            if (ring && focusVisible()) {
                Theme palette = theme();
                float width = palette.focusRingWidth();
                float d = (ringOffset == null ? palette.focusRingOffset() : ringOffset) + width;
                context.border(new Rect(bounds.x() - d, bounds.y() - d,
                        Math.max(0, bounds.width() + 2 * d), Math.max(0, bounds.height() + 2 * d)),
                        0, ringColor == null ? palette.focus() : ringColor, width,
                        resolved.radius() == null || resolved.radius() <= 0 ? 0 : Math.max(0, resolved.radius() + d));
            }
            dirty &= ~Dirty.PAINT;
        } finally {
            context.popOpacity();
            popTransform(context);
        }
    }
    protected boolean clipsChildren() {
        return clip;
    }
    protected void paintOverlay(PaintContext context) {}
    public boolean hovered() {
        return hovered;
    }
    public boolean focused() {
        return focused;
    }
    public boolean interactive() {
        for (Node n = this; n != null; n = n.parent)
            if (!n.visible || n.invisible() || !n.enabled || n.ignore || n.life != Life.MOUNTED)
                return false;
        return true;
    }
    protected void paintSelf(PaintContext context) {
        int bg = resolved.background() == null ? 0 : resolved.background(),
            border = resolved.borderColor() == null ? 0 : resolved.borderColor();
        float bw = resolved.borderWidth() == null ? 0 : resolved.borderWidth(),
              radius = resolved.radius() == null ? 0 : resolved.radius();
        if (bg != 0 || bw > 0)
            context.border(bounds, bg, border, bw, radius);
    }
    private Transform pose() {
        Transform t = resolved.transform() == null ? Transform.IDENTITY : resolved.transform();
        return dragOffset == null ? t : t.withX(t.x() + dragOffset.x()).withY(t.y() + dragOffset.y());
    }
    private static void pushTransform(PaintContext c, Rect bounds, Transform t) {
        float ox = bounds.x() + bounds.width() * t.originX(), oy = bounds.y() + bounds.height() * t.originY();
        c.pose().pushPose();
        c.pose().translate(ox + t.x(), oy + t.y(), 0);
        c.pose().mulPose(Axis.ZP.rotationDegrees(t.rotate()));
        c.pose().scale(t.scaleX(), t.scaleY(), 1);
        c.pose().translate(-ox, -oy, 0);
    }
    private void popTransform(PaintContext c) {
        c.pose().popPose();
    }
    protected int applyOpacity(int color) {
        float opacity = resolved.opacity() == null ? 1 : resolved.opacity();
        int a = (color >>> 24) & 255;
        return (Math.round(a * opacity) << 24) | (color & 0xFFFFFF);
    }
    /** The control responsible for a press on this node, including a button label. */
    public Node pointerTarget() {
        for (Node n = this; n != null; n = n.parent)
            if (!n.pass && n.acceptsPointer()) return n;
        return null;
    }
    public boolean withinClip(double x, double y) {
        for (Node n = this; n != null; n = n.parent)
            if (n.clipsChildren() && !n.screenBounds().contains(x,y)) return false;
        return true;
    }
    public Node hit(double x, double y) {
        return hit(x, y, false);
    }
    public Node hoverHit(double x, double y) { return hit(x, y, true); }
    protected boolean overlayHit(double x, double y) { return false; }
    private Node hit(double x,double y,boolean hover) {
        return pick(x,y,hover,false);
    }
    private double hitDistance(double x,double y) {
        if (resolved.hitEdges()==null && (resolved.hitSlop()==null || resolved.hitSlop()<=0)) return 0;
        Point p=toLayout(x,y);
        double dx=Math.max(0,Math.max(bounds.x()-p.x(),p.x()-bounds.right()));
        double dy=Math.max(0,Math.max(bounds.y()-p.y(),p.y()-bounds.bottom()));
        return dx*dx+dy*dy;
    }
    private Node pick(double x,double y,boolean hover,boolean tip) {
        if (!visible || invisible() || !tip && !enabled || ignore || !valid()) return null;
        // A clip constrains descendants, never the control's own extended hit area.
        Node best=null;
        double distance=Double.POSITIVE_INFINITY;
        if (!clipsChildren() || screenBounds().contains(x,y)) {
            if (!tip && !pass && overlayHit(x,y)) return this;
            var ordered=paintOrder();
            for (int i=ordered.size()-1;i>=0;i--) {
                Node candidate=ordered.get(i).pick(x,y,hover,tip);
                if (candidate==null) continue;
                double d=candidate.hitDistance(x,y);
                if (d==0) return candidate;
                if (d<distance) {
                    best=candidate;
                    distance=d;
                }
            }
        }
        if (best!=null) return best;
        boolean watches=hover && (styleGroup || handlers!=null && (handlers.hover!=null || handlers.move!=null));
        return !pass && (acceptsPointer() || watches || tip && tooltip!=null) && localContains(x,y)?this:null;
    }
    public Node scrollHit(double x, double y) {
        if (!visible || invisible() || !enabled || ignore || life != Life.MOUNTED)
            return null;
        if (clipsChildren() && !screenBounds().contains(x, y))
            return null;
        var ordered=paintOrder();
        for (int i = ordered.size() - 1; i >= 0; i--) {
            Node hit = ordered.get(i).scrollHit(x, y);
            if (hit != null)
                return hit;
        }
        return !pass && (acceptsScroll() || handlers != null && handlers.scroll != null)
                && localContains(x, y) ? this : null;
    }
    public Point toLayout(double x, double y) {
        List<Node> path = new ArrayList<>();
        for (Node n = this; n != null; n = n.parent) path.add(n);
        double px = x, py = y;
        for (int i = path.size() - 1; i >= 0; i--) {
            Node n = path.get(i);
            Transform t = n.pose();
            double ox = n.bounds.x() + n.bounds.width() * t.originX(),
                   oy = n.bounds.y() + n.bounds.height() * t.originY();
            double tx = px - ox - t.x(), ty = py - oy - t.y();
            double rad = Math.toRadians(-t.rotate()), rx = tx * Math.cos(rad) - ty * Math.sin(rad),
                   ry = tx * Math.sin(rad) + ty * Math.cos(rad);
            if (Math.abs(t.scaleX()) < 1.0e-6 || Math.abs(t.scaleY()) < 1.0e-6)
                return new Point(Float.NaN, Float.NaN);
            px = rx / t.scaleX() + ox;
            py = ry / t.scaleY() + oy;
        }
        return new Point((float) px, (float) py);
    }
    public boolean localContains(double x, double y) {
        Point point = toLayout(x, y);
        Insets slop=resolved.hitInsets(resolved.hitEdges()!=null && rtl());
        return point.x()>=bounds.x()-Math.max(0,slop.left()) && point.x()<bounds.right()+Math.max(0,slop.right())
                && point.y()>=bounds.y()-Math.max(0,slop.top()) && point.y()<bounds.bottom()+Math.max(0,slop.bottom()) && (handlers == null || handlers.hit == null
                || handlers.hit.contains(point.x(), point.y(), bounds));
    }
    public Rect screenBounds() {
        Point a = toScreen(bounds.x(), bounds.y()), b = toScreen(bounds.right(), bounds.y()),
              c = toScreen(bounds.right(), bounds.bottom()), d = toScreen(bounds.x(), bounds.bottom());
        float left = Math.min(Math.min(a.x(), b.x()), Math.min(c.x(), d.x())),
              top = Math.min(Math.min(a.y(), b.y()), Math.min(c.y(), d.y())),
              right = Math.max(Math.max(a.x(), b.x()), Math.max(c.x(), d.x())),
              bottom = Math.max(Math.max(a.y(), b.y()), Math.max(c.y(), d.y()));
        return new Rect(left, top, right - left, bottom - top);
    }
    private Point toScreen(double x, double y) {
        Point p = new Point((float)x, (float)y);
        for (Node n = this; n != null; n = n.parent) {
            p = transform(p, n.bounds, n.pose());
            for (Layer layer : n.exitLayers) p = transform(p, layer.bounds(), layer.pose());
        }
        return p;
    }
    private static Point transform(Point point, Rect bounds, Transform t) {
        if (t == Transform.IDENTITY) return point;
        double ox = bounds.x() + bounds.width() * t.originX(), oy = bounds.y() + bounds.height() * t.originY();
        double x = (point.x() - ox) * t.scaleX(), y = (point.y() - oy) * t.scaleY();
        double rad = Math.toRadians(t.rotate()), sin = Math.sin(rad), cos = Math.cos(rad);
        return new Point((float)(x*cos - y*sin + ox + t.x()), (float)(x*sin + y*cos + oy + t.y()));
    }
    protected boolean acceptsPointer() {
        return click != null || focusable || hasPointer() || hasPress() || contextMenu != null
                || drag != null && drag.source != null;
    }
    public boolean acceptsScroll() {
        return false;
    }
    public boolean scroll(double x, double y, double sx, double sy) {
        return false;
    }
    public boolean pointerPressed(double x, double y, int button) {
        if (button != 0)
            return false;
        pressed(true);
        return true;
    }
    public boolean pointerReleased(double x, double y, int button) {
        pressed(false);
        return button == 0;
    }
    public boolean pointerDragged(double x, double y, int button, double dx, double dy) {
        return false;
    }
    public void hovered(boolean value) {
        if (hovered != value) {
            hovered = value;
            resolveStyle();
            if (styleGroup) updateGroupChildren();
            if (handlers != null && handlers.hover != null) handlers.hover.accept(value);
        }
    }
    public void pressed(boolean value) {
        if (pressed != value) {
            pressed = value;
            resolveStyle();
            if (styleGroup) updateGroupChildren();
            if (hasPress()) handlers.press.accept(value);
        }
    }
    public void focused(boolean value) {
        if (focused != value) {
            focused = value;
            if (!value && selection != null) selection.clear();
            if (value) {
                Node group = enclosingGroup();
                if (group != null) group.lastStop = new java.lang.ref.WeakReference<>(this);
            }
            resolveStyle();
            if (styleGroup) updateGroupChildren();
            if (focusBinding != null) focusBinding.accept(value);
            onFocus(value);
            if (handlers != null && handlers.focus != null) handlers.focus.accept(value);
        }
    }
    protected void onFocus(boolean value) {}
    public boolean keyPressed(int key, int scan, int modifiers) {
        return false;
    }
    public boolean keyReleased(int key, int scan, int modifiers) {
        return false;
    }
    public boolean charTyped(char c, int modifiers) {
        return false;
    }
    public void tick() {
        for (Node child : List.copyOf(children)) child.tick();
    }
    private void resolveStyle() {
        for (Node n = this; n != null; n = n.parent)
            if (n.life != Life.MOUNTED)
                return;
        Style composed = defaults == null ? base : defaults.spaced(theme().spacing() / 4).merge(base);
        if (selectionStyle) {
            Theme palette = drawnTheme();
            composed = S.of(S.checked(S.background(palette.accent()), S.textColor(palette.accentText()))).merge(composed);
        }
        if (themedDefaults != null) composed = themedDefaults.apply(drawnTheme()).merge(composed);
        Style next = composed.interaction(hovered, pressed, focused, enabled, checked);
        if (groupHover != null || groupPressed != null || groupFocused != null) {
            for (Node n = parent; n != null; n = n.parent) {
                if (!n.styleGroup) continue;
                if (n.hovered) next = next.merge(groupHover);
                if (n.pressed) next = next.merge(groupPressed);
                if (n.focused) next = next.merge(groupFocused);
                break;
            }
        }
        animator.retarget(next.directional(rtl()));
    }
    private void present(Style value) {
        Style old = resolved;
        resolved = value;
        if (invisible() && !Boolean.TRUE.equals(old.invisible())) runtime.removing(this);
        if (old.transition() != value.transition()) runtime.trackMatch(this, transitionMatch() != null);
        clip = Boolean.TRUE.equals(value.clip()) || value.overflow()!=null && value.overflow()!=Style.Overflow.VISIBLE;
        int flags = Dirty.PAINT | Dirty.INPUT;
        if (!Objects.equals(old.width(), value.width()) || !Objects.equals(old.height(), value.height())
                || !Objects.equals(old.minWidth(), value.minWidth())
                || !Objects.equals(old.maxWidth(), value.maxWidth())
                || !Objects.equals(old.minHeight(), value.minHeight())
                || !Objects.equals(old.maxHeight(), value.maxHeight())
                || !Objects.equals(old.padding(), value.padding()) || !Objects.equals(old.margin(), value.margin())
                || !Objects.equals(old.gap(), value.gap()) || !Objects.equals(old.columns(), value.columns())
                || !Objects.equals(old.gapX(),value.gapX())
                || !Objects.equals(old.gapY(),value.gapY())
                || !Objects.equals(old.grow(),value.grow())
                || !Objects.equals(old.shrink(),value.shrink())
                || !Objects.equals(old.columnSpan(),value.columnSpan())
                || !Objects.equals(old.rowSpan(),value.rowSpan())
                || !Objects.equals(old.tracks(),value.tracks())
                || !Objects.equals(old.aspectRatio(),value.aspectRatio())
                || !Objects.equals(old.left(),value.left())
                || !Objects.equals(old.right(),value.right())
                || !Objects.equals(old.top(),value.top())
                || !Objects.equals(old.bottom(),value.bottom())
                || !Objects.equals(old.hitSlop(),value.hitSlop())
                || !Objects.equals(old.lineHeight(),value.lineHeight())
                || !Objects.equals(old.fixedLineHeight(),value.fixedLineHeight())
                || !Objects.equals(old.letterSpacing(),value.letterSpacing())
                || !Objects.equals(old.baselineShift(),value.baselineShift())
                || !Objects.equals(old.caretWidth(),value.caretWidth())
                || !Objects.equals(old.order(),value.order())
                || !Objects.equals(old.rowStart(),value.rowStart())
                || !Objects.equals(old.columnStart(),value.columnStart())
                || !Objects.equals(old.maxLines(),value.maxLines())
                || !Objects.equals(old.tabSize(),value.tabSize())
                || !Objects.equals(old.caretColor(),value.caretColor())
                || !Objects.equals(old.placeholderColor(),value.placeholderColor())
                || !Objects.equals(old.selectionColor(),value.selectionColor())
                || !Objects.equals(old.wrap(),value.wrap())
                || !Objects.equals(old.reverse(),value.reverse())
                || !Objects.equals(old.autoFit(),value.autoFit())
                || !Objects.equals(old.noWrap(),value.noWrap())
                || !Objects.equals(old.breakAll(),value.breakAll())
                || !Objects.equals(old.basis(),value.basis())
                || !Objects.equals(old.repeatTrack(),value.repeatTrack())
                || !Objects.equals(old.justifyItems(),value.justifyItems())
                || !Objects.equals(old.alignContent(),value.alignContent())
                || !Objects.equals(old.rows(),value.rows())
                || !Objects.equals(old.autoRows(),value.autoRows())
                || !Objects.equals(old.autoColumns(),value.autoColumns())
                || !Objects.equals(old.autoFlow(),value.autoFlow())
                || !Objects.equals(old.position(),value.position())
                || !Objects.equals(old.overflow(),value.overflow())


                || old.align() != value.align() || old.justify() != value.justify()
                || !Objects.equals(old.singleLine(),value.singleLine())
                || !Objects.equals(old.ellipsis(),value.ellipsis())
                || !Objects.equals(old.wrapReverse(),value.wrapReverse())
                || !Objects.equals(old.bold(),value.bold())
                || !Objects.equals(old.italic(),value.italic())
                || !Objects.equals(old.fontSize(), value.fontSize()))
            flags |= Dirty.MEASURE | Dirty.LAYOUT;
        mark(flags);
    }
    public void mark(int flags) {
        dirty |= flags;
        if (parent != null && (flags & (Dirty.MEASURE | Dirty.LAYOUT)) != 0)
            parent.mark(Dirty.MEASURE | Dirty.LAYOUT);
    }
    public int dirty() {
        return dirty;
    }
    public boolean animationActive() {
        return animator.active();
    }
    public boolean subtreeAnimationActive() {
        if (animationActive())
            return true;
        for (Node child : children)
            if (child.subtreeAnimationActive())
                return true;
        return false;
    }
    public Object transitionMatch() {
        return resolved.transition() == null ? null : resolved.transition().match();
    }
    public void animateFrom(Rect previous, Style old) {
        if (parent != null) {
            Point a = parent.toLayout(previous.x(), previous.y()),
                  b = parent.toLayout(previous.right(), previous.bottom());
            if (!Float.isFinite(a.x()) || !Float.isFinite(b.y()))
                return;
            previous = new Rect(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.abs(b.x() - a.x()),
                    Math.abs(b.y() - a.y()));
        }
        animator.match(previous, bounds, old);
    }
    public void animateFrom(Rect previous) {
        animator.moveFrom(previous.x() - bounds.x(), previous.y() - bounds.y());
    }
    private static float resolveLength(Length length, float available, float intrinsic) {
        if (length == null || length.unit() == Length.Unit.AUTO)
            return intrinsic;
        // An indefinite scroll axis has no finite containing size. MyGo resolves
        // relative lengths along that axis using the child's natural content.
        if (!Float.isFinite(available) && length.unit() != Length.Unit.PX) return intrinsic;
        return switch (length.unit()) {
            case FILL, FR -> available;
            case PX -> length.value();
            case PERCENT -> available * length.value();
            case AUTO, MIN_CONTENT -> intrinsic;
        };
    }
    public void close() {
        if (life == Life.DISPOSED) return;
        if (life == Life.EXITING) runtime.cancelExit(this);
        life = Life.DISPOSED;
        Cleanup cleanup = new Cleanup();
        cleanup.attempt(() -> runtime.removing(this));
        unlink();
        runtime.trackMatch(this, false);
        for (Node child : List.copyOf(children)) cleanup.attempt(child::close);
        children.clear();
        exitLayers = List.of();
        cleanup.attempt(animator::close);
        cleanup.attempt(owner::close);
        cleanup.finish();
    }
}
