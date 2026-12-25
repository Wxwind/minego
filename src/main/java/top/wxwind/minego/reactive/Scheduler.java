package top.wxwind.minego.reactive;

import java.util.ArrayDeque;
import java.util.ArrayList;

/** MyGo internal/reactive/reactive.go: FIFO buckets per owner depth, with a pre-effect phase. */
public final class Scheduler {
    private static final ThreadLocal<Scheduler> LOCAL = ThreadLocal.withInitial(Scheduler::new);
    private final Buckets pre = new Buckets(), normal = new Buckets();
    private int batchDepth;
    private boolean flushing;
    private long epoch, flushId;

    private static final class Buckets {
        private final ArrayList<ArrayDeque<Computation>> queues = new ArrayList<>();
        private int low;
        void add(Computation item) {
            int depth = item.depth();
            while (queues.size() <= depth) queues.add(new ArrayDeque<>());
            queues.get(depth).addLast(item);
            low = Math.min(low, depth);
        }
        Computation poll() {
            while (low < queues.size()) {
                var item = queues.get(low).pollFirst();
                if (item != null) {
                    // The node may have moved while waiting for its turn.
                    if (item.depth() == low)
                        return item;
                    add(item);
                } else
                    low++;
            }
            return null;
        }
    }
    public static Scheduler current() {
        return LOCAL.get();
    }
    long epoch() {
        return epoch;
    }
    void changed() {
        epoch++;
    }

    void enqueue(Computation item) {
        (item.preEffect() ? pre : normal).add(item);
        if (batchDepth == 0 && !flushing)
            flush();
    }
    private Computation poll() {
        Computation item = pre.poll();
        return item == null ? normal.poll() : item;
    }
    public void batch(Runnable action) {
        batchDepth++;
        Throwable failure = null;
        try {
            action.run();
        } catch (RuntimeException | Error ex) {
            failure = ex;
            throw ex;
        } finally {
            if (--batchDepth == 0 && !flushing) {
                try {
                    flush();
                } catch (RuntimeException | Error ex) {
                    if (failure == null)
                        throw ex;
                    if (failure != ex)
                        failure.addSuppressed(ex);
                }
            }
        }
    }
    public void flush() {
        if (flushing || batchDepth != 0)
            return;
        flushing = true;
        flushId++;
        RuntimeException failure = null;
        try {
            Computation next;
            while ((next = poll()) != null) {
                next.dequeue();
                if (next.disposed())
                    continue;
                if (next.runsIn(flushId) > 1000)
                    throw new IllegalStateException("Reactive cycle in " + next.getClass().getSimpleName()
                            + " at owner depth " + next.depth() + " after 1000 runs");
                try {
                    next.dispatch();
                } catch (RuntimeException ex) {
                    if (failure == null)
                        failure = ex;
                    else if (failure != ex)
                        failure.addSuppressed(ex);
                }
            }
            if (failure != null)
                throw failure;
        } finally {
            Computation pending;
            while ((pending = poll()) != null) pending.dequeue();
            flushing = false;
        }
    }
}
