package top.wxwind.minego.reactive;

import top.wxwind.minego.runtime.Disposable;
import top.wxwind.minego.runtime.Owner;
import java.util.*;

/** Wakes only readers of the old and new selected keys and retires unused keys. */
public final class Selector<K> implements Disposable {
    private final Map<K, Entry> keys = new HashMap<>();
    private K selected;
    private final Binding<K> binding;
    private boolean closed;
    public Selector(Owner owner, Readable<K> source) {
        selected = source.peek();
        binding = new Binding<>(owner, source::get, this::changed, Objects::equals, true);
        owner.own(this);
    }
    private void changed(K next) {
        if (Objects.equals(selected, next))
            return;
        Entry old = keys.get(selected), now = keys.get(next);
        selected = next;
        if (old != null)
            old.set(false);
        if (now != null)
            now.set(true);
    }
    public Readable<Boolean> is(K key) {
        if (closed)
            throw new IllegalStateException("Selector is disposed");
        return new Readable<>() {
            @Override
            public Boolean get() {
                if (closed)
                    throw new IllegalStateException("Selector is disposed");
                if (!Tracker.tracking())
                    return peek();
                return keys.computeIfAbsent(key, Entry::new).get();
            }
            @Override
            public Boolean peek() {
                if (closed)
                    throw new IllegalStateException("Selector is disposed");
                return Objects.equals(selected, key);
            }
        };
    }
    public int retainedKeys() {
        return keys.size();
    }
    @Override
    public void close() {
        if (closed)
            return;
        closed = true;
        binding.close();
        for (Entry entry : Set.copyOf(keys.values())) entry.dispose();
        keys.clear();
    }
    private final class Entry implements Readable<Boolean>, ReactiveSource {
        private final K key;
        private final Set<Computation> subscribers = new LinkedHashSet<>();
        private boolean value;
        private long version;
        public long version() {
            return version;
        }
        private Entry(K key) {
            this.key = key;
            value = Objects.equals(selected, key);
        }
        private void set(boolean next) {
            if (value == next)
                return;
            value = next;
            version++;
            Scheduler.current().changed();
            java.util.List.copyOf(subscribers).forEach(Computation::invalidate);
        }
        @Override
        public Boolean get() {
            Tracker.read(this);
            return value;
        }
        @Override
        public Boolean peek() {
            return value;
        }
        @Override
        public void subscribe(Computation computation) {
            subscribers.add(computation);
        }
        @Override
        public void unsubscribe(Computation computation) {
            subscribers.remove(computation);
            if (subscribers.isEmpty())
                keys.remove(key, this);
        }
        private void dispose() {
            subscribers.clear();
        }
    }
}
