package top.wxwind.minego.widget;

import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Container;
import top.wxwind.minego.node.Flow;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.node.Dirty;
import top.wxwind.minego.style.Align;
import top.wxwind.minego.style.ScrollbarStyle;
import top.wxwind.minego.style.Theme;
import top.wxwind.minego.motion.AnimatedFloat;
import top.wxwind.minego.motion.Animation;
import top.wxwind.minego.reactive.Binding;

public class ScrollView extends Container {
    private final top.wxwind.minego.runtime.UiRuntime runtime=top.wxwind.minego.Ui.current();
    private static final float LINE = 18;
    private float offset, maxOffset, offsetX, maxX;
    private boolean horizontal, vertical=true, horizontalBar=true, draggingX;
    private Float pendingX;
    private Animation pendingXMotion;
    private AnimatedFloat glideX;
    private boolean movingX;
    public ScrollView scrollAxes(boolean x,boolean y) {
        horizontal=x;
        vertical=y;
        relayout();
        return this;
    }
    public float offsetX() { return offsetX; }
    public float maxOffsetX() { return maxX; }
    public float targetX() { return movingX ? glideX.target() : offsetX; }
    public Rect viewport() { return viewport; }
    protected float contentWidth(float available) { return horizontal ? Float.POSITIVE_INFINITY : available; }
    protected void scrolledX() {}
    private void stopX() {
        if (movingX) { movingX=false; glideX.jump(offsetX); }
    }
    private boolean applyX(float x) {
        x=Math.clamp(x,0,maxX);
        if (x==offsetX) return false;
        offsetX=x;
        scrolledX();
        mark(Dirty.LAYOUT);
        return true;
    }
    protected boolean moveX(float dx) {
        stopX();
        pendingX=null;
        return applyX(offsetX+dx);
    }
    public void scrollTo(float x,float y) { scrollTo(x,y,null); }
    public void scrollTo(float x,float y,Animation animation) {
        if (!valid() || !Float.isFinite(x) || !Float.isFinite(y)) return;
        if ((dirty() & Dirty.MEASURE)!=0 || viewport.width()==0) {
            pendingX=x;
            pendingXMotion=animation;
            mark(Dirty.LAYOUT);
        } else startX(x,animation);
        scrollTo(y,animation);
        if (tracked!=null) tracked.request(x,y,animation);
    }
    private void startX(float x,Animation motion) {
        float goal=Math.clamp(x,0,maxX);
        if (motion==null) { stopX(); applyX(goal); return; }
        if (glideX==null) inViewScope(() -> {
            glideX=owner().own(new AnimatedFloat(offsetX,motion));
            new Binding<>(owner(),glideX::get,n -> { if (movingX) applyX(n); });
        });
        if (!movingX) glideX.jump(offsetX);
        movingX=true;
        glideX.animate(goal,motion);
        if (glideX.settled().peek()) applyX(goal);
    }
    private Rect viewport = Rect.ZERO;
    private boolean scrollbar;
    public enum Snap { NONE, MANDATORY, PROXIMITY, PAGED }
    private Snap snap = Snap.NONE;
    private float[] stops = new float[0];
    public boolean snapsChildren() { return snap!=Snap.NONE; }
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
    private ScrollbarStyle barStyle = ScrollbarStyle.defaults();
    private Theme resolvedTheme;
    private ScrollbarStyle resolvedBar;
    public ScrollView scrollbarStyle(ScrollbarStyle style) {
        barStyle = java.util.Objects.requireNonNull(style);
        resolvedTheme = null;
        repaint();
        return this;
    }
    private ScrollbarStyle bar() {
        Theme current = theme();
        if (resolvedTheme != current) {
            resolvedTheme = current;
            resolvedBar = barStyle.resolve(current);
        }
        return resolvedBar;
    }
    public ScrollView scrollbars(boolean value) { return scrollbar(value); }
    public ScrollView scrollbarAxes(boolean horizontal, boolean vertical) {
        horizontalBar=horizontal;
        verticalBar=vertical;
        if (draggingX ? !horizontal : !vertical) thumbHeld=false;
        repaint();
        return this;
    }
    public ScrollView keepScrollbars(boolean keep) { keepBar = keep; return this; }
    public ScrollView scrollbarInsets(Insets value) { barInsets = java.util.Objects.requireNonNull(value); return this; }
    public ScrollView scrollbarStyle(float width, float minimum, int color) {
        if (!(width > 0 && minimum > 0 && Float.isFinite(width + minimum)))
            throw new IllegalArgumentException("Invalid scrollbar dimensions");
        return scrollbarStyle(ScrollbarStyle.defaults().trackWidth(width).thumbWidth(width)
                .flush(true).minLength(minimum).thumb(color));
    }
    private boolean followEnd,holdPlace;
    private Animation followMotion;
    public void holdPlace() { holdPlace=true; relayout(); }
    public ScrollView followAnimation(Animation motion) { followMotion=motion; return this; }
    private Float pendingOffset;
    private Animation pendingMotion;
    private AnimatedFloat glide;
    private boolean moving, thumbHeld;
    private float grab;
    public boolean scrolling() { return thumbHeld || movingX && !glideX.settled().peek() || moving && glide != null && !glide.settled().peek(); }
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
    protected boolean followingEnd() { return followEnd && offset>=maxOffset; }
    public ScrollView followEnd() {
        followEnd = true;
        scrollTo(Float.MAX_VALUE);
        return this;
    }
    @Override public ScrollView trackScroll(ScrollState value) {
        super.trackScroll(value);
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
        return (maxX > 0 || maxOffset > 0) && interactive() && children().stream().noneMatch(ScrollView::hasTabStop);
    }
    private static boolean hasTabStop(Node n) {
        return n.visible() && n.enabled()
                && n.interactive() && (n.tabStop() || n.children().stream().anyMatch(ScrollView::hasTabStop));
    }
    @Override
    protected boolean acceptsPointer() {
        return (maxX > 0 || maxOffset > 0) || super.acceptsPointer();
    }
    @Override
    protected void paintOverlay(top.wxwind.minego.render.PaintContext c) {
        paintBar(c,false);
        paintBar(c,true);
    }
    private void paintBar(top.wxwind.minego.render.PaintContext c,boolean x) {
        Rect track=x ? horizontalTrack() : scrollbarTrack();
        if (track.height() <= 0) return;
        ScrollbarStyle style = bar();
        if (style.track() != null) c.fill(track, style.track(), 0);
        Point point = localPointer();
        int color = thumbHeld && draggingX==x ? style.active() : hovered() && track.contains(point.x(), point.y())
                ? style.hover() : style.thumb();
        c.fill(x ? horizontalThumb() : scrollbarThumb(), color, style.radius());
    }
    public Rect horizontalTrack() {
        float w=viewport.width()-barInsets.horizontal()-(verticalBar && maxOffset>0 ? bar().trackWidth() : 0);
        if (!scrollbar || !horizontalBar || maxX<=0 || w<=0
                || !keepBar && !hovered() && !focusWithin() && !thumbHeld) return Rect.ZERO;
        float h=Math.min(bar().trackWidth(),Math.max(0,viewport.height()-barInsets.vertical()));
        return new Rect(viewport.x()+barInsets.left(),viewport.bottom()-h-barInsets.bottom(),w,h);
    }
    public Rect horizontalThumb() {
        Rect r=horizontalTrack();
        if (r.width()<=0) return Rect.ZERO;
        float inner=Math.max(0,r.width()-2*inset());
        float len=inner*viewport.width()/(viewport.width()+maxX);
        if (bar().maxLengthRatio()>0) len=Math.min(len,inner*bar().maxLengthRatio());
        len=Math.min(inner,Math.max(bar().minLength(),len));
        float h=Math.min(r.height(),bar().thumbWidth());
        return new Rect(r.x()+inset()+(inner-len)*(rtl()?maxX-offsetX:offsetX)/maxX,r.y()+(r.height()-h)/2,len,h);
    }
    public Rect scrollbarTrack() {
        float height = viewport.height() - barInsets.vertical();
        if (!scrollbar || !verticalBar || maxOffset <= 0 || height <= 0
                || !keepBar && !hovered() && !focusWithin() && !thumbHeld) return Rect.ZERO;
        float width = Math.min(bar().trackWidth(), Math.max(0, viewport.width() - barInsets.horizontal()));
        return new Rect(viewport.right() - width - barInsets.right(), viewport.y() + barInsets.top(), width, height);
    }
    private float inset() { return bar().flush() ? 0 : 2; }
    public Rect scrollbarThumb() {
        Rect track = scrollbarTrack();
        if (track.height() <= 0) return Rect.ZERO;
        ScrollbarStyle style = bar();
        float inner = Math.max(0, track.height() - 2 * inset());
        float length = inner * viewport.height() / (viewport.height() + maxOffset);
        if (style.maxLengthRatio() > 0) length = Math.min(length, inner * style.maxLengthRatio());
        length = Math.min(inner, Math.max(style.minLength(), length));
        float width = Math.min(track.width(), style.thumbWidth());
        return new Rect(track.x() + (track.width() - width) / 2,
                track.y() + inset() + (inner - length) * offset / maxOffset, width, length);
    }
    @Override protected boolean overlayHit(double x, double y) {
        if (!scrollbar) return false;
        Point local = toLayout(x, y);
        return scrollbarTrack().contains(local.x(), local.y()) || horizontalTrack().contains(local.x(),local.y());
    }
    @Override public boolean pointerPressed(double x, double y, int button) {
        if (button != 0 || !overlayHit(x, y)) return super.pointerPressed(x, y, button);
        stopGlide();
        stopX();
        Point point=toLayout(x,y);
        draggingX=horizontalTrack().contains(point.x(),point.y());
        if (draggingX) {
            Rect thumb=horizontalThumb();
            grab=point.x()-thumb.x();
            takePress();
            if (grab<0 || grab>thumb.width()) moveX((grab<0 != rtl() ? -1 : 1)*viewport.width());
            else { thumbHeld=true; pressed(true); }
            return true;
        }
        Rect thumb = scrollbarThumb();
        grab = toLayout(x, y).y() - thumb.y();
        if (grab < 0 || grab > thumb.height()) {
            move(grab < 0 ? -viewport.height() : viewport.height(), false);
            takePress();
            return true;
        }
        thumbHeld = true;
        takePress();
        pressed(true);
        return true;
    }
    @Override public boolean pointerDragged(double x, double y, int button, double dx, double dy) {
        if (!thumbHeld || button != 0) return super.pointerDragged(x, y, button, dx, dy);
        if (draggingX) {
            float track=horizontalTrack().width()-2*inset()-horizontalThumb().width();
            float pos=toLayout(x,y).x()-horizontalTrack().x()-inset()-grab;
            if (track>0) moveX((rtl()?1-pos/track:pos/track)*maxX-offsetX);
            return true;
        }
        float travel = viewport.height() - barInsets.vertical() - 2 * inset() - scrollbarThumb().height();
        if (travel > 0 && scrollbar && verticalBar) {
            float position = toLayout(x, y).y() - viewport.y() - barInsets.top() - inset() - grab;
            move(position / travel * maxOffset - offset, false);
        }
        return true;
    }
    @Override public void pressed(boolean value) {
        if (!value && thumbHeld) {
            thumbHeld = false;
            if (!draggingX && snap != Snap.NONE && valid()) move(landing(offset, false) - offset, false);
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
        return revealRect(r,align,null);
    }
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        float page = Math.max(viewport.height() - LINE, viewport.height() / 2);
        if (key == 32 && modifiers == 1) return move(-page);
        if (modifiers != 0) return false;
        return switch (key) {
            case 262 -> moveX(rtl()?-LINE:LINE);
            case 263 -> moveX(rtl()?LINE:-LINE);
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
        if (tracked!=null) tracked.request(pendingX==null?targetX():pendingX,y,animation);
        mark(Dirty.LAYOUT);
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
    @Override public boolean inTransit() {
        return pendingX!=null || pendingOffset!=null || movingX && !glideX.settled().peek()
                || moving && !glide.settled().peek();
    }
    public float maxOffset() { return maxOffset; }
    @Override public boolean scroll(double x, double y, double sx, double sy) {
        if (sx==0 && maxX>0 && (maxOffset==0 || (runtime.modifiers()&1)!=0)) {
            sx=-sy; sy=0;
        }
        boolean moved=sx!=0 && moveX((float)sx*LINE*(rtl()?-1:1));
        return sy!=0 && move(-(float)sy*LINE) || moved;
    }
    private boolean move(float delta) {
        return move(delta, true);
    }
    protected boolean move(float delta, boolean snapStep) {
        pendingOffset=null;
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
        float contentHeight = 0, widest=0;
        for (Node child : items) {
            Size size = child.measureOuter(Constraints.loose(contentWidth(viewport.width()), vertical ? Float.POSITIVE_INFINITY : viewport.height()));
            sizes.add(size);
            widest=Math.max(widest,size.width());
            contentHeight += size.height();
        }
        if (sizes.size() > 1)
            contentHeight += gap * (sizes.size() - 1);
        boolean atEnd = offset >= maxOffset || moving && glide.target()>=maxOffset;
        float previousMax=maxOffset;
        maxOffset = vertical ? Math.max(0, contentHeight - viewport.height()) : 0;
        maxX=Math.max(0,widest-viewport.width());
        if (pendingX!=null) {
            startX(pendingX,pendingXMotion);
            pendingX=null;
            pendingXMotion=null;
        }
        if (offsetX>maxX) applyX(maxX);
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
        } else if (followEnd && atEnd && previousMax!=maxOffset && !holdPlace) {
            if (followMotion==null) offset=maxOffset;
            else animateTo(maxOffset,followMotion);
        }
        holdPlace=false;
        offset = Math.max(0, Math.min(offset, maxOffset));
        float y = viewport.y() - offset;
        for (int i = 0; i < items.size(); i++) {
            Node child = items.get(i);
            Size size = sizes.get(i);
            float width = style().align() == Align.STRETCH ? Math.max(viewport.width(),size.width()) : size.width();
            child.arrangeOuter(new Rect(rtl() ? viewport.right() - width + offsetX : viewport.x()-offsetX, y, width, size.height()));
            y += size.height() + gap;
        }
    }
}
