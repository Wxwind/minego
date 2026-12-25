package top.wxwind.minego.reactive;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.runtime.Owner;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class FailureTest {
    @Test
    void exceptionDoesNotStrandOtherSubscribersOrCommitBrokenValues() {
        Owner scope = new Owner(null);
        try {
            Signal<Integer> n = new Signal<>(0);
            var seen = new ArrayList<Integer>();
            var watch = new ArrayList<Integer>();
            var memo = new Memo<>(scope, () -> {
                if (n.get() == 1)
                    throw new IllegalStateException();
                return n.get();
            }, null);
            new Effect(scope, () -> seen.add(memo.get()));
            new Binding<>(scope, n::get, v -> {
                if (v == 1)
                    throw new IllegalArgumentException();
            });
            new Watch<>(scope, n::get, (v, old) -> {
                if (v == 1)
                    throw new IllegalStateException();
                watch.add(old);
            });
            new Effect(scope, () -> seen.add(-n.get()));
            assertEquals(2, assertThrows(IllegalStateException.class, () -> n.set(1)).getSuppressed().length);
            n.set(2);
            assertEquals(List.of(0), watch);
            assertEquals(List.of(0, 0, -1, -2, 2), seen);
        } finally {
            scope.close();
        }
    }

    @Test
    void failedEffectReleasesItsRunAndCanRetry() {
        Signal<Integer> n = new Signal<>(0);
        var released = new ArrayList<Integer>();
        Owner scope = new Owner(null);
        try {
            new Effect(scope, () -> {
                int value = n.get();
                ReactiveAccess.ownerOr(scope).cleanup(() -> released.add(value));
                if (value == 1)
                    throw new IllegalArgumentException();
            });
            assertThrows(IllegalArgumentException.class, () -> n.set(1));
            assertEquals(List.of(0, 1), released);
            n.set(2);
        } finally {
            scope.close();
        }
        n.set(3);
        assertEquals(List.of(0, 1, 2), released);
    }

    @Test
    void cycleDiagnosticAndReset() {
        Owner scope = new Owner(null);
        try {
            Signal<Integer> n = new Signal<>(0);
            new Effect(scope, () -> {
                if (n.get() > 0)
                    n.update(v -> v + 1);
            });
            var error = assertThrows(IllegalStateException.class, () -> n.set(1));
            assertTrue(error.getMessage().contains("Effect at owner depth 0"));
            n.set(0);
            assertThrows(IllegalStateException.class, () -> n.set(1));
        } finally {
            scope.close();
        }
    }
}
