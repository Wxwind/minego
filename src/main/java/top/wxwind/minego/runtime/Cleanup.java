package top.wxwind.minego.runtime;

/** Finish the whole teardown even if a user callback fails. The first failure owns the rest. */
public final class Cleanup {
    private Throwable failure;

    public void attempt(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | Error ex) {
            if (failure == null)
                failure = ex;
            else if (failure != ex)
                failure.addSuppressed(ex);
        }
    }
    public void finish() {
        if (failure instanceof RuntimeException ex)
            throw ex;
        if (failure instanceof Error ex)
            throw ex;
    }
    public void suppressOn(Throwable primary) {
        if (failure != null && failure != primary)
            primary.addSuppressed(failure);
    }
}
