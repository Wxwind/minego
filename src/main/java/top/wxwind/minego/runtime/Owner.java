package top.wxwind.minego.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Lifetime shared by a view, a structural branch, or a keyed row. */
public final class Owner implements Disposable {
    private Owner parent;
    private int depth;
    private boolean boundary;
    private final List<Disposable> owned = new ArrayList<>();
    private final List<Runnable> cleanups = new ArrayList<>();
    private boolean closed, disposing;

    public Owner(Owner parent) {
        this.parent = parent;
        depth = parent == null ? 0 : parent.depth + 1;
        if (parent != null)
            parent.own(this);
    }
    public Owner parent() {
        return parent;
    }
    public int depth() {
        return depth;
    }

    void markBoundary() {
        boundary = true;
    }
    private Owner boundary() {
        Owner scope = this;
        while (!scope.boundary && scope.parent != null) scope = scope.parent;
        return scope;
    }
    public boolean canMoveTo(Owner next) {
        return next != null && !closed && !disposing && !next.closed && !next.disposing
                && parent != null && !parent.disposing && boundary() == next.boundary() && !next.descendsFrom(this);
    }
    /** Rebind an ordinary node's lifetime without crossing a branch or keyed row. */
    public void moveTo(Owner next) {
        if (parent == next)
            return;
        if (closed || disposing || next.closed || next.disposing || parent == null || parent.disposing)
            throw new IllegalStateException("Cannot move a disposed or root owner");
        if (boundary() != next.boundary() || next.descendsFrom(this))
            throw new IllegalArgumentException("Cannot move across UI lifetime boundaries");
        next.own(this);
        parent.owned.remove(this);
        parent = next;
        updateDepth(next.depth + 1);
    }
    private void updateDepth(int value) {
        depth = value;
        for (Disposable item : owned)
            if (item instanceof Owner child)
                child.updateDepth(value + 1);
    }
    public boolean descendsFrom(Owner ancestor) {
        for (Owner value = this; value != null; value = value.parent)
            if (value == ancestor)
                return true;
        return false;
    }
    public boolean closed() {
        return closed || disposing;
    }
    public <T extends Disposable> T own(T value) {
        if (closed || disposing) {
            value.close();
            throw new IllegalStateException("UI owner is already disposed");
        }
        owned.add(value);
        return value;
    }
    public void cleanup(Runnable cleanup) {
        Objects.requireNonNull(cleanup);
        if (closed || disposing) {
            cleanup.run();
            throw new IllegalStateException("UI owner is already disposed");
        }
        cleanups.add(cleanup);
    }
    @Override
    public void close() {
        if (closed || disposing)
            return;
        disposing = true;
        Cleanup cleanup = new Cleanup();
        top.wxwind.minego.reactive.ReactiveAccess.untrack(() -> {
            // MyGo internal/reactive/owner.go: dispose owned resources first,
            // then run local cleanup callbacks, each in reverse registration order.
            for (int i = owned.size() - 1; i >= 0; i--) cleanup.attempt(owned.get(i)::close);
            owned.clear();
            for (int i = cleanups.size() - 1; i >= 0; i--) cleanup.attempt(cleanups.get(i));
            cleanups.clear();
            return null;
        });
        closed = true;
        disposing = false;
        if (parent != null && !parent.disposing)
            parent.owned.remove(this);
        cleanup.finish();
    }
}
