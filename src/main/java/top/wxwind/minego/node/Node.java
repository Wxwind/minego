package top.wxwind.minego.node;

import com.mojang.math.Axis;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.motion.StyleAnimator;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.widget.ScrollView;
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
    private Consumer<Menu> contextMenu, buttonMenu;
    private Consumer<Point> menuPress;
    private boolean modal;
    private java.util.Map<Long, Runnable> shortcuts;
    public Node modal() {
        if (!modal) runtime.trackModal(owner);
        modal = true;
        return this;
    }
    public Node topModal() {
        if (!visible || !enabled || ignore || !valid()) return null;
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
    public Node direction(Direction value) { direction = Objects.requireNonNull(value); relayout(); return this; }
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
        buttonMenu = build;
        return onClick(() -> {
            Rect r = screenBounds();
            showMenu(new Point(r.x(), r.bottom()), false, buttonMenu);
        });
    }
    public Node onMenuPress(Consumer<Point> fn) {
        menuPress = menuPress == null ? fn : menuPress.andThen(fn);
        return this;
    }
    public boolean openMenu(Point at, boolean pointer) { return showMenu(at, pointer, contextMenu); }
    private boolean showMenu(Point at, boolean pointer, Consumer<Menu> build) {
        if (build == null || !interactive()) return false;
        if (pointer && menuPress != null) menuPress.accept(at);
        Menu menu = new Menu();
        build.accept(menu);
        if (menu.empty() || !valid()) return false;
        runtime.openMenu(this, menu, at);
        return true;
    }
    private boolean pressTaken;
    private Point dragOffset;
    public boolean pressTaken() { return pressTaken; }
    protected final void takePress() { pressTaken = true; }
    protected final void inViewScope(Runnable action) { runtime.resume(owner, action); }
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
    public Node tooltipAtPointer() { tip().anchor = Tooltip.Anchor.POINTER; return this; }
    public Node tooltipFollowsPointer() { tip().anchor = Tooltip.Anchor.FOLLOW; return this; }
    public Node tooltipPlacement(Tooltip.Side side, Align align, float offset) {
        tip().side = Objects.requireNonNull(side);
        tip().align = Objects.requireNonNull(align);
        tip().offset = offset;
        return this;
    }
    public Tooltip tooltipOptions() { return tooltip; }
    public Node tooltipHit(double x, double y) {
        if (!visible || ignore || !valid() || clipsChildren() && !localContains(x, y)) return null;
        for (int i = children.size() - 1; i >= 0; --i) {
            Node hit = children.get(i).tooltipHit(x, y);
            if (hit != null) return hit;
        }
        return !pass && (tooltip != null || acceptsPointer()) && localContains(x, y) ? this : null;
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
    private boolean dimDisabled;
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
    private float ringOffset = 1;
    private int ringColor = 0xff7f9b62;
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
        if (!visible || !enabled || ignore || life != Life.MOUNTED) return;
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
        reveal(null, align, nearest);
    }
    public void reveal(Rect local) { reveal(Objects.requireNonNull(local), null, false); }
    private void reveal(Rect local, Align align, boolean nearest) {
        if (!valid()) return;
        Node root = this;
        while (root.parent != null) root = root.parent;
        if ((root.dirty & (Dirty.MEASURE | Dirty.LAYOUT)) != 0) {
            runtime.afterLayout(() -> revealNow(local, align, nearest));
        } else revealNow(local, align, nearest);
    }
    private void revealNow(Rect local, Align align, boolean nearest) {
        if (!valid()) return;
        Rect r = local == null ? bounds : new Rect(bounds.x() + local.x(), bounds.y() + local.y(),
                local.width(), local.height());
        for (Node n = parent; n != null; n = n.parent) {
            if (n instanceof ScrollView scroll) {
                r = scroll.revealRect(r, align);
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
    private Rect visiblePart(Rect box, Insets margin) {
        if (!visible || !valid() || parent == null) return Rect.ZERO;
        float x = box.x(), y = box.y(), right = box.right(), bottom = box.bottom();
        for (Node n = parent; n != null; n = n.parent) {
            if (!n.visible || !n.valid()) return Rect.ZERO;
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
    public Node error(Component message) { access().error = message; repaint(); return this; }
    public Node error(Supplier<Component> message) { new Binding<>(owner, message, this::error); return this; }
    public Node errorMessage(Node message) { access().message = message; return this; }
    Component accessLabel() { return label == null ? semantics.label() : label; }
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
        return new Semantics(role == null ? semantics.role() : role, accessLabel(),
                access == null ? detail : access.describe(detail),
                reportsChecked ? checked : semantics.selected(), !enabled || semantics.disabled());
    }
    public Node semantics(Supplier<Semantics> value) {
        new Binding<>(owner, value,
                v -> semantics = v == null ? new Semantics(Semantics.Role.NONE, null, null, false, false) : v);
        return this;
    }
    private Style defaults;
    private Theme localTheme;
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
        return Theme.LIGHT;
    }
    public Node themeScope(Supplier<Theme> source) {
        new Binding<>(owner, source, t -> { localTheme = t; refreshTheme(); });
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
        if (themedDefaults != null) resolveStyle();
        for (Node child : children) if (child.localTheme == null) child.refreshTheme();
        mark(Dirty.ALL);
    }
    public float inheritedFontSize() {
        for (Node n = this; n != null; n = n.parent) {
            if (n.resolved.fontSize() != null) return n.resolved.fontSize();
            if (n.localTheme != null) return n.localTheme.fontSize();
        }
        return Theme.LIGHT.fontSize();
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
        return baseStyle(S.checked(S.background(0xFF78945C), S.textColor(0xFFFFFFFF))).checked(value);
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
        return focusable && visible && enabled && life == Life.MOUNTED;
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
        if (s.width() != null)
            maxW = Math.min(maxW, resolveLength(s.width(), maxW, maxW));
        if (s.height() != null)
            maxH = Math.min(maxH, resolveLength(s.height(), maxH, maxH));
        Size intrinsic = placer != null ? placer.contentSize() : measureContent(
                Constraints.loose(Math.max(0, maxW - p.horizontal()), Math.max(0, maxH - p.vertical())));
        float w = resolveLength(s.width(), constraints.maxWidth(), intrinsic.width() + p.horizontal()),
              h = resolveLength(s.height(), constraints.maxHeight(), intrinsic.height() + p.vertical());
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
        arrange(new Rect(outer.x() + m.left(), outer.y() + m.top(), Math.max(0, outer.width() - m.horizontal()),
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
        if (!visible || life == Life.DISPOSED)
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
        context.pushOpacity(dimDisabled && !selfEnabled ? alpha * .5f : alpha);
        try {
            if (context.opacity() <= 0)
                return;
            paintSelf(context);
            if (handlers != null && handlers.draw != null) handlers.draw.accept(context, bounds);
            boolean clipped = clipsChildren();
            if (clipped)
                context.pushClip(screenBounds());
            try {
                for (Node child : children) child.paint(context);
            } finally {
                if (clipped)
                    context.popClip();
            }
            paintOverlay(context);
            if (invalid()) context.border(bounds, 0, 0xffcf493e, 1, resolved.radius() == null ? 0 : resolved.radius());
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
                float d = ringOffset;
                context.border(new Rect(bounds.x() - d, bounds.y() - d,
                        Math.max(0, bounds.width() + 2 * d), Math.max(0, bounds.height() + 2 * d)),
                        0, ringColor, 1, Math.max(0, (resolved.radius() == null ? 0 : resolved.radius()) + d));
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
            if (!n.visible || !n.enabled || n.ignore || n.life != Life.MOUNTED)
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
    private Node hit(double x, double y, boolean hover) {
        if (!visible || !enabled || ignore || life != Life.MOUNTED)
            return null;
        if (clipsChildren() && !screenBounds().contains(x, y))
            return null;
        if (!pass && overlayHit(x, y)) return this;
        for (int i = children.size() - 1; i >= 0; i--) {
            Node hit = children.get(i).hit(x, y, hover);
            if (hit != null)
                return hit;
        }
        boolean watches = hover && (styleGroup || handlers != null && (handlers.hover != null || handlers.move != null));
        return !pass && (acceptsPointer() || watches) && localContains(x, y) ? this : null;
    }
    public Node scrollHit(double x, double y) {
        if (!visible || !enabled || ignore || life != Life.MOUNTED)
            return null;
        if (clipsChildren() && !screenBounds().contains(x, y))
            return null;
        for (int i = children.size() - 1; i >= 0; i--) {
            Node hit = children.get(i).scrollHit(x, y);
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
        return bounds.contains(point.x(), point.y()) && (handlers == null || handlers.hit == null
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
        Style composed = defaults == null ? base : defaults.merge(base);
        if (themedDefaults != null) composed = themedDefaults.apply(theme()).merge(composed);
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
        animator.retarget(next);
    }
    private void present(Style value) {
        Style old = resolved;
        resolved = value;
        if (old.transition() != value.transition()) runtime.trackMatch(this, transitionMatch() != null);
        clip = Boolean.TRUE.equals(value.clip());
        int flags = Dirty.PAINT | Dirty.INPUT;
        if (!Objects.equals(old.width(), value.width()) || !Objects.equals(old.height(), value.height())
                || !Objects.equals(old.minWidth(), value.minWidth())
                || !Objects.equals(old.maxWidth(), value.maxWidth())
                || !Objects.equals(old.minHeight(), value.minHeight())
                || !Objects.equals(old.maxHeight(), value.maxHeight())
                || !Objects.equals(old.padding(), value.padding()) || !Objects.equals(old.margin(), value.margin())
                || !Objects.equals(old.gap(), value.gap()) || !Objects.equals(old.columns(), value.columns())
                || old.align() != value.align() || old.justify() != value.justify()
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
            case AUTO -> intrinsic;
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
