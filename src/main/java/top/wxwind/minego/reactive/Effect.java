package top.wxwind.minego.reactive;
import top.wxwind.minego.runtime.Owner;
import top.wxwind.minego.runtime.Cleanup;
public final class Effect extends Computation {
    private final Owner parent;
    private final Runnable action;
    private Owner runOwner;
    public Effect(Owner owner, Runnable action) {
        super(owner);
        parent = owner;
        this.action = action;
        owner.own(this);
        execute();
    }
    @Override
    void beforeRun() {
        if (runOwner != null)
            runOwner.close();
    }
    @Override
    void run() {
        runOwner = new Owner(parent);
        try {
            Tracker.within(runOwner, action);
        } catch (RuntimeException | Error failure) {
            Cleanup cleanup = new Cleanup();
            cleanup.attempt(runOwner::close);
            cleanup.suppressOn(failure);
            throw failure;
        }
    }
    @Override
    public void close() {
        super.close();
        if (runOwner != null) {
            runOwner.close();
            runOwner = null;
        }
    }
}
