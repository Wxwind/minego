package top.wxwind.minego.testing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.widget.*;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.style.*;

class ControlsTest {
    @Test void areaAndValidation() {
        var text = Ui.newSignal("");
        int[] sent = {0};
        try (var t = new UiTester(() -> Ui.form(() -> {
            Ui.field("Notes", () -> Ui.textArea(text).invalid(() -> text.get().isEmpty()));
            Ui.field("Name", () -> Ui.textInput(Ui.newSignal("")));
        }).onSubmit(() -> sent[0]++),260,180)) {
            t.focus("Name");
            t.key(257,0,0);
            assertTrue(t.focused("Notes"));
            t.type("hi");
            t.key(257,0,0);
            t.type("ab");
            t.key(259,0,0);
            assertEquals("hi\na",text.peek());
            assertEquals(0,sent[0]);
            t.focus("Name");
            t.key(257,0,0);
            assertEquals(1,sent[0]);
        }
    }
    @Test void preciseStepping() {
        var n = Ui.newSignal("0.1");
        try (var t = new UiTester(() -> Ui.decimalInput(n,"0","0.3","0.1"),200,80)) {
            t.click("+");
            assertEquals("0.2",n.peek());
            t.click("+");
            assertEquals("0.3",n.peek());
            n.set("0.1");
            t.frame();
            t.click("−");
            assertEquals("0.0",n.peek());
        }
    }
    @Test void emptyDecimalAndInvalidAppValue() {
        var n = Ui.newSignal("");
        try (var t = new UiTester(() -> Ui.decimalInput(n,"","","0.01").input().key("amount"),200,80)) {
            t.click("+");
            assertEquals("0.01",n.peek());
            n.set("2.345");
            t.frame();
            assertTrue(t.findKey("amount").orElseThrow().invalid());
            assertEquals("2.345",n.peek());
        }
    }
    @Test void layerStaysAboveLaterContentAndTracksTheme() {
        var theme = Ui.newSignal(Theme.light());
        int[] hits = {0};
        try (var t = new UiTester(() -> {
            Ui.themed(theme::get).children(() -> Ui.overlay(() ->
                    Ui.button("upper").onClick(() -> hits[0]++).key("upper")));
            Ui.button("lower").onClick(() -> hits[0]--);
        },160,100)) {
            theme.set(Theme.dark());
            t.frame();
            assertEquals(Theme.dark(),t.findKey("upper").orElseThrow().theme());
            t.click("upper");
            assertEquals(1,hits[0]);
        }
    }
    @Test void keyboardEntersAtSelectedChoice() {
        var current = Ui.newSignal("b");
        var stars = Ui.newSignal(3);
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.radioGroup(() -> {
                Ui.radio(current,"a","A");
                Ui.radio(current,"b","B");
            });
            Ui.rating(stars,5);
        }),240,140)) {
            t.key(258,0,0);
            assertTrue(t.focused("B"));
            t.key(265,0,0);
            assertEquals("a",current.peek());
            t.key(258,0,0);
            assertTrue(t.focused("3 / 5"));
            t.key(262,0,0);
            assertEquals(4,stars.peek());
        }
    }
    @Test void tokens() {
        var list = Ui.newSignal(List.<String>of());
        try (var t = new UiTester(() -> Ui.tokenField(list,() -> List.of("oak","elm")).input()
                .label(Component.literal("Token")),220,180)) {
            t.focus("Token");
            t.type("oa");
            t.key(264,0,0);
            t.key(257,0,0);
            assertEquals(List.of("oak"),list.peek());
            t.click("oak ×");
            assertTrue(list.peek().isEmpty());
        }
    }
    @Test void tableSortAndExpansion() {
        var open = Ui.newSignal(Set.<String>of());
        try (var t = new UiTester(() -> Ui.outlineTable(() -> List.of("b","a"),s -> s,
                s -> s.equals("b") ? List.of("c") : List.of(),open,
                List.of(DataViews.Column.text("Name",120,s -> s))),240,180)) {
            assertTrue(t.find("b").orElseThrow().y() < t.find("a").orElseThrow().y());
            t.click("Name");
            assertTrue(t.find("a").orElseThrow().y() < t.find("b").orElseThrow().y());
            t.click("+");
            assertTrue(t.hasExactText("c"));
            open.set(Set.of());
            t.frame();
            assertFalse(t.hasExactText("c"));
        }
    }
    @Test void splitMinimum() {
        var px = Ui.newSignal(40f);
        try (var t = new UiTester(() -> Ui.split(px,() -> Ui.text("left"),() -> Ui.text("right"))
                .minima(20,30).style(S.size(125,80)),125,80)) {
            t.drag(42,30,119,30);
            assertEquals(84f,px.peek()); // 125 minus divider and the 40-unit minimum
        }
    }
    @Test void channelsAndPopup() {
        var color = Ui.newSignal(0x88010203);
        try (var t = new UiTester(() -> Ui.colorWell(color),300,180)) {
            t.click("#88010203");
            t.key(269,0,0);
            assertEquals(0x88ff0203,color.peek());
            t.key(256,0,0);
            assertFalse(t.hasExactText("G"));
        }
    }
    @Test void recordAndClear() {
        var shortcut = Ui.<ShortcutRecorder.Shortcut>newSignal(null);
        try (var t = new UiTester(() -> Ui.shortcutRecorder(shortcut).label(Component.literal("Record")),220,80)) {
            t.click("Record");
            t.key(341,0,2);
            t.key(75,0,2);
            assertEquals("Ctrl+K",shortcut.peek().display());
            t.click("Record");
            t.key(256,0,0);
            assertNotNull(shortcut.peek());
            t.click("Record");
            t.key(259,0,0);
            assertNull(shortcut.peek());
        }
    }
}
