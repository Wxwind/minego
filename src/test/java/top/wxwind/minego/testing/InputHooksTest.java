package top.wxwind.minego.testing;

import java.util.*;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.S;
import static org.junit.jupiter.api.Assertions.*;

class InputHooksTest {
    private final List<String> log = new ArrayList<>();
    private Node a, b, panel;
    @Test void scrubUsesModifiersAndSuppressesClick() {
        var number = Ui.newSignal(1.0);
        try (var t = new UiTester(() -> Ui.box().style(S.size(120, 40)).scrub(number, 0, 100, .1)
                .onChange(() -> log.add("changed")).onClick(() -> log.add("clicked")), 120, 40)) {
            t.holdModifiers(1);
            t.drag(4, 4, 8, 4);
            assertEquals(3.0, number.peek());
            t.holdModifiers(4);
            t.drag(4, 4, 24, 4);
            assertEquals(3.1, number.peek());
            assertEquals(List.of("changed", "changed"), log);
        }
    }
    @Test void draggableUpdatesHitTesting() {
        var p = Ui.newSignal(new top.wxwind.minego.layout.Point(0, 0));
        try (var t = new UiTester(() -> a = Ui.box().style(S.size(20, 20)).draggable(p), 140, 70)) {
            t.drag(4, 4, 54, 4);
            assertEquals(50, p.peek().x());
            assertSame(a, t.view().root().hit(54, 4));
            assertNull(t.view().root().hit(4, 4));
        }
    }
    @Test void focusBindingAndToolbar() {
        var key = Ui.newSignal("a");
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            a = Ui.button("A").focusBind(key, "a");
            b = Ui.button("B").focusBind(key, "b");
            Ui.button("Tool").keepFocus().onClick(() -> log.add("click"));
        }), 140, 100)) {
            assertTrue(a.focused());
            assertNotEquals(a.id(), b.id());
            t.key(258, 0, 0);
            assertEquals("b", key.peek());
            assertTrue(b.focusVisible());
            t.click("Tool");
            assertTrue(b.focused());
            assertFalse(b.focusVisible());
            key.set("a");
            assertTrue(a.focused());
            key.set(null);
            assertFalse(a.focused());
        }
    }
    private void dragRow() {
        Ui.row().children(() -> {
            Ui.box().style(S.size(40, 40)).dragFrom(() -> "item").dragStartDistance(8)
                    .onDragging(v -> log.add("drag " + v)).onDragMissed(p -> log.add("miss"))
                    .onClick(() -> log.add("click"));
            Ui.box().style(S.size(40, 40)).onDrop(Number.class, (n, p) -> fail())
                    .onDragOver(String.class, (s, over) -> log.add("over " + over))
                    .onDragMove(String.class, (s, p) -> log.add("move"))
                    .onDrop(String.class, (s, p) -> log.add(s + " " + p.x()));
        });
    }
    @Test void typedDragSuppressesClickAndUsesWindowCoordinates() {
        try (var t = new UiTester(this::dragRow, 140, 70)) {
            t.drag(5, 5, 10, 5);
            t.drag(5, 5, 60, 5);
            assertEquals(List.of("click", "drag true", "over true", "move", "over false", "drag false",
                    "item 60.0"), log);
        }
    }
    @Test void dragMissAndEscape() {
        try (var t = new UiTester(this::dragRow, 140, 70)) {
            t.drag(5, 5, 100, 5);
            t.pressButton(5, 5, 0);
            t.view().mouseDragged(100, 5, 0, 95, 0);
            t.key(256, 0, 0);
            t.releaseButton(100, 5, 0);
            assertEquals(List.of("drag true", "drag false", "miss", "drag true", "drag false"), log);
        }
    }
    @Test void oneTabStopAndRememberedGroupMember() {
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.row().focusGroup(Node.Orientation.HORIZONTAL).children(() -> {
                Ui.button("A");
                Ui.button("B");
            });
            Ui.button("C");
        }), 140, 90)) {
            t.key(258, 0, 0);
            assertTrue(t.focused("A"));
            t.key(263, 0, 0);
            assertTrue(t.focused("B"));
            t.key(258, 0, 0);
            assertTrue(t.focused("C"));
            t.key(258, 0, 1);
            assertTrue(t.focused("B"));
            t.key(268, 0, 0);
            assertTrue(t.focused("A"));
        }
    }

    @Test void pointerCaptureAndComposition() {
        try (var t = new UiTester(() -> Ui.box().style(S.size(40, 30))
                .onPointer(e -> log.add("old " + e.kind()))
                .onPointer(e -> log.add("new " + e.kind()))
                .onPress(v -> log.add("press " + v)).onClick(() -> log.add("click")), 120, 80)) {
            assertTrue(t.view().mouseClicked(4, 4, 0));
            assertTrue(t.view().mouseDragged(70, 4, 0, 66, 0));
            assertTrue(t.view().mouseReleased(70, 4, 0));
            assertEquals(List.of("new PRESS", "old PRESS", "press true", "new MOVE", "old MOVE",
                    "new RELEASE", "old RELEASE", "press false"), log);
        }
    }
    @Test void ignoreCancelsCaptureOnce() {
        var ignored = Ui.newSignal(false);
        try (var t = new UiTester(() -> Ui.button("X").ignoreInput(ignored::get)
                .onPointer(e -> log.add(e.kind().name())).onPress(v -> log.add(v.toString()))
                .onClick(() -> log.add("click")), 100, 50)) {
            t.view().mouseClicked(5, 5, 0);
            ignored.set(true);
            assertFalse(t.view().mouseReleased(5, 5, 0));
            assertEquals(List.of("PRESS", "true", "CANCEL", "false"), log);
        }
    }
    @Test void spaceReleaseCommitsBeforeClick() {
        var off = Ui.newSignal(false);
        try (var t = new UiTester(() -> Ui.button("X").autoFocus().disabled(off::get)
                .onPress(v -> { log.add(v.toString()); off.set(!v); })
                .onClick(() -> log.add("click")), 100, 50)) {
            t.view().keyPressed(32, 0, 0);
            t.view().keyPressed(32, 0, 0);
            t.view().keyReleased(32, 0, 0);
            assertEquals(List.of("true", "false"), log);
        }
    }
    @Test void focusGroupLeaveAndTabStops() {
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            panel = Ui.column().onFocusLeave(() -> log.add("left")).children(() -> {
                a = Ui.button("A").autoFocus().tabStop(false).onFocus(v -> log.add("A " + v));
                b = Ui.button("B");
            });
            Ui.button("C");
        }), 120, 120)) {
            assertTrue(panel.focusWithin());
            b.focus();
            assertTrue(b.focused());
            t.key(258, 0, 0);
            assertFalse(panel.focusWithin());
            assertEquals(List.of("A true", "A false", "left"), log);
            t.key(258, 0, 0);
            assertTrue(b.focused());
        }
    }
    @Test void observeBeforeBubbleAndShortcut() {
        try (var t = new UiTester(() -> Ui.box().observeInput(e -> log.add("outer " + e.kind()))
                .onShortcut(2, 65, () -> log.add("shortcut")).onKeyUp(e -> log.add("up"))
                .children(() -> Ui.button("X").autoFocus().observeInput(e -> log.add("inner " + e.kind()))
                        .onKey(e -> { log.add("first"); return false; })
                        .onKey(e -> { log.add("second"); return false; })), 120, 80)) {
            t.key(65, 0, 2);
            assertEquals(List.of("outer KEY_DOWN", "inner KEY_DOWN", "second", "first", "shortcut",
                    "outer KEY_UP", "inner KEY_UP", "up"), log);
        }
    }
    @Test void insideAndOutsideSeeNewFocus() {
        try (var t = new UiTester(() -> a = Ui.box().style(S.size(40, 30))
                .onPressInside(() -> log.add("in " + a.focusWithin()))
                .onPressOutside(() -> log.add("out " + a.focusWithin()))
                .children(() -> Ui.button("X")), 120, 80)) {
            t.clickAt(5, 5);
            t.clickAt(90, 50);
            assertEquals(List.of("in true", "out false"), log);
        }
    }
    @Test void hoverAndLocalCoordinates() {
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.box().style(S.size(60, 20));
            a = Ui.box().style(S.size(60, 30)).onHover(v -> log.add(v.toString()))
                    .onPointerMove((x, y) -> log.add(x + "/" + y));
        }), 100, 90)) {
            t.moveTo(4, 25);
            assertEquals(25, a.localToWindow(4, 5).y());
            t.moveTo(4, 60);
            assertEquals(List.of("true", "4.0/5.0", "false"), log);
        }
    }
    @Test void passThroughAndHitTest() {
        try (var t = new UiTester(() -> {
            Ui.box().style(S.size(60, 30)).onClick(() -> log.add("back"));
            a = Ui.box().style(S.size(60, 30)).hitTest((x, y, r) -> x < r.x() + 20)
                    .onClick(() -> log.add("front"));
        }, 120, 80)) {
            t.clickAt(5, 5);
            t.clickAt(40, 5);
            a.passThrough(true);
            t.clickAt(5, 5);
            assertEquals(List.of("front", "back", "back"), log);
        }
    }
    @Test void wheelBubblesInLogicalPixels() {
        try (var t = new UiTester(() -> Ui.box().style(S.size(90, 70))
                .onScroll(e -> log.add("outer " + e.dy()))
                .children(() -> Ui.box().style(S.size(40, 30))
                        .onScroll(e -> { log.add("inner"); return false; })), 120, 80)) {
            t.scroll(4, 4, 0, -1);
            assertEquals(List.of("inner", "outer 18.0"), log);
        }
    }
    @Test void onlyUserChangesNotify() {
        var value = Ui.newSignal(false);
        try (var t = new UiTester(() -> Ui.checkbox(value, "X").autoFocus()
                .onChange(() -> log.add("first " + value.peek())).onChange(() -> log.add("second")), 120, 80)) {
            value.set(true);
            t.key(32, 0, 0);
            assertEquals(List.of("first false", "second"), log);
        }
    }
}
