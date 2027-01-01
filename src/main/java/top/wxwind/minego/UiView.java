package top.wxwind.minego;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.style.Style;
import top.wxwind.minego.style.S;
import top.wxwind.minego.style.Length;
import top.wxwind.minego.widget.ScrollView;
import top.wxwind.minego.widget.Layers;
import top.wxwind.minego.node.*;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.runtime.Disposable;
import top.wxwind.minego.runtime.Cleanup;
import top.wxwind.minego.runtime.UiRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/** One retained tree. Resize in logical GUI pixels and close on screen removal. */
public final class UiView implements Disposable {
    private final UiRuntime runtime = new UiRuntime();
    private final Container root;
    private Node modal, menuLayer, menuAnchor, editingAnchor;
    private Menu activeMenu;
    private record LayerFocus(Node layer, Node previous) {}
    private final java.util.Deque<LayerFocus> restore = new java.util.ArrayDeque<>();
    private Node inputRoot() { return modal == null ? root : modal; }
    private Node inputParent(Node n) { return n == modal ? null : n.parent(); }
    private void syncModal() {
        if (menuLayer != null && (!menuLayer.valid() || !menuAnchor.interactive() || !menuAnchor.attachedTo(root))) {
            Node stale = menuLayer;
            menuLayer = menuAnchor = null;
            if (editingAnchor!=null && (!editingAnchor.interactive() || !editingAnchor.attachedTo(root)))
                editingAnchor.focused(false);
            editingAnchor=null;
            activeMenu=null;
            stale.close();
        }
        Node next = runtime.hasModals() ? root.topModal() : null;
        if (modal == next) return;
        modal = next;
        Node saved = focused;
        while (!restore.isEmpty()) {
            Node layer = restore.peek().layer();
            if (layer.interactive() && layer.attachedTo(root)) break;
            saved = restore.pop().previous();
        }
        if (next != null && (restore.isEmpty() || restore.peek().layer() != next))
            restore.push(new LayerFocus(next, saved));
        if (captured != null && !captured.attachedTo(inputRoot())) cancelCapture();
        if (drag.active()) drag.finish(null, 0, 0);
        if (saved != null && saved.attachedTo(inputRoot()) && saved.interactive() && saved.focusable()) focus(saved);
        else {
            focus(null);
            if (next != null && !(next instanceof Layers.Backdrop back && back.anchored())
                    && !(next==menuLayer && activeMenu.startsUnfocused())) moveFocus(true);
        }
    }
    private void openMenu(Node anchor, Menu menu, Point at) {
        if (menuLayer != null) menuLayer.close();
        activeMenu=menu;
        menuAnchor = anchor;
        if (anchor==focused && anchor.editsText()) editingAnchor=anchor;
        runtime.children(root, () -> {
            menuLayer = Ui.box().style(S.width(Length.FILL), S.height(Length.FILL)).themeScope(anchor::observeTheme).modal();
            try { menu.mount(menuLayer, at); }
            catch (RuntimeException | Error ex) { menuLayer.close(); throw ex; }
        });
        syncModal();
    }
    private boolean contextMenu(Node target, Point at, boolean pointer) {
        for (Node n = target; n != null; n = n.parent()) {
            if (n.openMenu(at, pointer)) return true;
            if (n == inputRoot()) break;
        }
        return false;
    }
    private final DragDrop drag = new DragDrop();
    private final Tooltip.Host tips = new Tooltip.Host();
    public Component tooltip() { return tips.content(runtime.now()); }
    private final List<Node> hoverPath = new ArrayList<>();
    private Node hovered, captured, focused, keyboard;
    private int captureButton;
    private int width, height;
    private double pointerX = Double.NaN, pointerY = Double.NaN;
    private boolean resized;
    private record Match(Node node, Rect rect, Style style) {}
    private Map<Object, Match> matches = new HashMap<>();
    private UiView(Runnable view, Long clock) {
        if (clock != null)
            runtime.useManualClock(clock);
        root = runtime.createRoot(() -> new Container(Flow.BOX));
        root.debugName("ViewRoot");
        runtime.onRemoving(this::releaseSubtree);
        runtime.menuHost(this::openMenu);
        runtime.focusHost((node, preventScroll) -> {
            if (node == null) focus(null);
            else if (node.attachedTo(inputRoot()) && node.interactive() && node.focusable())
                focus(node, !preventScroll && captured == null);
        }, () -> focused);
        try {
            runtime.build(root, view);
        } catch (RuntimeException | Error failure) {
            Cleanup rollback = new Cleanup();
            rollback.attempt(this::close);
            rollback.suppressOn(failure);
            throw failure;
        }
    }
    public static UiView create(Runnable view) {
        return new UiView(view, null);
    }
    public static UiView manual(Runnable view, long start) {
        return new UiView(view, start);
    }
    public Node root() {
        return root;
    }
    public void useManualClock(long startNanos) {
        runtime.useManualClock(startNanos);
    }
    public boolean animating() {
        return runtime.animating();
    }
    public void modifiers(int value) { runtime.modifiers(value); }
    public void headlessFrame() {
        validateInteraction();
        if (root.disposed()) return;
        runtime.stepAnimations();
        if (root.disposed()) return;
        runtime.finishExits();
        if (modal != null || runtime.hasModals()) runtime.handler(this::syncModal);
        runtime.applyAutoFocus();
        arrangeRoot();
        runtime.finishLayout();
        arrangeRoot();
        updateMatches();
        runtime.publishGeometry();
        if (Double.isFinite(pointerX)) runtime.handler(() -> updateHover(pointerX, pointerY));
        boolean keys = focused != null && focused.focusVisible();
        Node tip = keys ? focused : Double.isFinite(pointerX) ? inputRoot().tooltipHit(pointerX, pointerY) : null;
        if (drag.active() || captured != null || width <= 10 || height <= 8) {
            tips.dismiss(runtime.now());
        } else {
            tips.update(tip, keys, pointerX, pointerY, runtime.now());
        }
        tips.layout(runtime,root,width,height);
    }
    private void arrangeRoot() {
        if ((root.dirty() & (Dirty.MEASURE | Dirty.LAYOUT)) != 0) {
            runtime.layoutAnimations(!resized);
            try {
                root.arrange(new Rect(0, 0, width, height));
            } finally {
                runtime.layoutAnimations(true);
                resized = false;
            }
        }
    }
    public void advanceHeadless(long nanos) {
        runtime.advanceClock(nanos);
        headlessFrame();
    }
    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        resized = true;
        root.mark(Dirty.ALL);
    }
    public void blur() { runtime.blur(); }
    /** Losing the window cancels gestures, but preserves keyboard focus for the return. */
    public void windowActive(boolean active) {
        if (active==runtime.windowActive()) return;
        runtime.handler(() -> {
            runtime.windowActive(active);
            if (active) return;
            drag.finish(null,0,0);
            cancelCapture();
            if (keyboard!=null) {
                Node held=keyboard;
                keyboard=null;
                held.pressed(false);
            }
            runtime.modifiers(0);
        });
    }
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        windowActive(Minecraft.getInstance().isWindowActive());
        pointerX = mouseX;
        pointerY = mouseY;
        headlessFrame();
        PaintContext context = new PaintContext(graphics, Minecraft.getInstance().font);
        root.paint(context);
        runtime.paintExits(context);
        drag.paint(context);
        if (!drag.active() && captured == null) tips.paint(context, runtime.now(), width, height);
    }
    public void mouseMoved(double x, double y) {
        runtime.handler(() -> {
            runtime.keyboardInput(false);
            if (x != pointerX || y != pointerY) tips.pointerMoved(runtime.now());
            updateHover(x, y);
            if (captured == null && !drag.active())
                for (Node n = hovered; n != null; n = inputParent(n)) n.dispatchMove(x, y);
        });
    }
    public Component narration() {
        validateInteraction();
        Node value = focused != null ? focused : hovered;
        if (value!=null && !value.accessHidden()) {
            Node active=value.activeDescendant();
            if (active!=null && active.attachedTo(inputRoot()) && active.semantics().label()!=null) value=active;
        }
        if (value == null || value.accessHidden() || value.semantics().label() == null)
            return null;
        Semantics s = value.semantics();
        Component result = s.description() == null
                ? s.label()
                : Component.empty().append(s.label()).append(". ").append(s.description());
        if (s.role() == Semantics.Role.CHECKBOX && !value.accessMixed() && !(value instanceof top.wxwind.minego.widget.Checkbox box && box.mixed()))
            result = Component.empty().append(result).append(". ").append(
                    Component.translatable(s.selected() ? "options.on" : "options.off"));
        return result;
    }
    public boolean mouseClicked(double x, double y, int button) {
        if (menuLayer!=null && modal==menuLayer && menuLayer.hit(x,y)==menuLayer) {
            boolean consume=activeMenu.swallowOutside() || menuAnchor.screenBounds().contains(x,y);
            runtime.handler(menuLayer::close);
            runtime.handler(this::syncModal);
            if (consume) return true;
        }
        while (modal instanceof Layers.Backdrop back && back.outside(x,y)) {
            boolean consumed = event(() -> back.dismissOutside(x,y));
            runtime.handler(this::syncModal);
            if (consumed || modal==back) return true;
        }
        return event(() -> {
            if (drag.active()) return true;
            tips.dismiss(runtime.now());
            runtime.keyboardInput(false);
            updateHover(x, y);
            Node target = inputRoot().hit(x, y);
            if (button == 1 && contextMenu(target, new Point((float)x, (float)y), true)) return true;
            List<Runnable> observers = new ArrayList<>();
            inputRoot().collectPressObservers(target, x, y, observers);
            if (target != null) target.observePointer(Node.PointerKind.PRESS, x, y, button);
            if (target == null) focus(null);
            else if (!target.keepsFocus()) focus(target.focusable() ? target : focusableAncestor(target), false);
            boolean took = false;
            if (target != null && target.interactive() && target.attachedTo(root)
                    && (button == 0 || target.hasPointer())) {
                cancelCapture();
                if (button == 0) drag.press(target, x, y);
                captured = target;
                captureButton = button;
                target.dispatchPointer(Node.PointerKind.PRESS, x, y, button);
                if (captured == target) {
                    took = (button == 0 && target.pointerPressed(x, y, button)) || target.hasPointer();
                    if (!took) captured = null;
                }
            }
            observers.forEach(Runnable::run);
            return took || modal != null;
        });
    }
    private void cancelCapture() {
        Node target = captured;
        if (target == null) return;
        captured = null;
        try {
            target.observePointer(Node.PointerKind.CANCEL, pointerX, pointerY, captureButton);
            target.dispatchPointer(Node.PointerKind.CANCEL, pointerX, pointerY, captureButton);
        } finally {
            if (target != keyboard) target.pressed(false);
        }
    }
    public boolean mouseReleased(double x, double y, int button) {
        validateInteraction();
        if (button == 0) {
            boolean dragged = drag.active();
            runtime.handler(() -> drag.finish(inputRoot(), x, y));
            if (dragged) return true;
        }
        if (captured == null || captureButton != button) return false;
        Node target = captured;
        captured = null;
        // MyGo input.go dispatches release first. Commit its writes before checking activation.
        runtime.handler(() -> {
            try {
                target.observePointer(Node.PointerKind.RELEASE, x, y, button);
                target.dispatchPointer(Node.PointerKind.RELEASE, x, y, button);
            } finally {
                if (button == 0 && target != keyboard) target.pointerReleased(x, y, button);
            }
        });
        if (button == 0 && !target.pressTaken() && target.attachedTo(root) && target.interactive()
                && target.clickHandler() != null) {
            Node hit = inputRoot().hit(x, y);
            if (hit != null && hit.attachedTo(target)) runtime.handler(target.clickHandler());
        }
        return true;
    }
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return event(() -> {
            validateInteraction();
            pointerX = x;
            pointerY = y;
            if (button == 0 && drag.move(inputRoot(), x, y, this::cancelCapture)) return true;
            if (captured == null || captureButton != button) return false;
            Node target = captured;
            target.dispatchPointer(Node.PointerKind.MOVE, x, y, button);
            return target != captured || target.pointerDragged(x, y, button, dx, dy) || target.hasPointer();
        });
    }
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        return event(() -> {
            Node hit = inputRoot().scrollHit(x, y);
            for (Node n = hit; n != null; n = inputParent(n))
                if (n.dispatchScroll(x, y, sx * 18, -sy * 18)) return true;
            for (Node n = hit; n != null; n = inputParent(n))
                if (!n.passesPointer() && n.scroll(x, y, sx, sy)) {
                    tips.scrolled(n, runtime.now());
                    return true;
                }
            return modal != null;
        });
    }
    public boolean keyPressed(int key, int scan, int modifiers) {
        return event(() -> {
            if (key == 256 && tooltip() != null) {
                tips.dismiss(runtime.now());
                if (modal == null) return true;
            }
            runtime.keyboardInput(true);
            if (key == 256 && drag.active()) {
                drag.finish(null, 0, 0);
                return true;
            }
            validateInteraction();
            Node.KeyEvent input = new Node.KeyEvent(key, scan, modifiers);
            if (focused != null) focused.observe(Node.InputKind.KEY_DOWN, input, null);
            if (focused != null && focused.dispatchKey(input, false)) return true;
            boolean editor = focused instanceof top.wxwind.minego.widget.TextInput
                    || focused instanceof top.wxwind.minego.widget.TextArea;
            if (focused != null && (editor || key != 258) && focused.keyPressed(key, scan, modifiers)) return true;
            if (!editor || key == 258 || (modifiers & 6) != 0 || key >= 290)
                for (Node n = focused == null ? null : inputParent(focused); n != null; n = inputParent(n))
                    if (n.dispatchKey(input, false)) return true;
            if (focused != null && (key == 348 && modifiers == 0 || key == 299 && modifiers == 1)) {
                Rect box = focused.screenBounds();
                if (contextMenu(focused, new Point(box.x(), box.bottom()), false)) return true;
            }
            if (modal != null && modal.runShortcut(modifiers, key)) return true;
            if (modal!=null && modal==menuLayer && modifiers==0 && focused==null && activeMenu.initialKey(key)) return true;
            if (key == 258 && (modifiers & ~1) == 0) {
                if (modal!=null && modal==menuLayer && activeMenu.isSelect()) {
                    menuLayer.close();
                    syncModal();
                }
                moveFocus((modifiers & 1) == 0);
                return true;
            }
            // MyGo scrollkeys.go reserves navigation for a focused editor.
            // Vanilla also defers printable characters to charTyped.
            if (editor) {
                if ((key == 257 || key == 335) && (focused instanceof top.wxwind.minego.widget.TextArea
                        ? modifiers == 2 || modifiers == 8 : modifiers == 0))
                    for (Node n = inputParent(focused); n != null; n = inputParent(n))
                        if (n instanceof top.wxwind.minego.widget.Form form) {
                            form.submit();
                            return true;
                        }
                return false;
            }
            if (focused != null && modifiers == 0 && groupKey(key)) return true;
            if (modifiers == 0 && focused != null && (focused.clickHandler() != null || key == 32 && focused.hasPress())
                    && (key == 257 || key == 335 || key == 32)) {
                // MyGo activateKey: Enter activates immediately, Space waits for release.
                if (key != 32) {
                    focused.clickHandler().run();
                } else if (keyboard == null) {
                    keyboard = focused;
                    keyboard.pressed(true);
                }
                return true;
            }
            boolean inScroller = focused instanceof ScrollView;
            for (Node n = focused == null ? null : inputParent(focused); n != null; n = inputParent(n)) {
                if (n instanceof ScrollView) inScroller = true;
                if (n.keyPressed(key, scan, modifiers)) return true;
            }
            if (!inScroller && Double.isFinite(pointerX)) {
                for (Node n = inputRoot().scrollHit(pointerX, pointerY); n != null; n = inputParent(n))
                    if (n instanceof ScrollView && n.keyPressed(key, scan, modifiers)) return true;
            }
            return false;
        });
    }
    public boolean keyReleased(int key, int scan, int modifiers) {
        Node.KeyEvent input = new Node.KeyEvent(key, scan, modifiers);
        validateInteraction();
        Node held = key == 32 ? keyboard : null;
        runtime.handler(() -> {
            if (focused != null) focused.observe(Node.InputKind.KEY_UP, input, null);
            if (held != null && held == keyboard) {
                keyboard = null;
                if (held != captured) held.pressed(false);
            }
        });
        return event(() -> {
            validateInteraction();
            if (held != null && held == focused && held.clickHandler() != null) held.clickHandler().run();
            for (Node n = focused; n != null; n = inputParent(n))
                if (n.dispatchKey(input, true) || n.keyReleased(key, scan, modifiers)) return true;
            return held != null;
        });
    }
    public boolean charTyped(char c, int modifiers) {
        return event(() -> {
            validateInteraction();
            if (focused != null && !(focused instanceof top.wxwind.minego.widget.TextInput input && input.password()))
                focused.observe(Node.InputKind.TEXT, null, String.valueOf(c));
            return focused != null && focused.charTyped(c, modifiers);
        });
    }
    public void tick() {
        validateInteraction();
        root.tick();
    }
    private void updateHover(double x, double y) {
        pointerX = x;
        pointerY = y;
        runtime.pointer(x, y);
        setHover(inputRoot().hoverHit(x, y));
    }
    // Keep the previous ancestry because the same hovered leaf can move between parents.
    private void setHover(Node next) {
        if (hovered == next) {
            int i = 0;
            Node n = next;
            while (n != null && i < hoverPath.size() && hoverPath.get(i) == n && n.hovered() != n.passesPointer()) {
                n = inputParent(n);
                i++;
            }
            if (n == null && i == hoverPath.size()) return;
        }
        List<Node> old = List.copyOf(hoverPath);
        hoverPath.clear();
        hovered = next;
        for (Node prior : old)
            if (next == null || !next.attachedTo(prior) || !prior.attachedTo(inputRoot()) || prior.passesPointer())
                prior.hovered(false);
        for (Node n = next; n != null && hovered == next; n = inputParent(n)) {
            hoverPath.add(n);
            n.hovered(!n.passesPointer());
        }
    }
    private void focus(Node next) {
        focus(next, true);
    }
    private void focus(Node next, boolean reveal) {
        if (next == focused)
            return;
        if (keyboard != null) {
            Node held = keyboard;
            keyboard = null;
            if (held != captured) held.pressed(false);
        }
        Node prior = focused;
        focused = next;
        // Keep the editing selection while keyboard events are routed to its menu.
        if (prior!=null && prior==editingAnchor && modal==menuLayer && menuLayer!=null) return;
        if (prior != null) prior.focused(false);
        for (Node n = prior; n != null && (next == null || !next.attachedTo(n)); n = n.parent())
            n.dispatchFocusLeave();
        if (next != null && focused == next) {
            next.focused(true);
            if (reveal) runtime.afterLayout(() -> {
                if (focused == next && captured == null) next.scrollIntoView();
            });
        }
    }
    private Node focusableAncestor(Node node) {
        for (Node n = node; n != null; n = inputParent(n))
            if (n.focusable())
                return n;
        return null;
    }
    private void moveFocus(boolean forward) {
        List<Node> values = new ArrayList<>();
        collect(inputRoot(), values);
        if (values.isEmpty()) {
            focus(null);
            return;
        }
        Node group = focused == null ? null : focused.enclosingGroup();
        int i = values.indexOf(group == null ? focused : group.groupEntry());
        focus(values.get(
                i < 0 ? (forward ? 0 : values.size() - 1) : Math.floorMod(i + (forward ? 1 : -1), values.size())));
    }
    private void collect(Node node, List<Node> out) {
        if (!node.interactive())
            return;
        if (node != modal && node.tabStop())
            out.add(node);
        if (node.focusGroup() != null) {
            Node entry = node.groupEntry();
            if (entry != null) out.add(entry);
        } else for (Node child : node.children()) collect(child, out);
    }
    private boolean groupKey(int key) {
        if (key < 262 || key > 269 || key == 266 || key == 267) return false;
        Node group = focused.enclosingGroup();
        if (group == null) return false;
        if (group.rtl() && (key == 262 || key == 263)) key = key == 262 ? 263 : 262;
        if (key <= 263 && group.focusGroup() == Node.Orientation.VERTICAL) return false;
        if ((key == 264 || key == 265) && group.focusGroup() == Node.Orientation.HORIZONTAL) return false;
        List<Node> members = new ArrayList<>();
        groupMembers(group, members);
        int i = members.indexOf(focused);
        if (i < 0) return false;
        int next = switch (key) {
            case 268 -> 0;
            case 269 -> members.size() - 1;
            case 262, 264 -> (i + 1) % members.size();
            default -> Math.floorMod(i - 1, members.size());
        };
        focus(members.get(next));
        return true;
    }
    private void groupMembers(Node group, List<Node> members) {
        for (Node child : group.children()) {
            if (!child.interactive()) continue;
            if (child.focusable()) members.add(child);
            groupMembers(child, members);
        }
    }
    private void updateMatches() {
        if (!runtime.hasMatches()) {
            matches.clear();
            return;
        }
        Map<Object,Match> next = new HashMap<>();
        runtime.forEachMatch(node -> {
            if (!node.attachedTo(root)) return;
            for (Node p = node; p != null; p = p.parent()) if (!p.visible()) return;
            Object key = node.transitionMatch();
            Match old = matches.get(key);
            if (old != null && old.node != node) node.animateFrom(old.rect, old.style);
            next.put(key, new Match(node, node.screenBounds(), node.style()));
        });
        matches = next;
    }

    private void releaseSubtree(Node subtree) {
        tips.removed(subtree, runtime.now());
        drag.removed(subtree);
        if (hovered != null && hovered.attachedTo(subtree)) {
            setHover(null);
        }
        if (captured != null && captured.attachedTo(subtree)) {
            cancelCapture();
        }
        if (focused != null && focused.attachedTo(subtree)) focus(null);
    }
    private void validateInteraction() {
        if (hovered != null && (!hovered.attachedTo(root) || !hovered.interactive())) {
            setHover(null);
        }
        if (captured != null && (!captured.attachedTo(root) || !captured.interactive() || captured.passesPointer())) {
            cancelCapture();
        }
        if (focused != null && (!focused.attachedTo(root) || !focused.focusable() || !focused.interactive()))
            focus(null);
    }
    private boolean event(java.util.function.BooleanSupplier action) {
        final boolean[] result = {false};
        runtime.handler(() -> result[0] = action.getAsBoolean());
        return result[0];
    }
    @Override public void close() {
        top.wxwind.minego.reactive.Scheduler.current().batch(this::disposeTree);
    }
    private void disposeTree() {
        Cleanup cleanup = new Cleanup();
        cleanup.attempt(() -> releaseSubtree(root));
        cleanup.attempt(root::close);
        cleanup.attempt(runtime::close);
        matches.clear();
        hovered = captured = keyboard = focused = null;
        modal = menuLayer = menuAnchor = null;
        activeMenu=null;
        restore.clear();
        cleanup.finish();
    }
}
