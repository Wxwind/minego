package top.wxwind.minego.testing;

import java.util.*;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.*;
import top.wxwind.minego.widget.*;
import static org.junit.jupiter.api.Assertions.*;

class ElementApiTest {
    private Node a, b, parent;
    private ScrollView scroll;
    @Test void customPlacementUsesContentCoordinates() {
        try (var t = new UiTester(() -> parent = Ui.box().style(S.padding(3))
                .children(() -> a = Ui.box()).placer(new Node.Placer() {
                    public Size contentSize() { return new Size(60, 20); }
                    public void place(float w, float h) { a.place(w / 2, 1, w / 2, h - 2); }
                }), 120, 60)) {
            assertEquals(new Rect(33, 4, 30, 18), a.layoutBounds());
            assertEquals(new Size(66, 26), parent.measureWithin(100, 100));
        }
    }
    @Test void scrollbarTracksInsetViewport() {
        try (var t = new UiTester(() -> {
            scroll = Ui.scrollView().scrollbars(true).scrollbarInsets(Insets.all(5))
                    .scrollbarStyle(3, 4, -1);
            scroll.style(S.size(100, 60)).children(() -> Ui.box().style(S.size(80, 120)));
        }, 100, 60)) {
            assertEquals(new Rect(92, 5, 3, 25), scroll.scrollbarThumb());
            scroll.scrollTo(60);
            t.frame();
            assertEquals(30, scroll.scrollbarThumb().y());
            scroll.scrollbarAxes(true, false);
            assertEquals(Rect.ZERO, scroll.scrollbarThumb());
        }
    }
    @Test void tooltipDelayAndTruncatedText() {
        try (var t = new UiTester(() -> a = Ui.text("abcdefghij").truncateMiddle()
                .style(S.size(30, 15)).tooltipTruncated(), 100, 60)) {
            assertTrue(a.truncated().peek());
            assertEquals("ab…ij", ((Text)a).displayedText().getString());
            t.moveTo(4, 4);
            assertNull(t.view().tooltip());
            t.advance(java.time.Duration.ofMillis(610));
            assertEquals("abcdefghij", t.view().tooltip().getString());
            a.style(S.size(80, 15));
            t.frame();
            assertFalse(a.truncated().peek());
            assertNull(t.view().tooltip());
        }
    }
    @Test void disabledTooltipAndKeyboardDismissal() {
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.button("A").disabled(true).tooltip(Component.literal("Disabled"));
            Ui.button("B").tooltip(Component.literal("Help"));
        }), 100, 70)) {
            t.moveTo(4, 4);
            t.advance(java.time.Duration.ofMillis(610));
            assertEquals("Disabled", t.view().tooltip().getString());
            t.key(258, 0, 0);
            assertEquals("Help", t.view().tooltip().getString());
            t.key(256, 0, 0);
            assertNull(t.view().tooltip());
        }
    }

    @Test void observeGeometryAndReveal() {
        try (var t = new UiTester(() -> {
            scroll = Ui.scrollView();
            scroll.style(S.size(100, 60)).children(() -> {
                Ui.box().style(S.size(100, 50));
                a = Ui.box().style(S.size(80, 40));
                Ui.box().style(S.size(100, 150));
            });
        }, 120, 100)) {
            var visible = a.inView(Insets.ZERO, .5f);
            assertSame(visible, a.inView(Insets.ZERO, .5f));
            assertFalse(visible.peek());
            assertEquals(10, a.shown().height());
            var size = a.size();
            assertEquals(new Size(80, 40), size.peek());
            a.scrollIntoView(Align.CENTER, false);
            t.frame();
            assertEquals(40, scroll.offset());
            assertTrue(visible.peek());
            a.style(S.size(80, 100));
            a.reveal(new Rect(0, 90, 10, 10));
            t.frame();
            assertEquals(90, scroll.offset());
            assertEquals(100, size.peek().height());
            assertEquals(40, a.shown().y());
        }
    }
    @Test void restoreScrollAndFollowEnd() {
        ScrollState state = new ScrollState();
        state.scrollTo(60);
        Runnable mount = () -> {
            scroll = Ui.scrollView().trackScroll(state);
            scroll.style(S.size(100, 60)).children(() -> a = Ui.box().style(S.size(90, 200)));
        };
        try (var t = new UiTester(mount, 100, 60)) {
            assertEquals(60, scroll.offset());
            assertEquals(140, state.maxY());
            state.scrollTo(30);
            t.frame();
            assertEquals(30, state.y());
        }
        try (var t = new UiTester(mount, 100, 60)) {
            assertEquals(30, scroll.offset());
            scroll.followEnd();
            t.frame();
            a.style(S.size(90, 250));
            t.frame();
            assertEquals(190, state.y());
            state.scrollTo(20);
            a.style(S.size(90, 300));
            t.frame();
            assertEquals(20, state.y());
        }
    }
    @Test void reparentAndHide() {
        var hidden = Ui.newSignal(false);
        try (var t = new UiTester(() -> parent = Ui.column().children(() -> {
            a = Ui.button("A");
            b = Ui.button("B").hidden(hidden::get);
        }), 120, 100)) {
            assertTrue(b.reparentBefore(parent, a));
            assertFalse(a.reparentBefore(b, parent));
            t.frame();
            assertEquals(List.of(b, a), parent.children());
            assertTrue(b.bounds().y() < a.bounds().y());
            t.focus("B");
            assertTrue(t.focused("B"));
            hidden.set(true);
            t.frame();
            assertFalse(b.focused());
            assertFalse(t.hasExactText("B"));
            assertTrue(t.hasExactText("A"));
        }
        assertFalse(b.valid());
    }
    @Test void nativeEditorChangeAndSemantics() {
        var value = Ui.newSignal("");
        var changes = new ArrayList<String>();
        try (var t = new UiTester(() -> a = Ui.textInput(value).label(Component.literal("Field"))
                .description(() -> Component.literal(value.get())).onChange(() -> changes.add(value.peek())),
                160, 60)) {
            t.focus("Field");
            t.type("a");
            assertEquals(List.of("a"), changes);
            value.set("loaded");
            assertEquals("loaded", a.semantics().description().getString());
            assertEquals(1, changes.size());
        }
    }
    @Test void testerPointerButtonsAndDrag() {
        var log = new ArrayList<String>();
        try (var t = new UiTester(() -> a = Ui.button("A").selected(true)
                .onPointer(e -> log.add(e.kind().name() + e.button())), 140, 60)) {
            assertTrue(t.checked("A"));
            t.hover("A");
            assertTrue(a.hovered());
            t.rightClick("A");
            t.drag(4, 4, 130, 40);
            t.pressButton(4, 4, 0);
            assertTrue(a.pressed());
            t.releaseButton(4, 4, 0);
            assertFalse(a.pressed());
            assertEquals(List.of("PRESS1", "RELEASE1", "PRESS0", "MOVE0", "RELEASE0", "PRESS0", "RELEASE0"), log);
        }
    }
}
