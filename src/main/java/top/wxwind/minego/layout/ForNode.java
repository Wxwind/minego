package top.wxwind.minego.layout;

import top.wxwind.minego.node.Container;
import top.wxwind.minego.node.Flow;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.reactive.Binding;

import top.wxwind.minego.runtime.UiRuntime;
import top.wxwind.minego.runtime.Cleanup;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ForNode<T, K> extends Container {
    @Override protected boolean managesChildren() { return true; }

    private record Row<T>(T item, Node node) {}
    private final Map<K, Row<T>> rows = new LinkedHashMap<>(), leaving = new LinkedHashMap<>();
    private final Function<T, K> key;
    private final Consumer<T> renderer;
    private final UiRuntime runtime;
    private final boolean strict;
    public ForNode(Supplier<? extends List<T>> source, Function<T, K> key, Consumer<T> renderer) {
        this(source,key,renderer,false);
    }
    public ForNode(Supplier<? extends List<T>> source, Function<T,K> key, Consumer<T> renderer, boolean strict) {
        super(Flow.COLUMN);
        this.strict = strict;
        this.key = key;
        this.renderer = renderer;
        runtime = UiRuntime.current();
        new Binding<>(owner(), source::get, this::reconcile, null);
    }
    private void reconcile(List<T> items) {
        Map<K, T> unique = new LinkedHashMap<>();
        for (T item : items) {
            K id = key.apply(item);
            if (unique.containsKey(id)) {
                if (strict) throw new IllegalStateException("Duplicate ui.For key: " + id);
                continue; // ui/flow.go: first occurrence wins.
            }
            unique.put(id, item);
        }
        // Stage every fallible build before detaching or reviving any existing row.
        Map<K, Row<T>> next = new LinkedHashMap<>();
        List<Node> staged = new ArrayList<>();
        try {
            unique.forEach((id, item) -> {
                Row<T> row = rows.getOrDefault(id, leaving.get(id));
                if (row == null || row.node.disposed() || !Objects.deepEquals(row.item, item)) {
                    Container[] made = new Container[1];
                    runtime.children(this, () -> made[0] = new Container(Flow.COLUMN));
                    Container fragment = made[0];
                    fragment.owner().cleanup(() -> leaving.remove(id, new Row<>(item, fragment)));
                    staged.add(fragment);
                    runtime.owned(fragment.owner(), fragment, () -> renderer.accept(item));
                    row = new Row<>(item, fragment);
                }
                next.put(id, row);
            });
        } catch (RuntimeException | Error failure) {
            Cleanup rollback = new Cleanup();
            staged.forEach(node -> rollback.attempt(node::close));
            rollback.suppressOn(failure);
            throw failure;
        }
        // The new rows are complete. Even a failing cleanup must not leave an
        // old index describing a partially updated list.
        Cleanup cleanup = new Cleanup();
        rows.forEach((id, row) -> {
            if (next.get(id) == row)
                return;
            if (next.containsKey(id))
                cleanup.attempt(row.node::leave);
            else {
                cleanup.attempt(row.node::leaveRetained);
                if (!row.node.disposed())
                    leaving.put(id, row);
            }
        });
        next.forEach((id, row) -> {
            Row<T> old = leaving.remove(id);
            if (old == row)
                reviveChild(row.node);
            else if (old != null)
                cleanup.attempt(old.node::close);
            if (row.node.parent() != this)
                append(row.node);
        });
        rows.clear();
        rows.putAll(next);
        reorder(next.values().stream().map(Row::node).toList());
        cleanup.finish();
    }
}
