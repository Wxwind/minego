package top.wxwind.minego.motion;

import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.runtime.Disposable;

public final class AnimatedFloat implements Readable<Float>, Disposable, AnimationTask {
    private final Signal<Float> shown;
    private final Signal<Boolean> settled = new Signal<>(true);
    private final FloatTrack track;
    private final AnimationEngine engine;
    private final Animation animation;
    private Keyframes.Sequence sequence;
    private boolean jumped;
    public String format(String pattern) { return String.format(java.util.Locale.ROOT,pattern,get()); }
    public void play(java.util.List<Keyframe> frames) { play(frames,Keyframes.Options.ONCE); }
    public void play(java.util.List<Keyframe> frames,Keyframes.Options options) {
        if (closed) return;
        var next=new Keyframes.Sequence(frames,options,engine.now(),shown.peek());
        if (next.instant(engine.preference())) { settle(next.goal); return; }
        jumped=false;
        track.snap(shown.peek());
        sequence=next;
        settled.set(false);
        engine.activate(this);
    }
    private long lastJump;
    private static final long MAX_JUMP_GAP = 100_000_000L;
    private static void check(float v) {
        if (!Float.isFinite(v))
            throw new IllegalArgumentException("Expected a finite animated value");
    }
    private boolean closed;
    public AnimatedFloat(float value, Animation animation) {
        check(value);
        shown = new Signal<>(value);
        track = new FloatTrack(value);
        this.animation = animation;
        engine = AnimationEngine.current();
    }
    public void set(float target) {
        animate(target, animation);
    }
    public void animate(float target, Animation value) {
        if (closed)
            return;
        check(target);
        sequence=null;
        if (engine.preference() == MotionPreference.DISABLED
                || engine.preference() == MotionPreference.REDUCED && !value.nonMotion()) {
            settle(target);
            return;
        }
        long now = engine.now();
        if (jumped && now - lastJump > MAX_JUMP_GAP)
            track.velocity = 0;
        jumped = false;
        track.retarget(target, value, now, false);
        if (track.active)
            engine.activate(this);
        else
            engine.deactivate(this);
        shown.set(track.value);
        settled.set(!track.active);
    }
    public void jump(float value) {
        if (closed)
            return;
        check(value);
        sequence=null;
        long now = engine.now(), elapsed = now - lastJump;
        float velocity = 0;
        if (jumped && elapsed <= MAX_JUMP_GAP)
            velocity = elapsed <= 0 ? track.velocity : (float) ((value - track.value) / (elapsed * 1e-9));
        lastJump = now;
        jumped = true;
        track.snap(value);
        track.velocity = velocity;
        engine.deactivate(this);
        shown.set(value);
        settled.set(true);
    }
    void settle(float value) {
        sequence=null;
        jumped = false;
        track.snap(value);
        engine.deactivate(this);
        shown.set(value);
        settled.set(true);
    }
    public void stop() {
        settle(track.value);
    }
    @Override
    public boolean step(long now, float dt) {
        if (closed)
            return false;
        if (sequence!=null) {
            var current=sequence;
            float value=current.sample(now);
            if (current.done || current.instant(engine.preference())) { settle(current.goal); return false; }
            track.snap(value);
            shown.set(value);
            return true;
        }
        if (engine.preference() == MotionPreference.DISABLED
                || engine.preference() == MotionPreference.REDUCED && !track.goalAnimation().nonMotion()) {
            settle(track.goal());
            return false;
        }
        boolean active = track.step(now, dt);
        shown.set(track.value);
        settled.set(!active);
        return active;
    }
    @Override
    public boolean closed() {
        return closed;
    }
    @Override
    public Float get() {
        return shown.get();
    }
    @Override
    public Float peek() {
        return shown.peek();
    }
    public float target() {
        return sequence==null?track.goal():sequence.goal;
    }
    /** Instantaneous velocity of the current path, including during a delayed handoff. */
    public float velocity() {
        return track.velocity;
    }
    public Readable<Boolean> settled() {
        return settled;
    }
    @Override
    public void close() {
        closed = true;
        track.active = false;
        engine.deactivate(this);
    }
}
