package top.wxwind.minego.motion;

import top.wxwind.minego.reactive.Memo;
import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.runtime.Disposable;
import top.wxwind.minego.runtime.Owner;

/** MyGo ui/timeline.go. Every segment samples the same playhead, including during a seek. */
public final class Timeline implements Disposable {
    private final Owner tracks = new Owner(null);
    private final Signal<Long> head = new Signal<>(0L);
    private final AnimationEngine engine = AnimationEngine.current();
    private final FrameLoop loop = engine.onFrame(this::frame);
    private long cursor, duration, time, last = engine.now();
    private boolean paused, reverse, closed, done;

    public Readable<Float> tween(Tween tween) {
        return tween(tween, cursor);
    }
    public Readable<Float> tween(Tween tween, long startNanos) {
        if (closed)
            throw new IllegalStateException("Timeline is closed");
        if (!Float.isFinite(tween.from()) || !Float.isFinite(tween.to()) || tween.durationNanos() < 0)
            throw new IllegalArgumentException("Expected finite values and non-negative duration");
        long start = Math.max(0, startNanos);
        cursor = Math.addExact(start, tween.durationNanos());
        if (cursor > duration) {
            duration = cursor;
            if (!paused && (!reverse && done || engine.preference() != MotionPreference.FULL))
                cue(false);
        }
        return new Memo<>(tracks, () -> {
            long elapsed = head.get() - start;
            if (elapsed < 0)
                return tween.from();
            if (elapsed >= tween.durationNanos())
                return tween.to();
            if (elapsed == 0)
                return tween.from();
            Easing ease = tween.easing() == null ? Easings.EASE_OUT : tween.easing();
            return tween.from() + (tween.to() - tween.from()) * ease.apply((float) elapsed / tween.durationNanos());
        }, null);
    }
    private boolean frame(Frame frame) {
        long delta = Math.max(0, frame.nowNanos() - last);
        last = frame.nowNanos();
        time = reverse ? Math.max(0, time - delta) : time + Math.min(duration - time, delta);
        cue(delta > 0);
        return playing();
    }
    private void cue(boolean advanced) {
        if (closed)
            return;
        boolean reduced = !paused && engine.preference() != MotionPreference.FULL;
        if (reduced)
            time = reverse ? 0 : duration;
        done = reduced || (reverse ? time == 0 : time == duration && (duration > 0 || advanced));
        if (paused || done)
            loop.stop();
        else if (!loop.running()) {
            last = engine.now();
            loop.start();
        }
        head.set(time);
    }
    public void play() {
        if (done && !reverse)
            time = 0;
        paused = reverse = false;
        cue(false);
    }
    public void pause() {
        paused = true;
        loop.stop();
    }
    public void restart() {
        time = 0;
        paused = reverse = false;
        cue(false);
    }
    public void reverse() {
        reverse = true;
        paused = false;
        cue(false);
    }
    public void seekProgress(float value) {
        time = (long) (Math.max(0d, Math.min(1d, value)) * duration);
        paused = true;
        cue(false);
    }
    public long durationNanos() {
        return duration;
    }
    public boolean playing() {
        return loop.running();
    }
    @Override
    public void close() {
        closed = true;
        loop.close();
        tracks.close();
    }
}
