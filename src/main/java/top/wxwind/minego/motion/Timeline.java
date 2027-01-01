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
    private boolean paused, reverse, closed, done, nonMotion;
    public Timeline nonMotion(boolean value) { nonMotion=value; cue(false); return this; }
    private boolean reducedMotion() {
        return engine.preference()==MotionPreference.DISABLED ||
                !nonMotion && engine.preference()==MotionPreference.REDUCED;
    }

    private final Signal<Boolean> resting=new Signal<>(false);
    private final java.util.Map<String,Long> labels=new java.util.HashMap<>();
    private long previousStart,delay,repeatDelay;
    private int repeat;
    private boolean alternate;
    @FunctionalInterface public interface Placement { long resolve(Timeline timeline); }
    public static Placement atTime(long nanos) { return t -> nanos; }
    public static Placement afterPrevious(long offset) { return t -> Math.addExact(t.cursor,offset); }
    public static Placement withPrevious(long offset) { return t -> Math.addExact(t.previousStart,offset); }
    public static Placement atLabel(String name,long offset) {
        return t -> {
            Long at=t.labels.get(name);
            if (at==null) throw new IllegalArgumentException("Unknown timeline label "+name);
            return Math.addExact(at,offset);
        };
    }
    public Timeline label(String name) { return label(name,afterPrevious(0)); }
    public Timeline label(String name,Placement at) { labels.put(name,Math.max(0,at.resolve(this))); return this; }
    public Readable<Float> tween(Tween tween,Placement at) { return tween(tween,at.resolve(this)); }
    public Timeline playback(long delayNanos,int repeats,boolean alternate,long repeatDelayNanos) {
        if (repeats < -1 || delayNanos<0 || repeatDelayNanos<0) throw new IllegalArgumentException("Invalid playback");
        delay=delayNanos; repeat=repeats; this.alternate=alternate; repeatDelay=repeatDelayNanos;
        cue(false);
        return this;
    }
    public long duration() { return duration; }
    public long time() { return head.get(); }
    public boolean settled() { return resting.get(); }
    public float progress() { return duration>0 ? (float)time()/duration : settled() && !reverse ? 1 : 0; }
    public void seek(long nanos) {
        time=Math.addExact(delay,Math.max(0,nanos));
        paused=true;
        cue(false);
    }
    public Readable<Float> tween(Tween tween) {
        return tween(tween, cursor);
    }
    public Readable<Float> tween(Tween tween, long startNanos) {
        if (closed)
            throw new IllegalStateException("Timeline is closed");
        if (!Float.isFinite(tween.from()) || !Float.isFinite(tween.to()) || tween.durationNanos() < 0)
            throw new IllegalArgumentException("Expected finite values and non-negative duration");
        long start = Math.max(0, startNanos);
        previousStart=start;
        cursor = Math.addExact(start, tween.durationNanos());
        if (cursor > duration) {
            duration = cursor;
            if (!paused && (!reverse && done || reducedMotion()))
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
        time = reverse ? Math.max(0, time - delta) : time + Math.min(Long.MAX_VALUE - time, delta);
        cue(delta > 0);
        return playing();
    }
    private void cue(boolean advanced) {
        if (closed)
            return;
        boolean reduced = !paused && reducedMotion();
        long stride=Math.addExact(duration,repeatDelay);
        long end=repeat<0 ? Long.MAX_VALUE : Math.addExact(Math.addExact(delay,duration),Math.multiplyExact(stride,repeat));
        boolean played=time>delay || advanced && time>=delay;
        if (reduced) time=reverse?0:end;
        time=Math.min(time,end);
        long raw=Math.max(0,time-delay);
        done=reduced || (reverse ? time<=delay : duration==0 ? played : time>=end);
        long cycle=stride==0?0:raw/stride;
        if (repeat>=0) cycle=Math.min(repeat,cycle);
        long local=Math.min(duration,raw-cycle*stride);
        if (alternate && (cycle&1)!=0) local=duration-local;
        if (reduced) local=reverse || alternate && repeat>=0 && repeat%2==1 ? 0 : duration;
        resting.set(done);
        if (paused || done)
            loop.stop();
        else if (!loop.running()) {
            last = engine.now();
            loop.start();
        }
        head.set(local);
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
        seek((long) (Math.max(0d, Math.min(1d, value)) * duration));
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
