package top.wxwind.minego.motion;

import top.wxwind.minego.runtime.Disposable;
import top.wxwind.minego.style.Length;
import top.wxwind.minego.style.Style;
import top.wxwind.minego.style.Transform;

import java.util.function.Consumer;

/** Retained target-to-presentation tracks for a single element. */
public final class StyleAnimator implements AnimationTask, Disposable {
    private final Consumer<Style> present;
    private final AnimationEngine engine;
    private Style target = Style.EMPTY;
    private boolean initialized, closed;
    private ColorTrack background, border, text;
    private FloatTrack borderWidth, radius, opacity, x, y, sx, sy, rotate, width, height, layoutX, layoutY, layoutW,
            layoutH;
    public StyleAnimator(Consumer<Style> present) {
        this.present = present;
        engine = AnimationEngine.current();
    }
    public void retarget(Style next) {
        if (!initialized) {
            initialized = true;
            target = next;
            Style start = next.enter() == null ? next : next.merge(next.enter());
            reset(start);
            present.accept(start);
            if (next.enter() != null)
                retarget(next);
            return;
        }
        target = next;
        Transition tr = next.transition();
        MotionPreference preference = engine.preference();
        if (tr == null || preference == MotionPreference.DISABLED) {
            reset(next);
            engine.deactivate(this);
            present.accept(next);
            return;
        }
        long now = engine.now();
        Animation a = tr.animation();
        if (tr.includes(Transition.COLORS)) {
            background.retarget(color(next.background()), a, now);
            border.retarget(color(next.borderColor()), a, now);
            text.retarget(color(next.textColor()), a, now);
        } else
            snapColors(next);
        if (tr.includes(Transition.BORDER))
            borderWidth.retarget(number(next.borderWidth()), a, now);
        else
            borderWidth.snap(number(next.borderWidth()));
        if (preference == MotionPreference.FULL && tr.includes(Transition.RADIUS))
            radius.retarget(number(next.radius()), a, now);
        else
            radius.snap(number(next.radius()));
        if (tr.includes(Transition.OPACITY))
            opacity.retarget(next.opacity() == null ? 1 : next.opacity(), a, now);
        else
            opacity.snap(next.opacity() == null ? 1 : next.opacity());
        Transform t = transform(next);
        if (preference == MotionPreference.FULL && tr.includes(Transition.POSE)) {
            x.retarget(t.x(), a, now);
            y.retarget(t.y(), a, now);
            sx.retarget(t.scaleX(), a, now);
            sy.retarget(t.scaleY(), a, now);
            rotate.retarget(t.rotate(), a, now);
        } else
            snapTransform(t);
        if (preference == MotionPreference.FULL && tr.includes(Transition.SIZE)) {
            retargetLength(width, next.width(), a, now);
            retargetLength(height, next.height(), a, now);
        } else
            snapLengths(next);
        present.accept(active() ? current() : next);
        if (active())
            engine.activate(this);
        else
            engine.deactivate(this);
    }
    private void reset(Style s) {
        background = new ColorTrack(color(s.background()));
        border = new ColorTrack(color(s.borderColor()));
        text = new ColorTrack(color(s.textColor()));
        borderWidth = new FloatTrack(number(s.borderWidth()));
        radius = new FloatTrack(number(s.radius()));
        opacity = new FloatTrack(s.opacity() == null ? 1 : s.opacity());
        Transform t = transform(s);
        x = new FloatTrack(t.x());
        y = new FloatTrack(t.y());
        sx = new FloatTrack(t.scaleX());
        sy = new FloatTrack(t.scaleY());
        rotate = new FloatTrack(t.rotate());
        width = new FloatTrack(px(s.width()));
        height = new FloatTrack(px(s.height()));
        layoutX = new FloatTrack(0);
        layoutY = new FloatTrack(0);
        layoutW = new FloatTrack(1);
        layoutH = new FloatTrack(1);
    }
    @Override
    public boolean step(long now, float dt) {
        if (closed || !initialized)
            return false;
        if (engine.preference() == MotionPreference.DISABLED) {
            reset(target);
            present.accept(target);
            return false;
        }
        if (engine.preference() == MotionPreference.REDUCED) {
            snapTransform(transform(target));
            snapLengths(target);
            layoutX.snap(0);
            layoutY.snap(0);
            layoutW.snap(1);
            layoutH.snap(1);
            radius.snap(number(target.radius()));
            present.accept(current());
        }
        boolean wasActive = active();
        background.step(now, dt);
        border.step(now, dt);
        text.step(now, dt);
        for (FloatTrack t : new FloatTrack[] {borderWidth, radius, opacity, x, y, sx, sy, rotate, width, height,
                     layoutX, layoutY, layoutW, layoutH})
            t.step(now, dt);
        if (wasActive)
            present.accept(current());
        return active();
    }
    private Style current() {
        Transform base = transform(target);
        Transform pose = new Transform(x.value + layoutX.value, y.value + layoutY.value, sx.value * layoutW.value,
                sy.value * layoutH.value, rotate.value, base.originX(), base.originY());
        return target.presentation(background.value(), border.value(),
                target.textColor() == null ? null : Integer.valueOf(text.value()), borderWidth.value, radius.value,
                opacity.value, pose, length(target.width(), width.value), length(target.height(), height.value));
    }
    private static int color(Integer c) {
        return c == null ? 0 : c;
    }
    private static float number(Float f) {
        return f == null ? 0 : f;
    }
    private static Transform transform(Style s) {
        return s.transform() == null ? Transform.IDENTITY : s.transform();
    }
    private static float px(Length l) {
        return l != null && l.unit() == Length.Unit.PX ? l.value() : Float.NaN;
    }
    private static Length length(Length base, float value) {
        return base != null && base.unit() == Length.Unit.PX && !Float.isNaN(value) ? Length.px(value) : base;
    }
    private void snapColors(Style s) {
        background.snap(color(s.background()));
        border.snap(color(s.borderColor()));
        text.snap(color(s.textColor()));
    }
    private void snapTransform(Transform t) {
        x.snap(t.x());
        y.snap(t.y());
        sx.snap(t.scaleX());
        sy.snap(t.scaleY());
        rotate.snap(t.rotate());
    }
    private void retargetLength(FloatTrack t, Length l, Animation a, long now) {
        float v = px(l);
        if (!Float.isNaN(v) && !Float.isNaN(t.value))
            t.retarget(v, a, now);
        else
            t.snap(v);
    }
    private void snapLengths(Style s) {
        width.snap(px(s.width()));
        height.snap(px(s.height()));
    }
    private void start(FloatTrack track, float from, float to) {
        track.snap(from);
        track.retarget(to, target.transition().animation(), engine.now());
    }
    public void moveFrom(float dx, float dy) {
        Transition tr = target.transition();
        if (engine.preference() != MotionPreference.FULL || tr == null || !tr.includes(Transition.POSITION))
            return;
        start(layoutX, layoutX.value + dx, 0);
        start(layoutY, layoutY.value + dy, 0);
        publish();
    }
    public void match(top.wxwind.minego.layout.Rect old,
                      top.wxwind.minego.layout.Rect dest, Style previous) {
        Transition tr = target.transition();
        if (tr == null || engine.preference() == MotionPreference.DISABLED)
            return;
        if (engine.preference() == MotionPreference.FULL) {
            Transform origin = transform(target);
            float scaleX = Math.abs(origin.scaleX()), scaleY = Math.abs(origin.scaleY());
            if (tr.includes(Transition.POSITION)) {
                start(layoutX, old.x() - dest.x() - origin.x() + (old.width() - dest.width()) * origin.originX(),
                        0);
                start(layoutY, old.y() - dest.y() - origin.y() + (old.height() - dest.height()) * origin.originY(),
                        0);
            }
            if (tr.includes(Transition.SIZE) && dest.width() > 0 && dest.height() > 0) {
                if (scaleX > 0) start(layoutW, old.width() / (dest.width() * scaleX), 1);
                if (scaleY > 0) start(layoutH, old.height() / (dest.height() * scaleY), 1);
            }
            if (tr.includes(Transition.RADIUS))
                start(radius, number(previous.radius()), number(target.radius()));
        }
        if (tr.includes(Transition.COLORS)) {
            snapColors(previous);
            long now = engine.now();
            background.retarget(color(target.background()), tr.animation(), now);
            border.retarget(color(target.borderColor()), tr.animation(), now);
            text.retarget(color(target.textColor()), tr.animation(), now);
        }
        if (tr.includes(Transition.BORDER)) start(borderWidth, number(previous.borderWidth()), number(target.borderWidth()));
        if (tr.includes(Transition.OPACITY))
            start(opacity, previous.opacity() == null ? 1 : previous.opacity(),
                    target.opacity() == null ? 1 : target.opacity());
        publish();
    }
    private void publish() {
        present.accept(current());
        if (active())
            engine.activate(this);
        else
            engine.deactivate(this);
    }
    public boolean active() {
        return background != null
                && (background.a.active || background.r.active || background.g.active || background.b.active
                        || border.a.active || border.r.active || border.g.active || border.b.active || text.a.active
                        || text.r.active || text.g.active || text.b.active || borderWidth.active || radius.active
                        || opacity.active || x.active || y.active || sx.active || sy.active || rotate.active
                        || width.active || height.active || layoutX.active || layoutY.active || layoutW.active
                        || layoutH.active);
    }
    @Override
    public boolean closed() {
        return closed;
    }
    @Override
    public void close() {
        closed = true;
        engine.deactivate(this);
    }
}
