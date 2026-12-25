package top.wxwind.minego.testing;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.UiView;
import top.wxwind.minego.layout.Rect;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.widget.Text;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Window-free UI driver modelled after MyGo's Tester. It mounts the same retained
 * tree used in game, runs deterministic frames, and sends input through UiView.
 */
public final class UiTester implements AutoCloseable {
    public static final long FRAME_NANOS = 16_000_000L;
    private final UiView view;
    private long nowNanos = 1_000_000_000_000_000L;

    public UiTester(Runnable content, int width, int height) {
        view = UiView.manual(content, nowNanos);
        view.resize(width, height);
        frame();
    }

    public UiView view() {
        return view;
    }
    public long nowNanos() {
        return nowNanos;
    }
    public boolean animating() {
        return view.animating();
    }
    public void frame() {
        advance(Duration.ofNanos(FRAME_NANOS));
    }
    public void advance(Duration duration) {
        long remaining = Math.max(0, duration.toNanos());
        while (remaining > 0) {
            long step = Math.min(FRAME_NANOS, remaining);
            nowNanos += step;
            view.advanceHeadless(step);
            remaining -= step;
        }
        if (duration.isZero())
            view.headlessFrame();
    }
    public void settle() {
        view.headlessFrame();
        for (int i = 0; i < 600 && animating(); i++) frame();
        if (animating())
            throw new IllegalStateException("UI did not settle after 600 frames");
    }
    public void resize(int width, int height) {
        view.resize(width, height);
        frame();
    }

    public List<String> texts() {
        List<String> result = new ArrayList<>();
        walk(view.root(), node -> {
            if (node instanceof Text text)
                result.add(text.value().getString());
            Component label = node.semantics().label();
            if (!(node instanceof Text) && label != null && !label.getString().isEmpty())
                result.add(label.getString());
        });
        return List.copyOf(result);
    }
    public boolean hasText(String text) {
        return texts().stream().anyMatch(value -> value.contains(text));
    }
    public boolean hasExactText(String text) {
        return texts().contains(text);
    }
    public Optional<Rect> find(String name) {
        return findAll(name).stream().findFirst().map(Node::screenBounds);
    }
    public Optional<Node> findKey(Object key) {
        java.util.Objects.requireNonNull(key);
        List<Node> matches = new ArrayList<>();
        walk(view.root(), node -> { if (key.equals(node.key())) matches.add(node); });
        return matches.stream().findFirst();
    }

    public void click(String name) {
        List<Node> matches = findAll(name);
        if (matches.isEmpty())
            throw new IllegalArgumentException("No visible UI element named: " + name);
        boolean disabled = false;
        for (Node target : matches) {
            Rect box = target.screenBounds();
            double x = box.x() + box.width() / 2, y = box.y() + box.height() / 2;
            if (box.width() <= 0 || box.height() <= 0 || !view.root().bounds().contains(x, y))
                continue;
            Node hit = view.root().hit(x, y);
            if (!target.interactive()) {
                if (hit == null && target.withinClip(x, y))
                    disabled = true;
                continue;
            }
            if (hit == null || hit != target.pointerTarget())
                continue;
            view.mouseClicked(x, y, 0);
            view.mouseReleased(x, y, 0);
            frame();
            return;
        }
        if (disabled) {
            frame();
            return;
        }
        throw new IllegalStateException("UI element is outside the window, clipped or covered: " + name);
    }
    public void clickAt(float x, float y) {
        view.mouseClicked(x, y, 0);
        view.mouseReleased(x, y, 0);
        frame();
    }
    public void moveTo(float x, float y) {
        view.mouseMoved(x, y);
        frame();
    }
    private Rect namedBox(String name) {
        return find(name).orElseThrow(() -> new IllegalArgumentException("Missing element " + name));
    }
    public void hover(String name) {
        Rect r = namedBox(name);
        moveTo(r.x() + r.width() / 2, r.y() + r.height() / 2);
    }
    public void focus(String name) {
        for (Node node : findAll(name)) {
            for (Node n = node; n != null; n = n.parent()) {
                if (n.focusable() && n.interactive()) {
                    n.focus();
                    frame();
                    return;
                }
            }
        }
        throw new IllegalArgumentException("No focusable element " + name);
    }
    public boolean focused(String name) {
        return findAll(name).stream().anyMatch(n -> n.focused()
                || n.pointerTarget() != null && n.pointerTarget().focused());
    }
    public boolean checked(String name) {
        return findAll(name).stream().anyMatch(n -> n.semantics().selected());
    }
    public void pressButton(float x, float y, int button) {
        view.mouseClicked(x, y, button);
        frame();
    }
    public void holdModifiers(int modifiers) {
        view.modifiers(modifiers);
        frame();
    }
    public void releaseButton(float x, float y, int button) {
        view.mouseReleased(x, y, button);
        frame();
    }
    public void drag(float x, float y, float toX, float toY) {
        view.mouseMoved(x, y);
        view.mouseClicked(x, y, 0);
        view.mouseDragged(toX, toY, 0, toX - x, toY - y);
        view.mouseReleased(toX, toY, 0);
        frame();
    }
    public void rightClick(String name) {
        Rect r = namedBox(name);
        rightClickAt(r.x() + r.width() / 2, r.y() + r.height() / 2);
    }
    public void rightClickAt(float x, float y) {
        view.mouseClicked(x, y, 1);
        view.mouseReleased(x, y, 1);
        frame();
    }
    public void scroll(float x, float y, float dx, float dy) {
        view.mouseScrolled(x, y, dx, dy);
        frame();
    }
    public void key(int key, int scan, int modifiers) {
        view.keyPressed(key, scan, modifiers);
        view.keyReleased(key, scan, modifiers);
        frame();
    }
    public void type(String value) {
        value.chars().forEach(code -> view.charTyped((char) code, 0));
        frame();
    }

    private List<Node> findAll(String name) {
        List<Node> matches = new ArrayList<>();
        walk(view.root(), node -> {
            String label = node.semantics().label() == null ? "" : node.semantics().label().getString();
            String text = node instanceof Text value ? value.value().getString() : "";
            if (name.equals(label) || name.equals(text))
                matches.add(node);
        });
        return matches;
    }
    private static void walk(Node node, java.util.function.Consumer<Node> visitor) {
        if (!node.visible() || node.disposed())
            return;
        visitor.accept(node);
        for (Node child : node.children()) walk(child, visitor);
    }
    @Override
    public void close() {
        view.close();
    }
}
