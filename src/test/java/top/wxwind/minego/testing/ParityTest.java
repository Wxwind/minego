package top.wxwind.minego.testing;

import java.util.*;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.style.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.runtime.*;
import static org.junit.jupiter.api.Assertions.*;

class ParityTest {
    @Test
    void windowMountedInEffectOwnsItsOwnResources() {
        var outer = Ui.newSignal(0);
        var label = Ui.newSignal("first");
        UiTester[] nested = {null};
        try (var t = new UiTester(()
                                          -> Ui.effect(() -> {
            outer.get();
            if (nested[0] == null)
                nested[0] = new UiTester(() -> {
                    var memo = Ui.newMemo(label::get);
                    Ui.text(() -> Component.literal(memo.get()));
                }, 100, 60);
        }),
                     120, 60)) {
            outer.set(1);
            label.set("second");
            nested[0].frame();
            assertTrue(nested[0].hasExactText("second"));
        } finally {
            if (nested[0] != null)
                nested[0].close();
        }
    }

    @Test
    void cleanupReadIsUntracked() {
        var src = Ui.newSignal(0);
        var incidental = Ui.newSignal(0);
        int[] runs = {0};
        try (var t = new UiTester(()
                                          -> Ui.effect(() -> {
            src.get();
            runs[0]++;
            Ui.onCleanup(incidental::get);
        }),
                     100, 60)) {
            src.set(1);
            incidental.set(1);
            assertEquals(2, runs[0]);
        }
    }

    @Test
    void cleanupFailureDoesNotPoisonNextKeyedUpdate() {
        var values = new Signal<>(List.of(1, 2));
        try (var t = new UiTester(() -> Ui.forEach(values::get, i -> i, i -> {
            Ui.text("" + i);
            if (i == 1)
                Ui.onCleanup(() -> { throw new IllegalStateException("cleanup"); });
        }), 100, 60)) {
            assertThrows(IllegalStateException.class, () -> values.set(List.of(3)));
            assertEquals(List.of("3"), t.texts());
            values.set(List.of(4, 5));
            t.frame();
            assertEquals(List.of("4", "5"), t.texts());
        }
    }

    @Test
    void frameCallbacksRunInTheirViewAndCanCloseIt() {
        UiTester[] t = {null};
        UiRuntime[] expected = {null};
        int[] n = {0};
        t[0] = new UiTester(() -> {
            expected[0] = Ui.current();
            Ui.onFrame(frame -> {
                if (n[0]++ == 0)
                    return true;
                assertSame(expected[0], Ui.current());
                t[0].close();
                return true;
            });
        }, 100, 100);
        try {
            t[0].frame();
            assertFalse(t[0].animating());
        } finally {
            t[0].close();
        }
    }

    @Test
    void frameOrderAndSingleFlush() {
        var a = Ui.newSignal(0);
        var b = Ui.newSignal(0);
        var seen = new ArrayList<String>();
        try (var t = new UiTester(() -> {
            Ui.effect(() -> seen.add(a.get() + ":" + b.get()));
            Ui.onFrame(frame -> {
                a.set(1);
                return false;
            });
            Ui.onFrame(frame -> {
                b.set(a.peek());
                return false;
            });
        }, 100, 60)) {
            assertEquals(List.of("0:0", "1:1"), seen);
            assertFalse(t.animating());
        }
    }

    @Test
    void transitionFirstFrameIsCappedAfterAnIdleWake() {
        var move = Ui.newSignal(false);
        var transition = Transition.builder().pose().animation(Animation.curve(300, Easings.LINEAR)).build();
        try (var t = new UiTester(
                     ()
                             -> Ui.text("box").style(() -> S.of(S.x(move.get() ? 300 : 0), S.animate(transition))),
                     400, 100)) {
            move.set(true);
            t.view().advanceHeadless(60_000_000);
            float x = t.find("box").orElseThrow().x();
            assertTrue(x > 0 && x <= 17, "First frame x=" + x);
            t.frame();
            assertEquals(x + 16, t.find("box").orElseThrow().x(), .01);
            t.settle();
        }
    }

