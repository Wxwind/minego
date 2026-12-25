package top.wxwind.minego.layout;

import top.wxwind.minego.node.Container;
import top.wxwind.minego.node.Flow;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.runtime.Owner;
import top.wxwind.minego.runtime.UiRuntime;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class DynamicNode<T> extends Container {
    @Override protected boolean managesChildren() { return true; }

    private Owner branch;
    private final UiRuntime runtime;
    private final Consumer<T> renderer;
    public DynamicNode(Supplier<T> key, Consumer<T> renderer) {
        super(Flow.BOX);
        runtime = UiRuntime.current();
        this.renderer = renderer;
        new Binding<>(owner(), key, this::rebuild);
    }
    private void rebuild(T value) {
        var old = children();
        Owner next = new Owner(owner());
        Runnable content = () -> renderer.accept(value);
        if (content != null)
            runtime.owned(next, this, content);
        Owner previous = branch;
        branch = next;
        var cleanup = new top.wxwind.minego.runtime.Cleanup();
        for (var child : old) cleanup.attempt(child::leave);
        if (previous != null) cleanup.attempt(previous::close);
        cleanup.finish();
    }
}
