package top.wxwind.minego.runtime;

import top.wxwind.minego.node.Node;
import top.wxwind.minego.reactive.Scheduler;
import top.wxwind.minego.reactive.ReactiveAccess;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.List;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.motion.AnimationEngine;

/** Construction context matching MyGo's Current parent and component owner. */
public final class UiRuntime implements Disposable {
    private static final ThreadLocal<UiRuntime> CURRENT = new ThreadLocal<>();
    private final Owner rootOwner = new Owner(null);
    private final Deque<Owner> owners = new ArrayDeque<>();
    private final Deque<Node> parents = new ArrayDeque<>();
    private boolean building;
    private Node windowRoot;
    private top.wxwind.minego.widget.ToastViewport toasts;
    public top.wxwind.minego.widget.ToastViewport toasts() {
        return toasts!=null && toasts.valid() ? toasts : null;
    }
    public void toasts(top.wxwind.minego.widget.ToastViewport viewport) { toasts=viewport; }
    public Node windowRoot() { return windowRoot; }
    private long lastId;
    public interface MenuHost {
        void open(Node anchor, top.wxwind.minego.node.Menu menu,
                  top.wxwind.minego.layout.Point at);
    }
    private MenuHost menus;
    private int modals;
    public void trackModal(Owner owner) { modals++; owner.cleanup(() -> modals--); }
    public boolean hasModals() { return modals != 0; }
    public void menuHost(MenuHost host) { menus = host; }
    public void openMenu(Node anchor, top.wxwind.minego.node.Menu menu,
                         top.wxwind.minego.layout.Point at) {
        if (menus != null) menus.open(anchor, menu, at);
    }
    private double pointerX = Double.NaN, pointerY = Double.NaN;
    private boolean windowActive = true;
    public void pointer(double x, double y) { pointerX = x; pointerY = y; }
    public double pointerX() { return pointerX; }
    public double pointerY() { return pointerY; }
    public boolean windowActive() { return windowActive; }
    public void windowActive(boolean active) {
        if (windowActive == active) return;
        windowActive = active;
        windowRoot.refreshAppearance();
    }
    private boolean keyboardInput;
    private int modifiers;
    public int modifiers() { return modifiers; }
    public void modifiers(int value) { modifiers = value; }
    public long nextId() { return ++lastId; }
    public long now() { return animations.now(); }
    public boolean keyboardInput() { return keyboardInput; }
    public void keyboardInput(boolean value) { keyboardInput = value; }
    public void clearFocus(Node node) {
        if (focusOwner != null && focusOwner.get() == node) requestFocus.accept(null, true);
    }
    private final AnimationEngine animations = new AnimationEngine();
    private final List<Node> exiting = new ArrayList<>();
    private boolean layoutAnimations = true;
    private final java.util.Set<Node> matched = new java.util.LinkedHashSet<>();
    private java.util.function.Consumer<Node> removing = n -> {};
    private java.util.function.BiConsumer<Node, Boolean> requestFocus;
    private java.util.function.Supplier<Node> focusOwner;
    private final List<Runnable> beforeLayout = new ArrayList<>();
    private final List<Runnable> afterLayout = new ArrayList<>();
    private final java.util.Set<Runnable> geometry = new java.util.LinkedHashSet<>();
    public void focusHost(java.util.function.BiConsumer<Node, Boolean> request,
                          java.util.function.Supplier<Node> current) {
        requestFocus = request;
        focusOwner = current;
    }
    public void requestFocus(Node node, boolean preventScroll) {
        if (requestFocus != null) handler(() -> requestFocus.accept(node, preventScroll));
    }
    public boolean focusWithin(Node node) {
        Node current = focusOwner == null ? null : focusOwner.get();
        return current != null && current.attachedTo(node);
    }
    public void blur() {
        beforeLayout.clear();
        requestFocus(null,true);
    }
    public void autoFocus(Node node, boolean preventScroll) {
        beforeLayout.add(() -> requestFocus(node, preventScroll));
    }
    public void applyAutoFocus() {
        drain(beforeLayout);
    }
    private void drain(List<Runnable> queue) {
        if (queue.isEmpty()) return;
        List<Runnable> work = List.copyOf(queue);
        queue.clear();
        handler(() -> work.forEach(Runnable::run));
    }
    public void afterLayout(Runnable action) { afterLayout.add(action); }
    public void finishLayout() { drain(afterLayout); }
    public void watchGeometry(Owner owner, Runnable update) {
        geometry.add(update);
        owner.cleanup(() -> geometry.remove(update));
    }
    public void publishGeometry() {
        if (!geometry.isEmpty()) handler(() -> List.copyOf(geometry).forEach(Runnable::run));
    }

    public void onRemoving(java.util.function.Consumer<Node> listener) {
        removing = listener;
    }
    public void removing(Node subtree) {
        removing.accept(subtree);
    }
    public void trackMatch(Node node, boolean enabled) {
        if (enabled)
            matched.add(node);
        else
            matched.remove(node);
    }
    public boolean hasMatches() {
        return !matched.isEmpty();
    }
    public void forEachMatch(java.util.function.Consumer<Node> action) {
        matched.forEach(action);
    }

