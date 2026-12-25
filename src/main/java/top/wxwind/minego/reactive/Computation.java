package top.wxwind.minego.reactive;

import top.wxwind.minego.runtime.Disposable;
import top.wxwind.minego.runtime.Owner;
import top.wxwind.minego.runtime.UiRuntime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Versions record what each reader actually observed, including early pulls inside a batch. */
abstract class Computation implements Disposable {
    final Owner owner;
    private final UiRuntime runtime = UiRuntime.currentOrNull();
    private Map<ReactiveSource, Long> deps = new LinkedHashMap<>(), scratch = new LinkedHashMap<>();
    private boolean disposed, queued, running;
    private long lastFlush;
    private int runs;

    Computation(Owner owner) {
        this.owner = owner;
    }
    final int depth() {
        return owner.depth();
    }
    final int runsIn(long id) {
        if (lastFlush != id) {
            lastFlush = id;
            runs = 0;
        }
        return ++runs;
    }
    final boolean disposed() {
        return disposed || owner.closed();
    }
    void beforeRun() {}
    abstract void run();
    boolean preEffect() {
        return false;
    }
    void dispatch() {
        execute();
    }
    void invalidate() {
        if (!disposed() && !queued) {
            queued = true;
            Scheduler.current().enqueue(this);
        }
    }
    final void dequeue() {
        queued = false;
    }
    final boolean stale(ReactiveSource source) {
        Long version = deps.get(source);
        return version != null && version != source.version();
    }
    final boolean dependenciesChanged() {
        for (var source : deps.keySet()) {
            if (source instanceof Memo<?> memo)
                memo.refresh();
            if (stale(source))
                return true;
        }
        return false;
    }
    final void execute() {
        if (disposed())
            return;
        if (running)
            throw new IllegalStateException(
                    "Recursive " + getClass().getSimpleName() + " at owner depth " + depth());
        Scheduler.current().batch(this::resume);
    }
    private void resume() {
        if (runtime == null)
            compute();
        else
            runtime.resume(owner, this::compute);
    }
    private void compute() {
        running = true;
        boolean success = false, started = false;
        try {
            beforeRun();
            if (disposed())
                return;
            started = true;
            Tracker.with(this, this::run);
            success = true;
        } finally {
            running = false;
            if (started && !disposed()) {
                // MyGo end(): retain the sources actually read, including a failed run's
                // recovery trigger, but unlink the stale tail from the previous run.
                for (var source : deps.keySet())
                    if (!scratch.containsKey(source))
                        source.unsubscribe(this);
                for (var source : scratch.keySet())
                    if (!deps.containsKey(source))
                        source.subscribe(this);
                var prior = deps;
                deps = scratch;
                scratch = prior;
                if (success) {
                    for (var source : deps.keySet())
                        if (stale(source)) {
                            invalidate();
                            break;
                        }
                }
            }
            scratch.clear();
        }
    }
    final void dependOn(ReactiveSource source) {
        if (running && !disposed() && source != this)
            scratch.put(source, source.version());
    }
    @Override
    public void close() {
        disposed = true;
        for (var source : deps.keySet()) source.unsubscribe(this);
        deps.clear();
    }
}
