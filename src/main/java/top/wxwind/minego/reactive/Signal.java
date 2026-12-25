package top.wxwind.minego.reactive;

import net.minecraft.client.Minecraft;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;

/** Observable value. Writes are synchronous and require the Minecraft client thread. */
public final class Signal<T> implements Readable<T>, ReactiveSource {
    private final Set<Computation> subscribers = new LinkedHashSet<>();
    private final BiPredicate<T, T> equality;
    private T value;
    private long version;
    public long version() {
        return version;
    }
    public Signal(T value) {
        this(value, Objects::equals);
    }
    public Signal(T value, BiPredicate<T, T> equality) {
        this.value = value;
        this.equality = equality;
    }
    @Override
    public T get() {
        Tracker.read(this);
        return value;
    }
    @Override
    public T peek() {
        return value;
    }
    public void set(T next) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && !client.isSameThread())
            throw new IllegalStateException("UI signals must be mutated on the Minecraft client thread");
        if (equality != null && equality.test(value, next))
            return;
        value = next;
        version++;
        Scheduler.current().changed();
        Scheduler.current().batch(() -> subscribers.forEach(Computation::invalidate));
    }
    public void update(UnaryOperator<T> operation) {
        set(operation.apply(value));
    }
    @Override
    public void subscribe(Computation value) {
        subscribers.add(value);
    }
    @Override
    public void unsubscribe(Computation value) {
        subscribers.remove(value);
    }
}