    public UiRuntime() {
        owners.push(rootOwner);
    }
    public static UiRuntime current() {
        UiRuntime value = CURRENT.get();
        if (value == null)
            throw new IllegalStateException(
                    "UI elements may only be created inside View, Children, Show, For or Dynamic");
        return value;
    }
    public static UiRuntime currentOrNull() {
        return CURRENT.get();
    }
    public Owner owner() {
        return owners.peek();
    }
    private top.wxwind.minego.style.Style tooltipStyle;
    public top.wxwind.minego.style.Style tooltipStyle() { return tooltipStyle; }
    public void tooltipStyle(top.wxwind.minego.style.Style value) { tooltipStyle=value; }
    public Owner rootOwner() {
        return rootOwner;
    }
    public Node parent() {
        return parents.peek();
    }
    public void mount(Node node) {
        Node parent = parent();
        if (parent != null)
            parent.append(node);
    }
    public void build(Node root, Runnable view) {
        if (building)
            throw new IllegalStateException("View is already being built");
        building = true;
        windowRoot = root;
        parents.push(root);
        try {
            // A nested screen never subscribes or attaches to the effect which opened it.
            ReactiveAccess.untrack(() -> {
                resume(root.owner(), () -> Scheduler.current().batch(view));
                return null;
            });
        } finally {
            parents.pop();
            building = false;
        }
    }
    public <T extends Node> T createRoot(Supplier<T> factory) {
        UiRuntime previous = CURRENT.get();
        CURRENT.set(this);
        try {
            return AnimationEngine.with(animations, factory);
        } finally {
            if (previous == null)
                CURRENT.remove();
            else
                CURRENT.set(previous);
        }
    }
    public void children(Node parent, Runnable content) {
        UiRuntime previous = CURRENT.get();
        CURRENT.set(this);
        parents.push(parent);
        owners.push(parent.owner());
        try {
            AnimationEngine.with(animations, content);
        } finally {
            owners.pop();
            parents.pop();
            if (previous == null)
                CURRENT.remove();
            else
                CURRENT.set(previous);
        }
    }
    public void owned(Owner owner, Node parent, Runnable content) {
        owner.markBoundary();
        parents.push(parent);
        List<Node> before = parent.children();
        try {
            resume(owner, () -> Scheduler.current().batch(content));
        } catch (RuntimeException | Error error) {
            Cleanup rollback = new Cleanup();
            for (Node child : parent.children())
                if (!before.contains(child))
                    rollback.attempt(child::close);
            rollback.attempt(owner::close);
            rollback.suppressOn(error);
            throw error;
        } finally {
            parents.pop();
        }
    }
    /** Restore the window and clock captured when the computation was constructed. */
    public void resume(Owner scope, Runnable action) {
        UiRuntime previous = CURRENT.get();
        CURRENT.set(this);
        owners.push(scope);
        try {
            AnimationEngine.with(animations, () -> ReactiveAccess.within(scope, action));
        } finally {
            owners.pop();
            if (previous == null)
                CURRENT.remove();
            else
                CURRENT.set(previous);
        }
    }
    public void handler(Runnable action) {
        resume(rootOwner, () -> Scheduler.current().batch(action));
    }
    public void exit(Node node) {
        if (!exiting.contains(node))
            exiting.add(node);
    }
    public void paintExits(PaintContext context) {
        for (Node node : List.copyOf(exiting)) node.paint(context);
    }
    public void cancelExit(Node node) {
        exiting.remove(node);
    }
    public void finishExits() {
        if (exiting.isEmpty())
            return;
        Cleanup cleanup = new Cleanup();
        for (Node node : List.copyOf(exiting)) {
            if (node.subtreeAnimationActive() && !node.disposed())
                continue;
            exiting.remove(node);
            cleanup.attempt(node::close);
        }
        cleanup.finish();
    }
    public boolean stepAnimations() {
        handler(animations::step);
        return animations.active();
    }
    public void motionPreference(top.wxwind.minego.motion.MotionPreference value) {
        animations.preference(value);
    }
    public void useManualClock(long startNanos) {
        animations.useManualClock(startNanos);
    }
    public void advanceClock(long nanos) {
        animations.advance(nanos);
    }
    public boolean animating() {
        return animations.active();
    }
    public boolean layoutAnimations() {
        return layoutAnimations;
    }
    public void layoutAnimations(boolean value) {
        layoutAnimations = value;
    }
    @Override
    public void close() {
        Cleanup cleanup = new Cleanup();
        for (Node node : List.copyOf(exiting)) cleanup.attempt(node::close);
        matched.clear();
        requestFocus = null;
        menus = null;
        focusOwner = null;
        beforeLayout.clear();
        afterLayout.clear();
        geometry.clear();
        removing = n -> {};
        exiting.clear();
        cleanup.attempt(rootOwner::close);
        // A callback can close its own window. The surrounding scopes still have
        // matching finally blocks and must pop their own entries.
        cleanup.attempt(animations::close);
        cleanup.finish();
    }
}
