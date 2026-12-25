package top.wxwind.minego.reactive;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.runtime.Owner;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Behaviour ports of MyGo internal/reactive/reactive_test.go. */
class ReactivePortTest {
    @Test
    void effectRunsOnChange() {
        Signal<Integer> signal = new Signal<>(1);
        List<Integer> seen = new ArrayList<>();
        Owner owner = new Owner(null);
        new Effect(owner, () -> seen.add(signal.get()));
        signal.set(2);
        signal.set(2);
        signal.set(3);
        assertEquals(List.of(1, 2, 3), seen);
        owner.close();
    }

    @Test
    void diamondIsGlitchFree() {
        Signal<Integer> a = new Signal<>(1);
        Owner owner = new Owner(null);
        int[] bRuns = {0}, cRuns = {0};
        List<Integer> seen = new ArrayList<>();
        Memo<Integer> b = new Memo<>(owner, () -> {
            bRuns[0]++;
            return a.get() * 2;
        }, null);
        Memo<Integer> c = new Memo<>(owner, () -> {
            cRuns[0]++;
            return a.get() * 3;
        }, null);
        new Effect(owner, () -> seen.add(b.get() + c.get()));
        a.set(2);
        assertEquals(List.of(5, 10), seen);
        assertEquals(2, bRuns[0]);
        assertEquals(2, cRuns[0]);
        owner.close();
    }

    @Test
    void memoCutsOffUnchangedValues() {
        Signal<Integer> n = new Signal<>(1);
        Owner owner = new Owner(null);
        int[] runs = {0};
        Memo<Boolean> odd = new Memo<>(owner, () -> n.get() % 2 == 1, null);
        new Effect(owner, () -> {
            odd.get();
            runs[0]++;
        });
        n.set(3);
        n.set(5);
        assertEquals(1, runs[0]);
        n.set(4);
        assertEquals(2, runs[0]);
        owner.close();
    }

    @Test
    void dependenciesFollowLastRun() {
        Signal<Boolean> useA = new Signal<>(true);
        Signal<Integer> a = new Signal<>(0), b = new Signal<>(0);
        Owner owner = new Owner(null);
        int[] runs = {0};
        new Effect(owner, () -> {
            runs[0]++;
            if (useA.get())
                a.get();
            else
                b.get();
        });
        useA.set(false);
        runs[0] = 0;
        a.set(1);
        assertEquals(0, runs[0]);
        b.set(1);
        assertEquals(1, runs[0]);
        owner.close();
    }

    @Test
    void batchRunsEffectOnce() {
        Signal<Integer> a = new Signal<>(0), b = new Signal<>(0);
        Owner owner = new Owner(null);
        int[] runs = {0};
        new Effect(owner, () -> {
            a.get();
            b.get();
            runs[0]++;
        });
        Scheduler.current().batch(() -> {
            a.set(1);
            b.set(1);
            a.set(2);
        });
        assertEquals(2, runs[0]);
        owner.close();
    }

    @Test
    void effectDisposesWhatItsPreviousRunOwned() {
        Signal<Boolean> show = new Signal<>(true);
        Signal<Integer> source = new Signal<>(0);
        Owner owner = new Owner(null);
        int[] innerRuns = {0};
        new Effect(owner, () -> {
            if (show.get())
                new Effect(ReactiveAccess.ownerOr(owner), () -> {
                    source.get();
                    innerRuns[0]++;
                });
        });
        assertEquals(1, innerRuns[0]);
        show.set(false);
        source.set(1);
        assertEquals(1, innerRuns[0]);
        owner.close();
    }

    @Test
    void bindingApplyDoesNotBecomeADependency() {
        Signal<Integer> read = new Signal<>(0), incidental = new Signal<>(0);
        Owner owner = new Owner(null);
        int[] applies = {0};
        new Binding<>(owner, read::get, value -> {
            incidental.get();
            applies[0]++;
        });
        incidental.set(1);
        assertEquals(1, applies[0]);
        read.set(1);
        assertEquals(2, applies[0]);
        owner.close();
    }

    @Test
    void selectorRetiresUnusedKeys() {
        Signal<Integer> selected = new Signal<>(0);
        Owner owner = new Owner(null);
        Selector<Integer> selector = new Selector<>(owner, selected);
        Owner row = new Owner(owner);
        new Effect(row, () -> selector.is(1).get());
        assertEquals(1, selector.retainedKeys());
        row.close();
        assertEquals(0, selector.retainedKeys());
        owner.close();
    }

    @Test
    void parentRunsBeforeAQueuedChildItOwns() {
        Signal<Boolean> show = new Signal<>(true);
        Owner owner = new Owner(null);
        List<Boolean> inner = new ArrayList<>();
        new Effect(owner, () -> {
            if (show.get())
                new Effect(ReactiveAccess.ownerOr(owner), () -> inner.add(show.get()));
        });
        show.set(false);
        assertEquals(List.of(true), inner);
        owner.close();
    }
}
