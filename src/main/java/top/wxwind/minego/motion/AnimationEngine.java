package top.wxwind.minego.motion;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;

/** View-bound in normal use; thread local only supplies construction-time Current semantics. */
public final class AnimationEngine {
    private static final ThreadLocal<AnimationEngine> CURRENT = ThreadLocal.withInitial(AnimationEngine::new);
    private final Set<AnimationTask> active = new LinkedHashSet<>();
    private long previous = System.nanoTime(), manualNow = -1;
    private MotionPreference preference = MotionPreference.FULL;
    public static AnimationEngine current() {
        return CURRENT.get();
    }
    void activate(AnimationTask value) {
        if (!value.closed())
            active.add(value);
    }
    void deactivate(AnimationTask value) {
        active.remove(value);
    }
    public static void with(AnimationEngine engine, Runnable action) {
        AnimationEngine previous = CURRENT.get();
        CURRENT.set(engine);
        try {
            action.run();
        } finally {
            CURRENT.set(previous);
        }
    }
    public static <T> T with(AnimationEngine engine, Supplier<T> action) {
        AnimationEngine previous = CURRENT.get();
        CURRENT.set(engine);
        try {
            return action.get();
        } finally {
            CURRENT.set(previous);
        }
    }
    public FrameLoop onFrame(java.util.function.Predicate<Frame> callback) {
        return with(this, () -> new FrameLoop(callback));
    }
    public long now() {
        return manualNow >= 0 ? manualNow : System.nanoTime();
    }
    public void useManualClock(long start) {
        manualNow = start;
        previous = start;
    }
    public void advance(long nanos) {
        if (manualNow < 0)
            useManualClock(1_000_000_000_000_000L);
        manualNow += Math.max(0, nanos);
    }
    public MotionPreference preference() {
        return preference;
    }
    public void preference(MotionPreference value) {
        preference = value == null ? MotionPreference.FULL : value;
    }
    public boolean step() {
        long now = now();
        float dt = Math.min(.05f, (now - previous) / 1_000_000_000f);
        previous = now;
        if (active.isEmpty()) return false;
        var cleanup = new top.wxwind.minego.runtime.Cleanup();
        with(this, () -> {
            for (AnimationTask task : java.util.List.copyOf(active)) {
                if (!active.contains(task)) continue;
                cleanup.attempt(() -> {
                    boolean keep = false;
                    try { keep = !task.closed() && task.step(now, dt); }
                    finally { if (!keep) active.remove(task); }
                });
            }
        });
        cleanup.finish();
        return !active.isEmpty();
    }
    public void close() {
        for (AnimationTask task : java.util.List.copyOf(active))
            if (task instanceof top.wxwind.minego.runtime.Disposable resource) resource.close();
        active.clear();
    }
    public boolean active() {
        return !active.isEmpty();
    }
}
