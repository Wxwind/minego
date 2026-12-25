package top.wxwind.minego.reactive;
import top.wxwind.minego.runtime.Owner;
import java.util.function.Supplier;
public final class ReactiveAccess {
    private ReactiveAccess() {}
    public static <T> T untrack(Supplier<T> value) {
        return Tracker.untrack(value);
    }
    public static void within(Owner scope, Runnable action) {
        Tracker.within(scope, action);
    }
    public static Owner ownerOr(Owner fallback) {
        Owner owner = Tracker.owner();
        return owner == null ? fallback : owner;
    }
}