    @Test
    void matchCarriesOldColorsAndRespectsDestinationScale() {
        Node[] node = {null};
        var big = Ui.newSignal(false);
        var motion = Transition.builder()
                             .match("item")
                             .colors()
                             .position()
                             .size()
                             .animation(Animation.curve(64, Easings.LINEAR))
                             .build();
        try (var t = new UiTester(
                     ()
                             -> Ui.dynamicOn(big::get,
                                     b
                                     -> node[0] = Ui.box().style(S.background(b ? 0xffeeeeee : 0xff222222),
                                                S.scale(b ? 2 : 1), S.size(b ? 40 : 10, 20), S.animate(motion))),
                     100, 100)) {
            big.set(true);
            t.frame();
            assertEquals(0xff222222, node[0].style().background());
            assertEquals(10, node[0].screenBounds().width());
            t.settle();
            assertEquals(80, node[0].screenBounds().width());
            assertEquals(0xffeeeeee, node[0].style().background());
        }
    }

    @Test
    void ownEngineAndDisabledAnimation() {
        var engine = new AnimationEngine();
        engine.useManualClock(1);
        int[] frames = {0};
        var loop = engine.onFrame(frame -> {
            frames[0]++;
            return false;
        });
        try {
            engine.step();
            assertEquals(1, frames[0]);
            var value =
                    AnimationEngine.with(engine, () -> new AnimatedFloat(0, Animation.curve(1000, Easings.LINEAR)));
            value.set(1);
            engine.preference(MotionPreference.DISABLED);
            engine.advance(16_000_000);
            assertFalse(engine.step());
            assertEquals(1, value.get());
            assertTrue(value.settled().get());
        } finally {
            loop.close();
        }
    }

    @Test
    void dynamicBranchRetainsBindingsOnFailedReplacement() {
        var key = Ui.newSignal(1);
        var value = Ui.newSignal("ready");
        try (var t = new UiTester(() -> Ui.dynamicOn(key::get, k -> {
            Ui.text(() -> Component.literal(value.get() + k));
            if (k == 2)
                throw new IllegalStateException("bad");
        }), 100, 100)) {
            assertThrows(IllegalStateException.class, () -> key.set(2));
            value.set("ok");
            t.frame();
            assertEquals(List.of("ok1"), t.texts());
            key.set(3);
            assertEquals(List.of("ok3"), t.texts());
        }
    }

    @Test
    void firstItemOfDuplicateKeyWins() {
        var items = new Signal<>(List.of("a1", "b1", "a2"));
        try (var t = new UiTester(() -> Ui.forEach(items::get, v -> v.charAt(0), v -> Ui.text(v)), 100, 100)) {
            assertEquals(List.of("a1", "b1"), t.texts());
            items.set(List.of("b2", "a2", "a1"));
            assertEquals(List.of("b2", "a2"), t.texts());
        }
    }

    @Test
    void removedBranchDoesNotComputeItsDirtyMemo() {
        var n = Ui.newSignal(0);
        try (var t = new UiTester(() -> Ui.show(() -> n.get() == 0, () -> {
            var child = Ui.newMemo(() -> {
                if (n.get() != 0)
                    throw new IllegalStateException("expired row");
                return "row";
            });
            Ui.text(() -> Component.literal(child.get()));
        }), 100, 100)) {
            n.set(1);
            t.frame();
            assertFalse(t.hasExactText("row"));
        }
    }

    @Test
    void stoppedRunDropsDependenciesItNoLongerReads() {
        var flip = Ui.newSignal(false);
        var previous = Ui.newSignal(0);
        var retry = Ui.newSignal(0);
        int[] runs = {0};
        var root = new Owner(null);
        try {
            new Effect(root, () -> {
                runs[0]++;
                if (!flip.get())
                    previous.get();
                else if (retry.get() == 0)
                    throw new IllegalStateException("retry");
            });
            assertThrows(IllegalStateException.class, () -> flip.set(true));
            previous.set(1);
            assertEquals(2, runs[0]);
            retry.set(1);
            assertEquals(3, runs[0]);
        } finally {
            root.close();
        }
    }

    @Test
    void disabledParentCancelsHeldActivationEvenIfReenabledBeforeRelease() {
        var enabled = Ui.newSignal(true);
        int[] count = {0};
        try (var t = new UiTester(()
                                          -> Ui.box().enabled(enabled::get)
                                                     .children(() -> Ui.button("go").onClick(() -> count[0]++)),
                     120, 100)) {
            t.view().mouseClicked(5, 5, 0);
            enabled.set(false);
            enabled.set(true);
            t.view().mouseReleased(5, 5, 0);
            assertEquals(0, count[0]);
            t.key(258, 0, 0);
            t.view().keyPressed(32, 0, 0);
            enabled.set(false);
            enabled.set(true);
            t.view().keyReleased(32, 0, 0);
            assertEquals(0, count[0]);
        }
    }

