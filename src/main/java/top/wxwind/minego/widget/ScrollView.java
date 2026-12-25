package top.wxwind.minego.widget;

import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Container;
import top.wxwind.minego.node.Flow;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.node.Dirty;
import top.wxwind.minego.style.Align;
import top.wxwind.minego.motion.AnimatedFloat;
import top.wxwind.minego.motion.Animation;
import top.wxwind.minego.reactive.Binding;

public class ScrollView extends Container {
    private static final float LINE = 18;
    private float offset, maxOffset;
    private Rect viewport = Rect.ZERO;
    private boolean scrollbar;
    public enum Snap { NONE, MANDATORY, PROXIMITY, PAGED }
    private Snap snap = Snap.NONE;
    private float[] stops = new float[0];
    public ScrollView scrollSnap(Snap mode) {
        snap = java.util.Objects.requireNonNull(mode);
        relayout();
        return this;
    }
    // Match MyGo snap.go nearestSnap/land for a discrete wheel or key step.
    private float landing(float target, boolean directional) {
        if (snap == Snap.NONE || stops.length == 0 || directional && offset == target) return target;
        float nearest = offset, distance = Float.POSITIVE_INFINITY;
        for (float stop : stops) {
            if (directional && (stop - offset) * Math.signum(target - offset) <= .001f) continue;
            float d = Math.abs(stop - (directional && snap == Snap.PAGED ? offset : target));
            if (d < distance) { distance = d; nearest = stop; }
        }
        return snap == Snap.PROXIMITY && distance > viewport.height() / 3 ? target : nearest;
    }
    private boolean verticalBar = true, keepBar = true;
    private Insets barInsets = Insets.ZERO;
    private float barWidth = 2, barMinimum = 4;
    private int barColor = 0x99757575;
    public ScrollView scrollbars(boolean value) { return scrollbar(value); }
    public ScrollView scrollbarAxes(boolean horizontal, boolean vertical) {
        verticalBar = vertical;
        if (!vertical) thumbHeld = false;
        return this;
    }
    public ScrollView keepScrollbars(boolean keep) { keepBar = keep; return this; }
    public ScrollView scrollbarInsets(Insets value) { barInsets = java.util.Objects.requireNonNull(value); return this; }
    public ScrollView scrollbarStyle(float width, float minimum, int color) {
        if (!(width > 0 && minimum > 0 && Float.isFinite(width + minimum)))
            throw new IllegalArgumentException("Invalid scrollbar dimensions");
        barWidth = width;
        barMinimum = minimum;
        barColor = color;
        return this;
    }
    private boolean followEnd, watching;
    private Float pendingOffset;
    private Animation pendingMotion;
    private AnimatedFloat glide;
    private boolean moving, thumbHeld;
    private float grab;
    public boolean scrolling() { return thumbHeld || moving && glide != null && !glide.settled().peek(); }
    public float target() { return moving && glide != null ? glide.target() : offset; }
    private void stopGlide() {
        if (!moving) return;
        moving = false;
        glide.jump(offset);
    }
    private void animateTo(float goal, Animation animation) {
        if (glide == null) inViewScope(() -> {
            glide = owner().own(new AnimatedFloat(offset, animation));
            new Binding<>(owner(), glide::get, y -> {
                if (moving) applyOffset(Math.clamp(y, 0, maxOffset));
            });
        });
        if (!moving) glide.jump(offset);
        moving = true;
        glide.animate(goal, animation);
        if (glide.settled().peek()) applyOffset(goal);
    }
    private ScrollState state;
    public ScrollView followEnd() {
        followEnd = true;
        scrollTo(Float.MAX_VALUE);
        return this;
    }
    public ScrollView trackScroll(ScrollState value) {
        if (state == value) return this;
        if (value != null) value.bind(this);
        if (state != null) state.unbind(this);
        state = value;
        if (!watching) {
            watching = true;
            watchLayout(() -> { if (state != null) state.publish(this); });
            owner().cleanup(() -> { if (state != null) state.unbind(this); });
        }
        if (value != null) scrollTo(value.savedOffset());
        return this;
    }
    public ScrollView scrollbar(boolean visible) {
        scrollbar = visible;
        if (!visible) thumbHeld = false;
        return this;
    }
    @Override
    protected boolean clipsChildren() {
        return true;
    }
    // Avoid an extra Tab stop when a descendant already handles keyboard navigation.
    @Override
    public boolean focusable() {
        return maxOffset > 0 && interactive() && children().stream().noneMatch(ScrollView::hasTabStop);
    }
    private static boolean hasTabStop(Node n) {
        return n.visible() && n.enabled()
                && n.interactive() && (n.tabStop() || n.children().stream().anyMatch(ScrollView::hasTabStop));
    }
    @Override
    protected boolean acceptsPointer() {
        return maxOffset > 0 || super.acceptsPointer();
    }
    @Override
    protected void paintOverlay(top.wxwind.minego.render.PaintContext c) {
        Rect thumb = scrollbarThumb();
        if (thumb.height() > 0) c.fill(thumb, barColor, barWidth / 2);
    }
    public Rect scrollbarThumb() {
        float track = viewport.height() - barInsets.vertical();
        if (!scrollbar || !verticalBar || maxOffset <= 0 || track < barMinimum
                || !keepBar && !hovered() && !focusWithin() && !thumbHeld) return Rect.ZERO;
        float h = Math.min(track, Math.max(barMinimum, track * viewport.height() / (viewport.height() + maxOffset)));
        return new Rect(viewport.right() - barWidth - barInsets.right(),
                viewport.y() + barInsets.top() + (track - h) * offset / maxOffset, barWidth, h);
    }
    @Override protected boolean overlayHit(double x, double y) {
        if (!scrollbar || !verticalBar) return false;
        Point local = toLayout(x, y);
        return scrollbarThumb().contains(local.x(), local.y());
    }
    @Override public boolean pointerPressed(double x, double y, int button) {
        if (button != 0 || !overlayHit(x, y)) return super.pointerPressed(x, y, button);
        stopGlide();
        grab = toLayout(x, y).y() - scrollbarThumb().y();
        thumbHeld = true;
        takePress();
        pressed(true);
        return true;
    }
    @Override public boolean pointerDragged(double x, double y, int button, double dx, double dy) {
        if (!thumbHeld || button != 0) return super.pointerDragged(x, y, button, dx, dy);
        float travel = viewport.height() - barInsets.vertical() - scrollbarThumb().height();
        if (travel > 0 && scrollbar && verticalBar) {
            float position = toLayout(x, y).y() - viewport.y() - barInsets.top() - grab;
            move(position / travel * maxOffset - offset, false);
        }
        return true;
    }
    @Override public void pressed(boolean value) {
        if (!value && thumbHeld) {
            thumbHeld = false;
            if (snap != Snap.NONE && valid()) move(landing(offset, false) - offset, false);
        }
        super.pressed(value);
    }
    public void reveal(Node child) {
        revealRect(child.bounds());
    }
    // MyGo input.go revealRect: layout is deferred, so pass the actual displacement to ancestors.
    public Rect revealRect(Rect r) {
        return revealRect(r, null);
    }
    public Rect revealRect(Rect r, Align align) {
        float before = offset;
        if (align == Align.CENTER)
            move(r.y() - viewport.y() + (r.height() - viewport.height()) / 2);
        else if (align == Align.END)
            move(r.bottom() - viewport.bottom());
        else if (align == Align.START || r.y() < viewport.y())
            move(r.y() - viewport.y());
        else if (r.bottom() > viewport.bottom())
            move(Math.min(r.bottom() - viewport.bottom(), r.y() - viewport.y()));
        return offset == before ? r : new Rect(r.x(), r.y() - (offset - before), r.width(), r.height());
    }
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        float page = Math.max(viewport.height() - LINE, viewport.height() / 2);
        if (key == 32 && modifiers == 1) return move(-page);
        if (modifiers != 0) return false;
        return switch (key) {
            case 265 -> move(-LINE);
            case 264 -> move(LINE);
            case 266 -> move(-page);
            case 267, 32 -> move(page);
            case 268 -> move(-offset);
            case 269 -> move(maxOffset);
            default -> false;
        };
    }
    public ScrollView() { super(Flow.COLUMN); }
    @Override public boolean acceptsScroll() { return true; }
    public float offset() { return offset; }
    public void scrollTo(float y) {
        scrollTo(y, null);
    }
    public void scrollTo(float y, Animation animation) {
        if (!Float.isFinite(y) || !valid()) return;
        if ((dirty() & Dirty.MEASURE) != 0 || viewport.height() == 0) {
            pendingOffset = y;
            pendingMotion = animation;
            mark(Dirty.LAYOUT);
        } else {
            float goal = landing(Math.clamp(y, 0, maxOffset), false);
            if (animation == null) move(goal - offset, false);
            else animateTo(goal, animation);
        }
    }
    public float maxOffset() { return maxOffset; }
    @Override public boolean scroll(double x, double y, double sx, double sy) {
        return move(-(float)sy * LINE);
    }
    private boolean move(float delta) {
        return move(delta, true);
    }
    private boolean move(float delta, boolean snapStep) {
        stopGlide();
        float next = Math.clamp(offset + delta, 0, maxOffset);
        if (snapStep) next = landing(next, true);
        return applyOffset(next);
    }
    private boolean applyOffset(float next) {
        if (next == offset || !Float.isFinite(next)) return false;
        offset = next;
        mark(Dirty.LAYOUT);
        return true;
    }
    @Override protected void arrangeChildren(Rect value) {
        var items = children().stream().filter(Node::visible).toList();
        Insets padding = style().padding() == null ? Insets.ZERO : style().padding();
        float gap = style().gap() == null ? 0 : style().gap();
        viewport = new Rect(value.x() + padding.left(), value.y() + padding.top(),
                Math.max(0, value.width() - padding.horizontal()),
                Math.max(0, value.height() - padding.vertical()));
        java.util.List<Size> sizes = new java.util.ArrayList<>();
        float contentHeight = 0;
        for (Node child : items) {
            Size size = child.measureOuter(Constraints.loose(viewport.width(), Float.POSITIVE_INFINITY));
            sizes.add(size);
            contentHeight += size.height();
        }
        if (sizes.size() > 1)
            contentHeight += gap * (sizes.size() - 1);
        boolean atEnd = offset >= maxOffset;
        maxOffset = Math.max(0, contentHeight - viewport.height());
        if (snap != Snap.NONE) {
            float[] points = new float[items.size()];
            float cursor = 0;
            int count = 0;
            for (int i = 0; i < items.size(); i++) {
                Align align = items.get(i).snapAlign();
                float h = sizes.get(i).height();
                if (align != null || snap == Snap.PAGED) {
                    float factor = align == Align.END ? 1 : align == Align.CENTER ? .5f : 0;
                    points[count++] = Math.clamp(cursor + (h - viewport.height()) * factor, 0, maxOffset);
                }
                cursor += h + gap;
            }
            stops = java.util.Arrays.copyOf(points, count);
        }
        if (pendingOffset != null) {
            float goal = landing(Math.clamp(pendingOffset, 0, maxOffset), false);
            if (pendingMotion == null) { stopGlide(); offset = goal; }
            else animateTo(goal, pendingMotion);
            pendingOffset = null;
            pendingMotion = null;
        } else if (followEnd && atEnd) offset = maxOffset;
        offset = Math.max(0, Math.min(offset, maxOffset));
        float y = viewport.y() - offset;
        for (int i = 0; i < items.size(); i++) {
            Node child = items.get(i);
            Size size = sizes.get(i);
            float width = style().align() == Align.STRETCH ? viewport.width() : size.width();
            child.arrangeOuter(new Rect(rtl() ? viewport.right() - width : viewport.x(), y, width, size.height()));
            y += size.height() + gap;
        }
    }
}
