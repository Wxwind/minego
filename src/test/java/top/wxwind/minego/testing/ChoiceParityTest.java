package top.wxwind.minego.testing;

import java.util.*;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.Rect;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.S;
import top.wxwind.minego.widget.*;

class ChoiceParityTest {
    private ChoiceBar bar;
    private Split split;
    private Image image;

    @Test void checkboxStateBase() {
        var state=Ui.newSignal(Checkbox.CheckState.MIXED);
        try (var t=new UiTester(() -> Ui.checkboxState(state,"All"),200,100)) {
            assertFalse(t.checked("All"));
            t.click("All");
            assertEquals(Checkbox.CheckState.ON,state.peek());
            t.key(32,0,0);
            assertEquals(Checkbox.CheckState.OFF,state.peek());
        }
    }
    @Test void segmentedFillEquallyAndDisabledItems() {
        var value=Ui.newSignal(0);
        try (var t=new UiTester(() -> {
            bar=Ui.segmented(value,"A","Longer","C").fillEqually();
            bar.choice(1).disabled(true);
        },300,80)) {
            assertEquals(bar.choice(0).bounds().width(),bar.choice(1).bounds().width(),.01f);
            assertEquals(300,bar.bounds().width());
            t.key(258,0,0);
            t.key(262,0,0);
            assertEquals(2,value.peek());
        }
    }
    @Test void tabsCloseAndKeepFocus() {
        var labels=Ui.newSignal(List.of("One","Two","Three"));
        var chosen=Ui.newSignal(1);
        try (var t=new UiTester(() -> bar=Ui.tabsBase(chosen).bind(labels::get,s -> s,Ui::text)
                .onClose(i -> labels.update(old -> {
                    var l=new ArrayList<>(old);
                    l.remove((int)i);
                    return List.copyOf(l);
                })),320,90)) {
            Node kept=bar.choice(2);
            t.key(258,0,0);
            assertTrue(t.focused("Two"));
            t.key(261,0,0);
            assertEquals(List.of("One","Three"),labels.peek());
            assertSame(kept,bar.choice(1));
            assertTrue(t.focused("Three"));
            t.key(259,0,0);
            assertEquals(0,chosen.peek());
            assertTrue(t.focused("One"));
        }
    }
    @Test void tabsReorder() {
        var labels=Ui.newSignal(List.of("One","Two","Three"));
        var chosen=Ui.newSignal(1);
        try (var t=new UiTester(() -> bar=Ui.tabsBase(chosen).bind(labels::get,s -> s,Ui::text)
                .reorder((from,to) -> {
                    var l=new ArrayList<>(labels.peek());
                    String item=l.remove((int)from);
                    l.add(to>from?to-1:to,item);
                    labels.set(List.copyOf(l));
                }),300,100)) {
            Rect first=bar.choice(0).bounds(), last=bar.choice(2).bounds();
            t.drag(first.x()+4,first.y()+4,last.right()-2,last.y()+4);
            assertEquals(List.of("Two","Three","One"),labels.peek());
            assertEquals(2,chosen.peek());
        }
    }
    @Test void selectNamed() {
        var unit=Ui.newSignal("km");
        try (var t=new UiTester(() -> Ui.selectNamed(unit,List.of("km","mi"),
                v -> v.equals("km")?"Kilometers":"Miles").label(Component.literal("Unit")),400,240)) {
            t.click("Unit");
            assertTrue(t.focused("Kilometers"));
            t.click("Miles");
            assertEquals("mi",unit.peek());
            assertTrue(t.focused("Unit"));
        }
    }
    @Test void multiSelect() {
        var tags=Ui.newSignal(List.<String>of());
        boolean[] other={false};
        try (var t=new UiTester(() -> Ui.row().style(S.gap(90)).children(() -> {
            Ui.multiSelect(tags,() -> List.of("Bug","Docs","Feature")).label(Component.literal("Labels")).placeholder("Any label");
            Ui.button("Other").onClick(() -> other[0]=true);
        }),500,300)) {
            assertTrue(t.hasExactText("Any label"));
            t.click("Labels");
            assertFalse(t.focused("Bug"));
            t.click("Feature");
            t.click("Bug");
            assertEquals(List.of("Bug","Feature"),tags.peek());
            assertTrue(t.hasExactText("Bug, Feature"));
            t.key(264,0,0);
            t.key(32,0,0);
            t.key(268,0,0);
            t.key(257,0,0);
            assertEquals(List.of("Docs","Feature"),tags.peek());
            t.key(70,0,0);
            assertTrue(t.focused("Feature"));
            t.key(256,0,0);
            assertTrue(t.focused("Labels"));
            t.key(264,0,0);
            assertTrue(t.focused("Docs"));
            t.key(258,0,0);
            assertTrue(t.focused("Other"));
            t.click("Labels");
            var box=t.find("Other").orElseThrow();
            t.clickAt(box.x()+box.width()/2,box.y()+box.height()/2);
            assertFalse(other[0]);
            assertFalse(t.hasExactText("Bug"));
            t.click("Labels");
            t.click("Docs");
            t.click("Feature");
            assertTrue(tags.peek().isEmpty());
            assertTrue(t.hasExactText("Any label"));
        }
    }
    @Test void splitOptions() {
        var pos=Ui.newSignal(25f);
        var hidden=Ui.newSignal(false);
        try (var t=new UiTester(() -> split=Ui.splitPercent(pos,() -> Ui.text("A"),() -> Ui.text("B"))
                .collapsed(hidden::get),500,200)) {
            Node a=split.children().getFirst(), b=split.children().get(1);
            assertEquals(new Rect(0,0,124.75f,200),a.bounds());
            assertEquals(new Rect(125.75f,0,374.25f,200),b.bounds());
            split.gap(8).limitsFunc(room -> new Split.Limits(0,0,0,room/2));
            t.frame();
            assertEquals(242,a.bounds().width());
            hidden.set(true);
            t.frame();
            assertFalse(a.visible());
            assertEquals(500,b.bounds().width());
            assertEquals(25f,pos.peek());
        }
    }
    @Test void splitSecondDrag() {
        var px=Ui.newSignal(100f);
        try (var t=new UiTester(() -> split=Ui.split(px,() -> {},() -> {}).second().handle(12).reset(100),500,200)) {
            t.drag(399,60,349,60);
            assertEquals(150f,px.peek());
            t.key(262,0,0);
            assertEquals(140f,px.peek());
            t.clickAt(359,60);
            t.clickAt(359,60);
            assertEquals(100f,px.peek());
        }
    }
    @Test void imageFitsAndGray() {
        var gray=Ui.newSignal(false);
        try (var t=new UiTester(() -> image=Ui.image(() -> null,80,40).grayscale(gray::get),200,200)) {
            Rect box=new Rect(0,0,100,100);
            assertEquals(new Rect(0,25,100,50),image.fitted(box));
            assertEquals(new Rect(-100,0,200,100),image.fit(Image.Fit.COVER).objectPosition(1,0).fitted(box));
            assertEquals(new Rect(20,0,80,40),image.fit(Image.Fit.SCALE_DOWN).fitted(box));
            assertEquals(box,image.fit(Image.Fit.FILL_BOX).fitted(box));
            gray.set(true);
            t.frame();
        }
    }
}
