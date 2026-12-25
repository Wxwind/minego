package top.wxwind.minego.testing;

import java.util.*;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.Rect;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.style.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.runtime.*;
import static org.junit.jupiter.api.Assertions.*;

class AuditRegressionTest {
    @Test
    void pulledMemoNotifiesOnlyOnceAndCutsOffEqualResults() {
        var root = new Owner(null);
        try {
            var src = Ui.newSignal(0);
            var twice = new Memo<Integer>(root, () -> src.get() * 2, null);
            var chain = new Memo<Integer>(root, () -> twice.get() + 1, null);
            List<Integer> seen = new ArrayList<>();
            new Effect(root, () -> seen.add(chain.get()));
            Scheduler.current().batch(() -> {
                src.set(1);
                assertEquals(3, chain.peek());
                assertEquals(2, twice.get());
                assertEquals(List.of(1), seen);
            });
            assertEquals(List.of(1, 3), seen);
        } finally {
            root.close();
        }
    }

    @Test
    void selectorPrecedesReadersAndHandlesSurviveUnsubscribe() {
        var root = new Owner(null);
        try {
            var src = Ui.newSignal(0);
            var sel = new Selector<Integer>(new Owner(root), src);
            List<String> seen = new ArrayList<>();
            new Effect(root, () -> seen.add(src.get() + ":" + sel.is(1).get()));
            src.set(1);
            assertEquals(List.of("0:false", "1:true"), seen);
            var held = sel.is(2);
            var temp = new Owner(root);
            try {
                new Effect(temp, held::get);
            } finally {
                temp.close();
            }
            src.set(2);
            assertTrue(held.get());
            for (int i = 0; i < 1000; i++) sel.is(i).peek();
            assertEquals(1, sel.retainedKeys());
        } finally {
            root.close();
        }
    }

    @Test
    void watchUsesWindowAndReleasesEachRun() {
        var n = Ui.newSignal(0);
        var clean = new ArrayList<Integer>();
        try (var t = new UiTester(() -> {
            Ui.watch(() -> n.get() / 2, (v, old) -> Ui.onCleanup(() -> clean.add(v)));
            Ui.button("advance").onClick(() -> n.set(4));
        }, 120, 60)) {
            n.set(1);
            n.set(2);
            t.click("advance");
            assertEquals(List.of(0, 1), clean);
        }
        assertEquals(List.of(0, 1, 2), clean);
    }

    @Test
    void effectSchedulesOnItsOwnClock() {
        var flag = Ui.newSignal(false);
        int[] runs = {0};
        try (var t = new UiTester(()
                                          -> Ui.effect(() -> {
            if (flag.get())
                Ui.onFrame(f -> {
                    runs[0]++;
                    return false;
                });
        }),
                     100, 60)) {
            flag.set(true);
            t.frame();
            assertEquals(1, runs[0]);
            assertFalse(t.animating());
        }
    }

    @Test
    void reparentPreservesSubscriptionsAndRejectsBranchEscape() {
        var name = Ui.newSignal("before");
        Node[] nodes = new Node[4];
        try (var t = new UiTester(() -> {
            nodes[0] = Ui.box().children(() -> nodes[1] = Ui.text(() -> Component.literal(name.get())));
            nodes[2] = Ui.box();
            Ui.show(() -> true, () -> nodes[3] = Ui.box());
        }, 120, 60)) {
            nodes[1].reparentTo(nodes[2]);
            nodes[0].close();
            name.set("after");
            t.frame();
            assertTrue(t.hasExactText("after"));
            assertFalse(nodes[1].owner().closed());
            assertThrows(IllegalArgumentException.class, () -> nodes[3].reparentTo(nodes[2]));
            assertThrows(IllegalStateException.class, () -> nodes[1].reparentTo(nodes[0]));
            assertSame(nodes[2], nodes[1].parent());
        }
    }

    @Test
    void scrollAxisRelativeHeightsUseContent() {
        try (var t = new UiTester(()
                                          -> Ui.scrollView().style(S.size(100, 60)).children(() -> {
            Ui.text("half").style(S.height(Length.percent(.5f)));
            Ui.text("fill").style(S.height(Length.FILL));
            Ui.button("next");
        }),
                     100, 100)) {
            assertEquals(9, t.find("half").orElseThrow().height());
            assertEquals(18, t.find("next").orElseThrow().y());
            t.click("next");
        }
    }

    @Test
    void blurPrecedesCleanupAndExitRetainsParentPose() {
        var visible = Ui.newSignal(true);
        var order = new ArrayList<String>();
        Node[] exiting = {null};
        try (var t = new UiTester(
                     ()
                             -> Ui.box().style(S.size(100, 100), S.x(80), S.y(40), S.scale(.5f))
                                        .children(
                                                ()
                                                        -> Ui.show(visible::get,
                                                                () -> {
                                                                    Ui.onCleanup(() -> order.add("cleanup"));
                                                                    exiting[0] =
                                                                            new Node() {
                                                                                @Override
                                                                                protected void onFocus(
                                                                                        boolean yes) {
                                                                                    if (!yes)
                                                                                        order.add("blur");
                                                                                }
                                                                            }
                                                                                    .style(S.size(50, 24),
                                                                                            S.exit(S.opacity(0)),
                                                                                            S.animate(
                                                                                                    Transition
                                                                                                            .builder()
                                                                                                            .opacity()
                                                                                                            .build()))
                                                                                    .focusable(true);
                                                                })),
                     400, 250)) {
            t.key(258, 0, 0);
            Rect before = exiting[0].screenBounds();
            visible.set(false);
            t.frame();
            assertEquals(List.of("blur", "cleanup"), order);
            assertEquals(before, exiting[0].screenBounds());
            t.settle();
            assertTrue(exiting[0].disposed());
        }
    }

    @Test
    void failingChildDoesNotStrandOtherResources() {
        int[] runs = {0};
        var source = Ui.newSignal(0);
        var t = new UiTester(() -> {
            Ui.box().owner().cleanup(() -> { throw new IllegalStateException("cleanup"); });
            Ui.box().children(() -> Ui.effect(() -> {
                source.get();
                runs[0]++;
            }));
        }, 120, 60);
        assertThrows(IllegalStateException.class, t::close);
        source.set(1);
        assertEquals(1, runs[0]);
        t.close();
    }
}
