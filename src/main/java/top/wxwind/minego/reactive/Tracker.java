package top.wxwind.minego.reactive;

import top.wxwind.minego.runtime.Owner;
import java.util.function.Supplier;

final class Tracker {
    private static final ThreadLocal<Computation> ACTIVE = new ThreadLocal<>();
    private static final ThreadLocal<Owner> ACTIVE_OWNER = new ThreadLocal<>();
    private Tracker() {}
    static boolean tracking() {
        return ACTIVE.get() != null;
    }
    static void read(ReactiveSource source) {
        Computation value = ACTIVE.get();
        if (value != null)
            value.dependOn(source);
    }
    static void with(Computation value, Runnable action) {
        Computation previous = ACTIVE.get();
        ACTIVE.set(value);
        try {
            action.run();
        } finally {
            if (previous == null)
                ACTIVE.remove();
            else
                ACTIVE.set(previous);
        }
    }
    static <T> T untrack(Supplier<T> supplier) {
        Computation previous = ACTIVE.get();
        ACTIVE.remove();
        try {
            return supplier.get();
        } finally {
            if (previous != null)
                ACTIVE.set(previous);
        }
    }
    static void within(Owner owner, Runnable action) {
        Owner previous = ACTIVE_OWNER.get();
        ACTIVE_OWNER.set(owner);
        try {
            action.run();
        } finally {
            if (previous == null)
                ACTIVE_OWNER.remove();
            else
                ACTIVE_OWNER.set(previous);
        }
    }
    static Owner owner() {
        return ACTIVE_OWNER.get();
    }
}
