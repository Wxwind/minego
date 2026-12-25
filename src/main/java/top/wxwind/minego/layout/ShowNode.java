package top.wxwind.minego.layout;

import top.wxwind.minego.node.Container;
import top.wxwind.minego.node.Flow;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.runtime.Owner;
import top.wxwind.minego.runtime.UiRuntime;

import java.util.function.Supplier;

public final class ShowNode extends Container {
    @Override protected boolean managesChildren() { return true; }

    private Owner branch;
    private final UiRuntime runtime;
    private final Runnable yes, no;
    public ShowNode(Supplier<Boolean> condition, Runnable yes, Runnable no) {
        super(Flow.BOX);
        runtime = UiRuntime.current();
        this.yes = yes;
        this.no = no;
        new Binding<>(owner(), condition, this::show);
    }
    private void show(boolean value) {
        var old = children();
        Owner next = new Owner(owner());
        Runnable content = value ? yes : no;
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
