package top.wxwind.minego.reactive;

import top.wxwind.minego.runtime.Owner;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class Binding<T> extends Computation {
    private final boolean pre;
    @Override
    boolean preEffect() {
        return pre;
    }
    private final Supplier<T> read;
    private final Consumer<T> apply;
    private final BiPredicate<T, T> equality;
    private T previous;
    private boolean initialized;
    public Binding(Owner owner, Supplier<T> read, Consumer<T> apply) {
        this(owner, read, apply, Objects::equals);
    }
    public Binding(Owner owner, Supplier<T> read, Consumer<T> apply, BiPredicate<T, T> equality) {
        this(owner, read, apply, equality, false);
    }
    Binding(Owner owner, Supplier<T> read, Consumer<T> apply, BiPredicate<T, T> equality, boolean pre) {
        super(owner);
        this.pre = pre;
        this.read = read;
        this.apply = apply;
        this.equality = equality;
        owner.own(this);
        execute();
    }
    @Override
    void run() {
        T next = read.get();
        if (!initialized || equality == null || !equality.test(previous, next)) {
            initialized = false;
            Tracker.untrack(() -> {
                apply.accept(next);
                return null;
            });
            previous = next;
            initialized = true;
        }
    }
}
