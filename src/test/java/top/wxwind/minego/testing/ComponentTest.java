package top.wxwind.minego.testing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.widget.*;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.style.*;

class ComponentTest {
    Node a,b,c;
    VirtualList<Integer,Integer> list;
    @Test void spacerDivider() {
        try (var t = new UiTester(() -> Ui.row().style(S.size(101, 20)).children(() -> {
            Ui.box().style(S.size(20, 5));
            a = Ui.spacer();
            b = Ui.divider();
            c = Ui.spacer();
        }),120,60)) {
            assertEquals(40,a.bounds().width());
            assertEquals(new Rect(60,0,1,20), b.bounds());
            assertEquals(40,c.bounds().width());
        }
    }
    @Test void zStackUsesLargestAndCenters() {
        try (var t = new UiTester(() -> a = Ui.zStack().style(S.padding(10)).children(() -> {
            b = Ui.box().style(S.size(120,80));
            c = Ui.box().style(S.size(40,20));
        }),300,200)) {
            assertEquals(new Rect(0,0,140,100),a.bounds());
            assertEquals(new Rect(50,40,40,20),c.bounds());
            c.alignSelf(Align.END).justifySelf(Align.END);
            t.frame();
            assertEquals(new Rect(90,70,40,20),c.bounds());
        }
    }
    @Test void scopeRethemesWithoutRemount() {
        var theme = Ui.newSignal(Theme.dark());
        try (var t = new UiTester(() -> Ui.row().children(() -> {
            Ui.themed(theme::get).style(S.width(100)).children(() -> {
                a = Ui.icon((context, rect, color) -> {});
                b = Ui.divider();
            });
            c = Ui.themed(Theme.light());
        }),220,100)) {
            long id = a.id();
            assertEquals(Theme.dark().text(),a.inheritedTextColor());
            assertEquals(Theme.dark().border(),b.style().background());
            theme.set(Theme.light().fontSize(20).spacing(5));
            t.frame();
            assertEquals(id,a.id());
            assertEquals(new Rect(40,0,20,20),a.bounds());
            a.reparentTo(c);
            t.frame();
            assertEquals(9,a.bounds().width());
        }
    }
    @Test void tabSelectionAndPanels() {
        var index = Ui.newSignal(0);
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.tabs(index, "A", "B");
            Ui.tabPanels(index, () -> Ui.text("First"), () -> Ui.text("Second"));
        }),160,90)) {
            t.click("B");
            assertEquals(1, index.peek());
            assertTrue(t.hasExactText("Second"));
            assertFalse(t.hasExactText("First"));
            t.key(263,0,0);
            assertEquals(0,index.peek());
        }
    }
    @Test void searchClearKeepsFocus() {
        var s = Ui.newSignal("hello");
        try (var t = new UiTester(() -> a = Ui.searchField(s).input(),180,60)) {
            t.click("×");
            assertEquals("",s.peek());
            assertTrue(a.focused());
        }
    }
    @Test void modalAndToastLifetime() {
        var open = Ui.newSignal(false);
        ToastViewport[] ref = new ToastViewport[1];
        try (var t = new UiTester(() -> {
            a = Ui.button("Open").onClick(() -> open.set(true));
            Ui.dialog(open, () -> b = Ui.button("Dismiss").onClick(() -> open.set(false)));
            ref[0] = Ui.toastViewport();
        },200,100)) {
            t.click("Open");
            assertTrue(b.focused());
            t.click("Dismiss");
            assertTrue(a.focused());
            assertTrue(b.disposed());
            ref[0].show(Component.literal("Test"),100,null,null);
            t.frame();
            assertTrue(t.hasExactText("Test"));
            t.advance(java.time.Duration.ofMillis(110));
            assertFalse(t.hasExactText("Test"));
        }
    }
    @Test void virtualizesAndReuses() {
        var data = Ui.newSignal(java.util.stream.IntStream.range(0,10000).boxed().toList());
        var selection = Ui.newSignal(-1);
        try (var t = new UiTester(() -> {
            list = Ui.list(data::get, v -> v, v -> Ui.text("#"+v)).rowHeight(20).overscan(1).select(selection);
            list.style(S.size(160,100));
        },180,130)) {
            assertEquals(6,list.mountedCount());
            Node first = list.mounted(0), overlapping = list.mounted(3);
            list.scrollToIndex(2);
            t.frame();
            assertSame(overlapping, list.mounted(3));
            assertTrue(first.disposed());
            t.clickAt(5,5);
            assertEquals(2,selection.peek());
            t.key(269,0,0);
            assertEquals(9999,selection.peek());
            assertNotNull(list.mounted(9999));
            assertTrue(list.mountedCount() <= 7);
            data.set(List.of(7,8));
            t.frame();
            assertEquals(2,list.mountedCount());
            assertEquals(0,list.offset());
        }
    }
    @Test void virtualGridResizes() {
        var data = java.util.stream.IntStream.range(0,1000).boxed().toList();
        try (var t = new UiTester(() -> {
            list = Ui.gridView(() -> data, v -> v, v -> Ui.text("#"+v)).cellSize(40,25).overscan(1);
            list.style(S.width(Length.FILL), S.height(Length.FILL));
        },120,100)) {
            assertEquals(3,list.columnCount());
            assertEquals(15,list.mountedCount());
            t.resize(80,100);
            assertEquals(2,list.columnCount());
            assertEquals(10,list.mountedCount());
        }
    }
    @Test void sliderAndMeter() {
        var value = Ui.newSignal(0.0);
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            a = Ui.stepSlider(value,0,10,.5);
            b = Ui.meter(value::get,0,10);
        }),150,80)) {
            t.clickAt(60,6);
            assertEquals(5.0,value.peek());
            t.key(262,0,0);
            assertEquals(.55,((Meter)b).fraction());
        }
    }
}
