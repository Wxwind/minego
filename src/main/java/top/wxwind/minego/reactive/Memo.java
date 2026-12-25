package top.wxwind.minego.reactive;

import top.wxwind.minego.runtime.Owner;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

public final class Memo<T> extends Computation implements Readable<T>, ReactiveSource {
    private final Supplier<T> derive;
    private final BiPredicate<T, T> equality;
    private final Set<Computation> subscribers = new LinkedHashSet<>();
    private T value;
    private boolean initialized;
    public Memo(Owner owner, Supplier<T> derive, BiPredicate<T, T> equality) {
        super(owner);
        this.derive = derive;
        this.equality = equality == null ? Objects::equals : equality;
        owner.own(this);
    }
    private long version, checked = -1;
    private boolean dirty = true, refreshing, dispatching, threw;
    @Override
    public long version() {
        return version;
    }

    @Override
    void invalidate() {
        dirty = true;
        if (!subscribers.isEmpty())
            super.invalidate();
    }

    @Override
    void run() {
        T next = derive.get();
        if (!initialized || !equality.test(value, next))
            version++;
        value = next;
        initialized = true;
    }

    void refresh() {
        if (disposed())
            return;
        if (refreshing)
            throw new IllegalStateException("Recursive memo at owner depth " + depth());
        long epoch = Scheduler.current().epoch();
        if (!dirty && checked == epoch)
            return;
        long before = version;
        refreshing = true;
        try {
            if (dirty || dependenciesChanged()) {
                dirty = false;
                execute();
            }
            // MyGo signal.go computed: a successful retry also wakes readers
            // interrupted by an exception, even when the result is unchanged.
            if (threw && version == before)
                version++;
            threw = false;
            checked = epoch;
        } catch (RuntimeException | Error failure) {
            dirty = true;
            threw = true;
            throw failure;
        } finally {
            refreshing = false;
        }
        // An early pull can change a transitive memo which wasn't itself queued.
        if (!dispatching && version != before && !subscribers.isEmpty())
            super.invalidate();
    }

    @Override
    void dispatch() {
        dispatching = true;
        try {
            refresh();
        } finally {
            dispatching = false;
        }
        for (var reader : subscribers)
            if (reader.stale(this))
                reader.invalidate();
    }
    @Override
    public T get() {
        try {
            refresh();
        } finally {
            if (!disposed())
                Tracker.read(this);
        }
        return value;
    }
    @Override
    public T peek() {
        refresh();
        return value;
    }
    @Override
    public void subscribe(Computation value) {
        subscribers.add(value);
    }
    @Override
    public void unsubscribe(Computation value) {
        subscribers.remove(value);
    }
    @Override
    public void close() {
        super.close();
        subscribers.clear();
    }
}
