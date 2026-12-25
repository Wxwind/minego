package top.wxwind.minego.reactive;

import java.util.*;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.runtime.Owner;
import static org.junit.jupiter.api.Assertions.*;

// MyGo internal/reactive/{features,robust,recovery,states}_test.go.
// Exceptions propagate to the caller. A signal write replaces an explicit boundary retry.
class MyGoRecoveryTest {
    @Test
    void failedReaderOfUnchangedMemo() {
        for (int through = 0; through < 3; through++) {
            var owner = new Owner(null);
            try {
                var a = new Signal<>(1);
                var b = new Signal<>(0);
                Memo<Integer> m = new Memo<>(owner, () -> 4 / a.get() / 4, null);
                for (int i = 0; i < through; i++) m = new Memo<>(owner, m::get, null);
                var last = m;
                int[] got = {-1};
                new Effect(owner, () -> got[0] = b.get() + last.get());
                assertThrows(ArithmeticException.class, () -> Scheduler.current().batch(() -> {
                    b.set(10);
                    a.set(0);
                }));
                a.set(1);
                assertEquals(11, got[0], "memo depth " + through);
            } finally {
                owner.close();
            }
        }
    }
    @Test
    void memoPanicOnFirstReadSubscribes() {
        var owner = new Owner(null);
        try {
            var denominator = new Signal<>(0);
            var memo = new Memo<>(owner, () -> 10 / denominator.get(), null);
            List<Integer> seen = new ArrayList<>();
            new Effect(owner, () -> {
                try {
                    seen.add(memo.get());
                } catch (ArithmeticException e) {
                    seen.add(-1);
                }
            });
            denominator.set(2);
            assertEquals(List.of(-1, 5), seen);
        } finally {
            owner.close();
        }
    }
    @Test
    void watchRecoveryKeepsApply() {
        var owner = new Owner(null);
        try {
            var n = new Signal<>(1);
            var log = new ArrayList<Boolean>();
            new Watch<>(owner, () -> {
                if (n.get() < 0)
                    throw new IllegalArgumentException();
                return n.get() > 0;
            }, (v, prev) -> log.add(v), true);
            assertThrows(IllegalArgumentException.class, () -> n.set(-1));
            n.set(2);
            assertEquals(List.of(true), log);
        } finally {
            owner.close();
        }
    }
    @Test
    void watchApplyPanicRetriesWithPrev() {
        var owner = new Owner(null);
        try {
            var n = new Signal<>(1);
            var retry = new Signal<>(false);
            var log = new ArrayList<String>();
            new Watch<>(owner,
                    ()
                            -> {
                        retry.get();
                        return n.get();
                    },
                    (v, prev)
                            -> {
                        log.add(v + "/" + prev);
                        if (v == 2 && !retry.peek())
                            throw new IllegalArgumentException();
                    },
                    true);
            assertThrows(IllegalArgumentException.class, () -> n.set(2));
            retry.set(true);
            assertEquals(List.of("1/null", "2/1", "2/1"), log);
        } finally {
            owner.close();
        }
    }
    @Test
    void watchApplyWritesAfter() {
        var owner = new Owner(null);
        try {
            var s = new Signal<>(0);
            var out = new Signal<>(0);
            var log = new ArrayList<String>();
            new Effect(owner, () -> log.add("effect " + out.get()));
            new Watch<>(owner, s::get, (v, prev) -> {
                out.set(v);
                log.add("applied " + v);
            }, true);
            log.clear();
            s.set(1);
            assertEquals(List.of("applied 1", "effect 1"), log);
        } finally {
            owner.close();
        }
    }
    @Test
    void memoWritingIsNoCycle() {
        var owner = new Owner(null);
        try {
            var a = new Signal<>(0);
            var side = new Signal<>(0);
            var seen = new ArrayList<Integer>();
            var m = new Memo<>(owner, () -> {
                int v = a.get();
                side.set(v);
                return v * 2;
            }, null);
            new Effect(owner, () -> seen.add(side.get() + m.get()));
            a.set(1);
            assertEquals(3, seen.getLast());
        } finally {
            owner.close();
        }
    }
    @Test
    void memoIsLazyAndRetriesAfterPanic() {
        var owner = new Owner(null);
        try {
            var a = new Signal<>(0);
            int[] computes = {0};
            var m = new Memo<>(owner, () -> {
                computes[0]++;
                if (a.get() == 1)
                    throw new IllegalStateException();
                return a.get() * 10;
            }, null);
            assertEquals(0, computes[0]);
            assertEquals(0, m.get());
            a.set(1);
            assertEquals(1, computes[0]);
            assertThrows(IllegalStateException.class, m::get);
            a.set(2);
            assertEquals(20, m.get());
            assertEquals(3, computes[0]);
        } finally {
            owner.close();
        }
    }
    @Test
    void effectDisposingItselfLeaksNothing() {
        var owner = new Owner(null);
        var a = new Signal<>(0);
        var b = new Signal<>(0);
        int[] runs = {0};
        new Effect(owner, () -> {
            runs[0]++;
            if (a.get() == 1) {
                owner.close();
                b.get();
            }
        });
        a.set(1);
        b.set(1);
        a.set(2);
        assertEquals(2, runs[0]);
    }
}
