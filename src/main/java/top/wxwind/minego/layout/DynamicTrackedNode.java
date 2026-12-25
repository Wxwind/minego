package top.wxwind.minego.layout;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Effect;
import top.wxwind.minego.runtime.*;
public final class DynamicTrackedNode extends Container {
    @Override protected boolean managesChildren() { return true; }

    private Owner branch;
    private final UiRuntime runtime;
    private final Runnable renderer;
    public DynamicTrackedNode(Runnable renderer) {
        super(Flow.BOX);
        this.renderer = renderer;
        runtime = UiRuntime.current();
        new Effect(owner(), this::rebuild);
    }
    private void rebuild() {
        var old = children();
        Owner next = new Owner(owner());
        Runnable content = renderer;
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
