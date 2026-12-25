package top.wxwind.minego.motion;

import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.runtime.Disposable;

import java.util.Comparator;
import java.util.List;

public final class Keyframes implements Readable<Float>, AnimationTask, Disposable {
    private final List<Keyframe> frames;
    private final Signal<Float> value;
    private final boolean repeat, alternate;
    private final AnimationEngine engine;
    private long start = -1;
    private boolean closed;
    public Keyframes(List<Keyframe> frames, boolean repeat, boolean alternate) {
        if (frames.isEmpty())
            throw new IllegalArgumentException("frames");
        this.frames = frames.stream().sorted(Comparator.comparingLong(Keyframe::atNanos)).toList();
        this.repeat = repeat;
        this.alternate = alternate;
        value = new Signal<>(this.frames.getFirst().value());
        engine = AnimationEngine.current();
        engine.activate(this);
    }
    @Override
    public boolean step(long now, float dt) {
        if (closed)
            return false;
        if (engine.preference() != MotionPreference.FULL) {
            value.set(frames.getLast().value());
            return false;
        }
        if (start < 0)
            start = now;
        long duration = frames.getLast().atNanos(), elapsed = now - start;
        if (duration <= 0) {
            value.set(frames.getLast().value());
            return false;
        }
        long cycle = elapsed / duration;
        if (!repeat && cycle > 0) {
            value.set(frames.getLast().value());
            return false;
        }
        long local = elapsed % duration;
        if (alternate && (cycle & 1) == 1)
            local = duration - local;
        Keyframe a = frames.getFirst(), b = frames.getLast();
        for (int i = 1; i < frames.size(); i++)
            if (local <= frames.get(i).atNanos()) {
                a = frames.get(i - 1);
                b = frames.get(i);
                break;
            }
        float p = b.atNanos() == a.atNanos() ? 1 : (float) (local - a.atNanos()) / (b.atNanos() - a.atNanos());
        value.set(a.value() + (b.value() - a.value()) * b.easing().apply(p));
        return true;
    }
    @Override
    public Float get() {
        return value.get();
    }
    @Override
    public Float peek() {
        return value.peek();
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
