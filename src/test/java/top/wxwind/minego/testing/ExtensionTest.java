package top.wxwind.minego.testing;

import java.util.*;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.*;
import static org.junit.jupiter.api.Assertions.*;

class ExtensionTest {
    private Node a, b, panel;
    private final List<String> log = new ArrayList<>();
    @Test void preservedSpacesAffectLabelWidth() {
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            a = Ui.text("a  ");
            b = Ui.text("a  ").preserveSpaces();
        }), 100, 60)) {
            assertEquals(6, a.bounds().width());
            assertEquals(18, b.bounds().width());
        }
    }
    @Test void simultaneousModalCloseRestoresOriginalFocus() {
        var first = Ui.newSignal(false);
        var second = Ui.newSignal(false);
        try (var t = new UiTester(() -> {
            a = Ui.button("Original").autoFocus();
            Ui.box().modal().hidden(() -> !first.get()).children(() -> Ui.button("First"));
            Ui.box().modal().hidden(() -> !second.get()).children(() -> Ui.button("Second"));
        }, 110, 80)) {
            first.set(true);
            t.frame();
            assertTrue(t.focused("First"));
            second.set(true);
            t.frame();
            assertTrue(t.focused("Second"));
            first.set(false);
            second.set(false);
            t.frame();
            assertTrue(a.focused());
        }
    }
    @Test void animatedScrollCanBeInterruptedByThumbAndWheel() {
        var state = new top.wxwind.minego.widget.ScrollState();
        var linear = top.wxwind.minego.motion.Animation.curve(160,
                top.wxwind.minego.motion.Easings.LINEAR);
        try (var t = new UiTester(() -> Ui.scrollView().trackScroll(state).scrollbar(true)
                .style(S.size(100, 60)).children(() -> Ui.box().style(S.size(100, 180)).onClick(() -> fail())),
                100, 60)) {
            state.scrollTo(120, linear);
            t.advance(java.time.Duration.ofMillis(80));
            assertTrue(state.scrolling());
            assertEquals(120, state.target());
            assertEquals(60, state.y(), .1f);
            t.drag(99, 25, 99, 45);
            assertEquals(120, state.y(), .1f);
            assertFalse(state.scrolling());
            state.scrollTo(0, linear);
            t.frame();
            t.scroll(5, 5, 0, 1);
            float stopped = state.y();
            t.settle();
            assertFalse(state.scrolling());
            assertEquals(stopped, state.y());
        }
    }
    @Test void narrationReportsErrorsBeforeDescriptions() {
        var error = Ui.newSignal(net.minecraft.network.chat.Component.literal("Bad value"));
        try (var t = new UiTester(() -> {
            a = Ui.button("Field").autoFocus().key("field")
                    .description(net.minecraft.network.chat.Component.literal("Details"))
                    .error(error::get).expanded(true).busy(true).current(Node.Current.PAGE);
            b = Ui.text("Required");
        }, 120, 90)) {
            assertSame(a, t.findKey("field").orElseThrow());
            assertTrue(a.invalid());
            assertTrue(t.view().narration().getString().contains("Bad value. Details"));
            error.set(net.minecraft.network.chat.Component.empty());
            assertFalse(a.invalid());
            a.invalid(true).errorMessage(b);
            assertTrue(t.view().narration().getString().contains("Required"));
            assertThrows(IllegalArgumentException.class, () -> b.key("field"));
        }
    }
    @Test void groupLookAndBidiBaseline() {
        try (var t = new UiTester(() -> panel = Ui.row().style(S.size(100, 30), S.align(Align.BASELINE))
                .direction(Node.Direction.RTL).group().children(() -> {
                    a = Ui.box().style(S.size(20, 16), S.background(1)).baseline(12).groupHover(S.background(2));
                    b = Ui.box().style(S.size(20, 8)).baseline(6);
                }), 100, 40)) {
            assertEquals(80, a.bounds().x());
            assertEquals(60, b.bounds().x());
            assertEquals(a.bounds().y() + 12, b.bounds().y() + 6);
            t.moveTo(5, 5);
            assertEquals(2, a.style().background());
            t.moveTo(5, 36);
            assertEquals(1, a.style().background());
        }
    }
    @Test void snapWheelAndProximity() {
        var scroll = new top.wxwind.minego.widget.ScrollView[1];
        try (var t = new UiTester(() -> {
            scroll[0] = Ui.scrollView().scrollSnap(top.wxwind.minego.widget.ScrollView.Snap.MANDATORY);
            scroll[0].style(S.size(70, 60)).children(() -> {
                for (int i = 0; i < 5; i++) Ui.box().style(S.size(70, 60)).snapAlign(Align.START);
            });
        }, 70, 60)) {
            t.scroll(4, 4, 0, -1);
            assertEquals(60, scroll[0].offset());
            scroll[0].scrollSnap(top.wxwind.minego.widget.ScrollView.Snap.PROXIMITY);
            t.frame();
            scroll[0].scrollTo(90);
            assertEquals(90, scroll[0].offset());
            scroll[0].scrollTo(110);
            assertEquals(120, scroll[0].offset());
        }
    }
    @Test void refusedDropDoesNotFallThrough() {
        try (var t = new UiTester(() -> Ui.row().children(() -> {
            Ui.box().style(S.size(30, 30)).drag("item").onDragMissed(p -> log.add("miss"));
            Ui.box().onDrop(String.class, (v, p) -> fail()).children(() -> Ui.box().style(S.size(30, 30))
                    .onDrop(String.class, (v, p) -> log.add(v))
                    .onDropOperation(String.class, (v, m) -> m == 2
                            ? top.wxwind.minego.node.DragDrop.Operation.COPY
                            : top.wxwind.minego.node.DragDrop.Operation.NONE));
        }), 80, 50)) {
            t.drag(4, 4, 35, 4);
            t.holdModifiers(2);
            t.drag(4, 4, 35, 4);
            assertEquals(List.of("miss", "item"), log);
        }
    }
    @Test void selectionTracksRowsAndExclusions() {
        try (var t = new UiTester(() -> panel = Ui.column().selectable().children(() -> {
            a = Ui.text("Alpha").highlightText("A");
            Ui.text("Skip").unselectable();
            b = Ui.text("Bravo");
        }), 120, 80)) {
            assertEquals(2, ((top.wxwind.minego.widget.Text)a).matches().size());
            t.pressButton(6, 3, 0);
            assertTrue(panel.selecting());
            t.releaseButton(18, 21, 0);
            assertFalse(panel.selecting());
            assertEquals(List.of("lpha", "Bra"), panel.selectedTexts().stream().map(p -> p.text()).toList());
            t.key(65, 0, 2);
            assertEquals("Alpha", panel.selectedTexts().getFirst().text());
            t.clickAt(80, 40);
            assertTrue(panel.selectedTexts().isEmpty());
        }
    }
    @Test void contextMenuAndFocusReturn() {
        try (var t = new UiTester(() -> Ui.button("Main").autoFocus().onMenuPress(p -> log.add("right"))
                .contextMenu(menu -> {
                    menu.item("Hidden action", () -> fail()).disabled(true);
                    menu.item("Check", () -> log.add("check")).keepOpen();
                    menu.item("Apply", () -> log.add("apply"));
                }), 180, 140)) {
            t.rightClick("Main");
            assertTrue(t.focused("Check"));
            t.key(257, 0, 0);
            assertTrue(t.hasExactText("Apply"));
            t.key(264, 0, 0);
            t.key(257, 0, 0);
            assertEquals(List.of("right", "check", "apply"), log);
            assertFalse(t.hasExactText("Apply"));
            assertTrue(t.focused("Main"));
            t.key(299, 0, 1);
            assertTrue(t.hasExactText("Apply"));
            t.key(256, 0, 0);
            assertTrue(t.focused("Main"));
            assertEquals(3, log.size());
        }
    }
    @Test void menuButtonAndOutsideClick() {
        try (var t = new UiTester(() -> Ui.button("More").popoverMenuButton(m ->
                m.item("Action", () -> log.add("ok"))), 200, 140)) {
            t.click("More");
            t.click("Action");
            t.click("More");
            t.clickAt(180, 130);
            assertFalse(t.hasExactText("Action"));
            assertEquals(List.of("ok"), log);
        }
    }
    @Test void modalTrapsTabAndStopsBackgroundInput() {
        var shown = Ui.newSignal(false);
        try (var t = new UiTester(() -> {
            a = Ui.button("Main").autoFocus().onClick(() -> shown.set(true));
            panel = Ui.column().modal().hidden(() -> !shown.get())
                    .overlayShortcut(0, 256, () -> shown.set(false)).children(() -> {
                        Ui.button("One");
                        Ui.button("Two");
                    });
        }, 200, 140)) {
            t.click("Main");
            assertTrue(t.focused("One"));
            t.key(258, 0, 1);
            assertTrue(t.focused("Two"));
            a.focus();
            assertFalse(a.focused());
            t.key(256, 0, 0);
            assertTrue(a.focused());
        }
    }
}
