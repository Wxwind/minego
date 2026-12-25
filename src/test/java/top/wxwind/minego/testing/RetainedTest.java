package top.wxwind.minego.testing;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.widget.ScrollView;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RetainedTest {
    private static final Animation LINEAR = Animation.curve(64, Easings.LINEAR);

    @Test
    void keyedRowsRollbackAndRevive() {
        var ids = new Signal<>(List.of(1));
        var disposed = new ArrayList<Integer>();
        var built = new ArrayList<Integer>();
        var motion = Transition.builder().animation(LINEAR).opacity().build();
        try (var t = new UiTester(() -> Ui.forEachStrict(ids::get, i -> i, i -> {
            built.add(i);
            Ui.onCleanup(() -> disposed.add(i));
            Ui.text(i.toString()).style(S.exit(S.opacity(0)), S.animate(motion));
            if (i == 3)
                throw new IllegalArgumentException();
        }), 120, 100)) {
            assertThrows(IllegalStateException.class, () -> ids.set(List.of(2, 2)));
            assertEquals(List.of(1), built);
            assertThrows(IllegalArgumentException.class, () -> ids.set(List.of(2, 3)));
            assertEquals(List.of("1"), t.texts());
            assertEquals(List.of(3, 2), disposed);
            ids.set(List.of());
            t.frame();
            assertTrue(t.animating());
            ids.set(List.of(1));
            t.settle();
            assertEquals(List.of(1, 2, 3), built);
            assertEquals(List.of("1"), t.texts());
            ids.set(List.of());
            t.settle();
            assertEquals(List.of(3, 2, 1), disposed);
        }
    }

    @Test
    void failedBranchKeepsLastSuccessfulView() {
        var show = new Signal<>(true);
        try (var t = new UiTester(() -> Ui.show(show::get, () -> Ui.text("ready"), () -> {
            Ui.text("partial");
            throw new IllegalStateException();
        }), 100, 100)) {
            assertThrows(IllegalStateException.class, () -> show.set(false));
            assertEquals(List.of("ready"), t.texts());
            show.set(true);
            assertEquals(List.of("ready"), t.texts());
        }
    }

    @Test
    void scrollingFocusCaptureAndHiddenAncestors() {
        ScrollView[] scroll = {null};
        var hidden = new Signal<>(false);
        int[] clicks = {0};
        try (var t = new UiTester(() -> {
            scroll[0] = Ui.scrollView().scrollbar(true);
            scroll[0].style(S.size(90, 24)).children(() -> {
                Ui.box().visible(() -> !hidden.get()).children(() -> Ui.button("one").onClick(() -> clicks[0]++));
                Ui.box().style(S.size(60, 50));
                Ui.button("two").onClick(() -> clicks[0]++);
            });
        }, 100, 120)) {
            assertThrows(IllegalStateException.class, () -> t.click("two"));
            t.key(258, 0, 0);
            t.key(258, 0, 0);
            assertEquals(scroll[0].maxOffset(), scroll[0].offset());
            t.key(268, 0, 0);
            assertEquals(0, scroll[0].offset());
            t.key(267, 0, 0);
            assertEquals(12, scroll[0].offset()); // retain half of a short viewport
            t.key(258, 0, 1);
            assertEquals(0, scroll[0].offset());
            t.view().keyReleased(32, 0, 0);
            assertEquals(0, clicks[0]);
            t.key(32, 0, 0);
            assertEquals(1, clicks[0]);
            t.view().mouseClicked(4, 4, 0);
            t.view().mouseDragged(4, 40, 0, 0, 36);
            t.view().mouseReleased(4, 40, 0);
            assertEquals(1, clicks[0]);
            t.view().keyPressed(32, 0, 0);
            hidden.set(true);
            t.view().keyReleased(32, 0, 0);
            assertEquals(1, clicks[0]);
            t.key(258, 0, 0);
            t.key(257, 0, 0);
            assertEquals(2, clicks[0]);
        }
    }

    @Test
    void fractionsHiddenCellsAndTransformHit() {
        int[] clicks = {0};
        try (var t = new UiTester(()
                                          -> Ui.column().style(S.width(100)).children(() -> {
            Ui.row().style(S.width(Length.FILL), S.gap(10)).children(() -> {
                Ui.text("a").style(S.width(Length.fr(.25f)));
                Ui.text("b").style(S.width(Length.fr(.5f)));
            });
            Ui.grid().style(S.columns(2), S.gap(4)).children(() -> {
                Ui.text("gone").visible(() -> false);
                Ui.text("c");
                Ui.text("d");
            });
            Ui.button("rotated").style(S.size(40, 10), S.x(40), S.y(30), S.rotate(90)).onClick(() -> clicks[0]++);
        }),
                     100, 100)) {
            assertEquals(30, t.find("a").orElseThrow().width());
            assertEquals(60, t.find("b").orElseThrow().width());
            assertEquals(52, t.find("d").orElseThrow().x());
            t.click("rotated");
            assertEquals(1, clicks[0]);
            t.clickAt(43, 52);
            assertEquals(1, clicks[0]);
        }
    }

    @Test
    void sharedBoundsOpacityAndRadiusSettle() {
        Node[] node = {null};
        var large = new Signal<>(false);
        var motion =
                Transition.builder().animation(LINEAR).position().size().opacity().radius().match("photo").build();
        try (var t = new UiTester(
                     ()
                             -> Ui.dynamicOn(large::get,
                                     b
                                     -> node[0] = Ui.box().style(S.x(b ? 60 : 10), S.size(b ? 80 : 20, b ? 40 : 10),
                                                S.opacity(b ? 1 : .5f), S.radius(b ? 8 : 2), S.animate(motion))),
                     160, 100)) {
            large.set(true);
            t.frame();
            assertTrue(t.animating());
            assertEquals(20, node[0].screenBounds().width());
            assertEquals(10, node[0].screenBounds().x());
            t.frame();
            assertEquals(35, node[0].screenBounds().width());
            assertEquals(3.5f, node[0].style().radius());
            assertEquals(.625f, node[0].style().opacity());
            t.settle();
            assertEquals(80, node[0].screenBounds().width());
            assertFalse(t.animating());
        }
    }
    @Test
    void enterFlipAndReducedMotion() {
        for (var mode : MotionPreference.values()) {
            var gap = new Signal<>(0);
            Node[] box = {null};
            try (var t = new UiTester(() -> {
                Ui.motionPreference(mode);
                Ui.row().children(() -> {
                    Ui.box().style(() -> S.of(S.size(gap.get(), 10)));
                    box[0] = Ui.box().style(S.size(20, 10), S.enter(S.y(8)),
                            S.animate(Transition.builder().pose().position().animation(LINEAR).build()));
                    assertEquals(mode == MotionPreference.FULL ? 8 : 0, box[0].screenBounds().y());
                });
            }, 100, 50)) {
                // MyGo Tester draws its first frame 16 ms into this 64 ms linear transition.
                assertEquals(mode == MotionPreference.FULL ? 6 : 0, box[0].screenBounds().y());
                t.settle();
                gap.set(22);
                t.frame();
                assertEquals(mode == MotionPreference.FULL ? 0 : 22, box[0].screenBounds().x());
                t.settle();
                assertEquals(22, box[0].screenBounds().x());
            }
        }
    }

    @Test
    void trackedDynamicCleanupBelongsToTheCommittedBranch() {
        var key = new Signal<>(1);
        var disposed = new ArrayList<Integer>();
        try (var t = new UiTester(()
                                          -> Ui.dynamic(() -> {
            int id = key.get();
            Ui.onCleanup(() -> disposed.add(id));
            Ui.text("" + id);
            if (id == 2)
                throw new IllegalStateException();
        }),
                     100, 100)) {
            assertThrows(IllegalStateException.class, () -> key.set(2));
            assertEquals(List.of(2), disposed);
            assertTrue(t.hasExactText("1"));
            key.set(3);
            assertEquals(List.of(2, 1), disposed);
        }
        assertEquals(List.of(2, 1, 3), disposed);
    }

    @Test
    void scrollWithStaticContentIsKeyboardReachable() {
        ScrollView[] scroll = {null};
        try (var t = new UiTester(() -> {
            scroll[0] = Ui.scrollView();
            scroll[0].style(S.size(100, 30)).children(() -> Ui.box().style(S.size(80, 120)));
        }, 100, 100)) {
            t.key(258, 0, 0);
            t.key(269, 0, 0);
            assertEquals(90, scroll[0].offset());
            t.key(265, 0, 0);
            assertEquals(72, scroll[0].offset());
        }
    }
}