    @Test
    void unmodifiedScrollKeysUsePointerWhenThereIsNoFocus() {
        top.wxwind.minego.widget.ScrollView[] sc = {null};
        try (var t = new UiTester(() -> {
            sc[0] = Ui.scrollView();
            sc[0].style(S.size(80, 30)).children(() -> Ui.box().style(S.size(50, 150)));
        }, 100, 100)) {
            t.moveTo(15, 12);
            t.key(267, 0, 0);
            assertEquals(15, sc[0].offset());
            t.key(258, 0, 0);
            t.key(264, 0, 2);
            assertEquals(15, sc[0].offset());
            t.key(32, 0, 1);
            assertEquals(0, sc[0].offset());
        }
    }

    @Test
    void cleanupFailureKeepsEffectSubscribed() {
        var source = Ui.newSignal(0);
        var observed = new ArrayList<Integer>();
        try (var t = new UiTester(()
                                          -> Ui.effect(() -> {
            int value = source.get();
            observed.add(value);
            if (value == 0)
                Ui.onCleanup(() -> { throw new IllegalStateException("cleanup"); });
        }),
                     120, 60)) {
            assertThrows(IllegalStateException.class, () -> source.set(1));
            source.set(2);
            assertEquals(List.of(0, 2), observed);
        }
    }
    @Test
    void limitedFlexRedistributesAndRespectsCrossLimit() {
        Node[] cells = new Node[2];
        try (var t = new UiTester(
                     ()
                             -> Ui.row().style(S.size(120, 24), S.align(Align.STRETCH)).children(() -> {
                         cells[0] = Ui.box().style(S.width(Length.FILL), S.maxWidth(30), S.maxHeight(12));
                         cells[1] = Ui.box().style(S.width(Length.fr(2)));
                     }),
                     120, 60)) {
            assertEquals(30, cells[0].bounds().width());
            assertEquals(90, cells[1].bounds().width());
            assertEquals(12, cells[0].bounds().height());
        }
    }
    @Test
    void gridResolvesPercentOnlyOnceAndAlignsWithinCell() {
        Node[] cell = {null};
        try (var t = new UiTester(
                     ()
                             -> Ui.grid().style(S.size(120, 60), S.align(Align.CENTER)).children(() -> {
                         cell[0] = Ui.box().style(S.width(20), S.height(Length.percent(.5f)));
                     }),
                     120, 60)) {
            assertEquals(30, cell[0].bounds().height());
            assertEquals(50, cell[0].bounds().x());
        }
    }

    @Test
    void cleanupWriteCannotRerunAnEffectInTheClosingView() {
        Signal<Integer> value = Ui.newSignal(0);
        var seen = new ArrayList<Integer>();
        var view = top.wxwind.minego.UiView.create(() -> {
            Ui.effect(() -> seen.add(value.get()));
            Ui.onCleanup(() -> value.set(1));
        });
        try {
        } finally {
            view.close();
        }
        assertEquals(1, value.peek());
        assertEquals(List.of(0), seen);
    }
    @Test
    void failedBindingRestoresPreviousValueOnRecovery() {
        var source = Ui.newSignal(0);
        var applied = new ArrayList<Integer>();
        var owner = new Owner(null);
        try {
            new Binding<>(owner, source::get, v -> {
                applied.add(v);
                if (v == 1)
                    throw new IllegalStateException("partial write");
            });
            assertThrows(IllegalStateException.class, () -> source.set(1));
            source.set(0);
            assertEquals(List.of(0, 1, 0), applied);
        } finally {
            owner.close();
        }
    }

    @Test
    void cleanupBeforeRerunUsesOriginalRuntime() {
        var source = Ui.newSignal(0);
        try (var view = new UiTester(() -> Ui.effect(() -> {
            if (source.get() == 0) {
                var runtime = UiRuntime.current();
                Ui.onCleanup(() -> assertSame(runtime, UiRuntime.current()));
            }
        }), 100, 60)) {
            source.set(1);
        }
    }
}
