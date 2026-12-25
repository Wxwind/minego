package top.wxwind.minego.reactive;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import top.wxwind.minego.runtime.Owner;
import top.wxwind.minego.runtime.Cleanup;

/** Tracks the read only. Each successful application owns its resources until the next change. */
public final class Watch<T> extends Computation {
    private final Supplier<T> read;
    private final BiConsumer<T, T> apply;
    private Owner scope;
    private T last;
    private boolean applied, initial;

    /** Legacy changes-only constructor. Ui.watch uses MyGo's immediate first application. */
    public Watch(Owner owner, Supplier<T> read, BiConsumer<T, T> apply) {
        this(owner, read, apply, false);
    }
    public Watch(Owner owner, Supplier<T> read, BiConsumer<T, T> apply, boolean immediate) {
        super(owner);
        this.read = read;
        this.apply = apply;
        initial = !immediate;
        owner.own(this);
        execute();
    }
    @Override
    void run() {
        T next = read.get();
        if (disposed() || applied && Objects.equals(last, next))
            return;
        if (!initial) {
            applied = false;
            Tracker.untrack(() -> {
                if (scope != null)
                    scope.close();
                scope = new Owner(owner);
                try {
                    Tracker.within(scope, () -> apply.accept(next, last));
                } catch (RuntimeException | Error failure) {
                    Cleanup cleanup = new Cleanup();
                    cleanup.attempt(scope::close);
                    cleanup.suppressOn(failure);
                    throw failure;
                }
                return null;
            });
        }
        initial = false;
        last = next;
        applied = true;
    }
    @Override
    public void close() {
        super.close();
        if (scope != null)
            scope.close();
    }
}
