package top.wxwind.minego.testing;

import java.time.Duration;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.style.*;
import top.wxwind.minego.widget.Checkbox;

class BaseParityTest {
    private Timeline timeline;
    private AnimatedColor color;
    private Node first,second,third;
    @Test void controlBases() {
        var state=Ui.newSignal(Checkbox.CheckState.MIXED);
        var enabled=Ui.newSignal(false);
        var text=Ui.newSignal("");
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            Ui.checkboxStateBase(state).label(Component.literal("All")).children(() -> Ui.text("All"));
            Ui.switchBase(enabled).label(Component.literal("Switch")).children(() -> Ui.text("Switch"));
            Ui.textInputBase(text).label(Component.literal("Name"));
        }),240,160)) {
            t.click("All");
            assertEquals(Checkbox.CheckState.ON,state.peek());
            t.focus("Switch");
            t.key(32,0,0);
            assertTrue(enabled.peek());
            t.focus("Name");
            t.view().charTyped('X',0);
            assertEquals("X",text.peek());
        }
    }
    @Test void selectBaseOpen() {
        var open=Ui.newSignal(false);
        var value=Ui.newSignal("A");
        try (var t=new UiTester(() -> Ui.selectBaseOpen(value,open,() -> List.of("A","B"),v -> v,Ui::text)
                .label(Component.literal("Pick")).children(() -> Ui.text("Pick")),240,160)) {
            open.set(true);
            t.frame();
            assertTrue(t.focused("A"));
            t.key(264,0,0);
            t.key(257,0,0);
            assertEquals("B",value.peek());
            assertFalse(open.peek());
        }
    }
    @Test void gridSpanningItems() {
        try (var t=new UiTester(() -> Ui.grid().style(S.width(200),S.tracks(Length.px(60),Length.fr(1)),
                S.gapX(10),S.gapY(4),S.align(Align.STRETCH)).children(() -> {
            first=Ui.box().style(S.columnSpan(2),S.height(12));
            second=Ui.box().style(S.rowSpan(2),S.height(44));
            third=Ui.box().style(S.height(20));
            Ui.box().style(S.height(20));
        }),200,100)) {
            assertEquals(200,first.bounds().width());
            assertEquals(44,second.bounds().height());
            assertEquals(70,third.bounds().x());
            assertEquals(16,third.bounds().y());
        }
    }
    @Test void layoutRowGrowAndGap() {
        try (var t=new UiTester(() -> Ui.row().style(S.width(200),S.gapX(10)).children(() -> {
            first=Ui.box().style(S.width(40),S.grow(1));
            second=Ui.box().style(S.width(30),S.grow(2));
        }),200,100)) {
            assertEquals(80,first.bounds().width());
            assertEquals(90,second.bounds().x());
            assertEquals(110,second.bounds().width());
        }
    }
    @Test void timelineAbsolutePlacementAndLabels() {
        try (var t=new UiTester(() -> {
            timeline=Ui.newTimeline();
            timeline.tween(Tween.of(0,1,100));
            timeline.label("rows",Timeline.withPrevious(20_000_000));
            timeline.tween(Tween.of(1,2,100),Timeline.atLabel("rows",30_000_000));
        },100,100)) {
            assertEquals(150_000_000,timeline.durationNanos());
            timeline.seek(75_000_000);
            assertEquals(.5f,timeline.progress());
            assertEquals(75_000_000,timeline.time());
            assertFalse(timeline.settled());
            assertThrows(IllegalArgumentException.class,() -> timeline.label("bad",Timeline.atLabel("unknown",0)));
        }
    }
    @Test void timelineRepeatAndAlternate() {
        try (var t=new UiTester(() -> {
            timeline=Ui.newTimeline().playback(0,1,true,0);
            timeline.tween(Tween.of(0,1,100));
        },100,100)) {
            timeline.restart();
            t.advance(Duration.ofMillis(125));
            assertEquals(.75f,timeline.progress(),.001f);
            t.advance(Duration.ofMillis(75));
            assertEquals(0,timeline.time());
            assertTrue(timeline.settled());
        }
    }
    @Test void animatedColor() {
        try (var t=new UiTester(() -> color=Ui.newAnimatedColor(0x00ff0000,Animation.curve(100,Easings.LINEAR)),100,100)) {
            color.set(0xff0000ff);
            t.advance(Duration.ofMillis(50));
            assertEquals(0x800000ff,color.peek());
            color.stop();
            assertTrue(color.settled());
            assertEquals(color.peek(),color.target());
        }
    }
    @Test void animatedColorInOklab() {
        try (var t=new UiTester(() -> color=Ui.newAnimatedColor(0xff000000,Animation.curve(100,Easings.LINEAR)),100,100)) {
            color.animate(0xffffffff,Animation.curve(100,Easings.LINEAR),true);
            t.advance(Duration.ofMillis(50));
            assertEquals(0xff636363,color.peek());
        }
    }

    @Test void sliderBaseVerticalSteps() {
        var v=Ui.newSignal(0d);
        try (var t=new UiTester(() -> Ui.sliderBase(v,0,100).orientation(Node.Orientation.VERTICAL)
                .largeStep(25).label(Component.literal("Level")).style(S.size(20,100)),80,120)) {
            t.clickAt(10,75);
            assertEquals(25d,v.peek(),.001);
            t.key(265,0,0);
            assertEquals(26d,v.peek(),.001);
            t.key(266,0,0);
            assertEquals(51d,v.peek(),.001);
        }
    }
    @Test void sliderBaseBoundRange() {
        var hi=Ui.newSignal(10d);
        var v=Ui.newSignal(0d);
        try (var t=new UiTester(() -> Ui.sliderBase(v,() -> 0,hi::get,0)
                .label(Component.literal("Seek")).style(S.size(200,20)),220,80)) {
            t.focus("Seek");
            t.key(269,0,0);
            assertEquals(10d,v.peek());
            hi.set(200d);
            t.frame();
            t.key(269,0,0);
            assertEquals(200d,v.peek());
            t.clickAt(50,10);
            assertEquals(50d,v.peek(),.001);
        }
    }
    @Test void accordionBase() {
        try (var t=new UiTester(() -> Ui.accordionBase(() -> {
            for (String name:List.of("General","Privacy","Advanced"))
                Ui.collapsibleBase(Ui.newSignal(true),button -> button.children(() -> Ui.text(name)),
                    () -> Ui.button(name+" content"));
        }),240,200)) {
            t.focus("Privacy");
            t.key(264,0,0);
            t.key(264,0,0);
            assertTrue(t.focused("Advanced"));
            t.key(258,0,1);
            assertTrue(t.focused("Privacy content"));
        }
    }
    @Test void selectBaseDisabledItems() {
        var value=Ui.newSignal("A");
        try (var t=new UiTester(() -> Ui.selectBaseOpen(value,Ui.newSignal(false),() -> List.of("A","B","C"),
                s -> s,(item,s) -> item.disabled(s.equals("B"))).children(() -> Ui.text("Pick")),240,200)) {
            t.click("Pick");
            t.key(264,0,0);
            assertTrue(t.focused("C"));
        }
    }
    @Test void tooltipBase() {
        try (var t=new UiTester(() -> Ui.tooltipBase(Ui.button("Help"),() -> Component.literal("Tip"),
                panel -> Ui.text("Custom")).tooltipFollowsPointer(Node.Orientation.HORIZONTAL),240,160)) {
            t.hover("Help");
            t.advance(Duration.ofSeconds(2));
            assertTrue(t.hasExactText("Custom"));
            t.key(256,0,0);
            assertFalse(t.hasExactText("Custom"));
        }
    }

    @Test void flexWrap() {
        try (var t=new UiTester(() -> Ui.row().style(S.wrap(true),S.size(100,100),S.gapX(10),S.gapY(6),
                S.alignContent(Justify.CENTER),S.align(Align.START)).children(() -> {
            first=Ui.box().style(S.size(40,10));
            second=Ui.box().style(S.size(40,10));
            third=Ui.box().style(S.size(40,10));
        }),100,100)) {
            assertEquals(37,first.bounds().y());
            assertEquals(50,second.bounds().x());
            assertEquals(53,third.bounds().y());
        }
    }
    @Test void gridTrackMinimums() {
        try (var t=new UiTester(() -> Ui.grid().style(S.tracks(Length.fr(1).min(120),Length.px(150))).children(() -> {
            first=Ui.box().style(S.height(10));
            second=Ui.box().style(S.height(10));
        }),200,100)) {
            assertEquals(120,second.bounds().x());
        }
    }
    @Test void fixedLineHeight() {
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            first=Ui.text("a\nb").style(S.fontSize(10),S.fixedLineHeight(30));
            second=Ui.text("a\nb").style(S.fontSize(32),S.fixedLineHeight(30));
        }),200,200)) {
            assertEquals(60,first.bounds().height());
            assertEquals(60,second.bounds().height());
        }
    }

    @Test void springProgress() {
        for (var spring:List.of(SpringOptions.smooth(),SpringOptions.snappy(),SpringOptions.bouncy(),
                new SpringOptions(1,100,10,.001f))) {
            assertEquals(0,spring.progress(Duration.ZERO));
            var rest=spring.settleTime();
            assertTrue(rest.isPositive() && rest.compareTo(Duration.ofMinutes(1))<0);
            assertEquals(1,spring.progress(rest),.002);
        }
        float peak=0;
        for (int ms=0;ms<1000;ms+=10) peak=Math.max(peak,SpringOptions.bouncy().progress(Duration.ofMillis(ms)));
        assertTrue(peak>1.01);
    }
    @Test void keyframesHoldWhileDelayed() {
        var engine=new AnimationEngine();
        engine.useManualClock(0);
        AnimationEngine.with(engine,() -> {
            var k=new Keyframes(List.of(Keyframe.atMillis(0,5),Keyframe.atMillis(1000,100,x -> 1)),
                    0,false,1000000000L,false);
            try {
                assertTrue(k.step(0,0));
                assertTrue(k.step(900000000,0));
                assertEquals(5f,k.peek());
            } finally { k.close(); }
        });
    }
    @Test void accessProperties() {
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            first=Ui.text("Name");
            second=Ui.box().labelledBy(first).accessDisabled(true).accessSelected(true).positionInSet(2,5);
        }),200,100)) {
            assertEquals("Name",second.semantics().label().getString());
            assertTrue(second.semantics().disabled());
            assertTrue(second.semantics().selected());
            assertNotNull(second.semantics().description());
        }
    }

    @Test void rubberbandAndProject() {
        assertEquals(50,Ui.rubberband(50,0,100,200));
        float over=Ui.rubberband(150,0,100,200);
        assertTrue(over>100 && over<150);
        assertEquals(over-100,-Ui.rubberband(-50,0,100,200),.0001);
        assertTrue(Ui.rubberband(1000000,0,100,200)<300);
        assertEquals(499,Ui.project(0,1000),1);
    }
    @Test void draggableBounds() {
        var offset=Ui.newSignal(new top.wxwind.minego.layout.Point(0,0));
        var options=new Node.DraggableOptions();
        options.bounds=new top.wxwind.minego.layout.Rect(0,0,100,50);
        try (var t=new UiTester(() -> first=Ui.box().draggable(offset,options),400,200)) {
            first.dispatchPointer(Node.PointerKind.PRESS,25,25,0);
            first.dispatchPointer(Node.PointerKind.MOVE,225,-15,0);
            assertEquals(Ui.rubberband(200,0,100,400),offset.peek().x(),.001);
            assertEquals(Ui.rubberband(-40,0,50,200),offset.peek().y(),.001);
            t.advance(Duration.ofMillis(200));
            first.dispatchPointer(Node.PointerKind.RELEASE,225,-15,0);
            assertEquals(100,offset.peek().x());
            assertEquals(0,offset.peek().y());
        }
    }

    @Test void keyframeRepeatDelay() {
        var engine=new AnimationEngine();
        engine.useManualClock(0);
        AnimationEngine.with(engine,() -> {
            var x=new AnimatedFloat(0,Animations.SMOOTH);
            x.play(List.of(Keyframe.atMillis(0,0),Keyframe.atMillis(100,100)),
                    new Keyframes.Options(1,false,0,50000000,false));
            engine.advance(120000000); engine.step();
            assertEquals(100f,x.peek());
            engine.advance(80000000); engine.step();
            assertEquals(50f,x.peek());
            engine.advance(50000000); engine.step();
            assertEquals(100f,x.peek());
            assertTrue(x.settled().peek());
            x.close();
        });
    }

    @Test void blurCancelsThePress() {
        var kinds=new java.util.ArrayList<Node.PointerKind>();
        try (var t=new UiTester(() -> first=Ui.box().style(S.size(40,40))
                .onClick(() -> fail("click after blur")).onPointer(e -> kinds.add(e.kind())),100,100)) {
            t.view().mouseClicked(10,10,0);
            t.view().windowActive(false);
            assertEquals(Node.PointerKind.CANCEL,kinds.getLast());
            t.view().windowActive(true);
            t.view().mouseReleased(10,10,0);
        }
    }
    @Test void contextBlurClearsFocusAndTextInput() {
        var value=Ui.newSignal("hello");
        try (var t=new UiTester(() -> first=Ui.textInput(value).label(Component.literal("Note")),200,60)) {
            t.focus("Note");
            assertTrue(first.focused());
            t.view().blur();
            assertFalse(first.focused());
            assertFalse(t.view().charTyped('X',0));
            assertEquals("hello",value.peek());
        }
    }
    @Test void autocompleteActiveDescendant() {
        var value=Ui.newSignal("");
        try (var t=new UiTester(() -> first=Ui.autocomplete(value,() -> List.of("Paris","Prague","Porto"))
                .label(Component.literal("City")).input(),300,200)) {
            t.focus("City");
            t.view().charTyped('p',0);
            t.key(264,0,0);
            t.frame();
            assertTrue(first.focused());
            assertEquals("Paris",t.view().narration().getString());
            t.key(257,0,0);
            assertEquals("Paris",value.peek());
            assertNull(first.activeDescendant());
        }
    }
    @Test void selectableSelectedTextsAndCopyData() {
        try (var t=new UiTester(() -> first=Ui.column().selectable().copyData(parts ->
                String.join("\n\n",parts.stream().map(p -> p.text()).toList())).children(() -> {
            Ui.text("One two");
            Ui.text("Three four");
        }),200,100)) {
            first.focus(false);
            t.key(65,0,2);
            assertEquals("One two\n\nThree four",first.copyText());
        }
    }

    @Test void hitSlopNearest() {
        int[] clicks={0,0};
        try (var t=new UiTester(() -> Ui.row().style(S.gap(10),S.padding(20)).children(() -> {
            Ui.box().style(S.size(18,18),S.hitSlop(10)).onClick(() -> clicks[0]++);
            Ui.box().style(S.size(18,18),S.hitSlop(10)).onClick(() -> clicks[1]++);
        }),200,100)) {
            t.view().mouseClicked(41,29,0);
            t.view().mouseReleased(41,29,0);
            assertArrayEquals(new int[]{1,0},clicks);
            t.view().mouseClicked(45,29,0);
            t.view().mouseReleased(45,29,0);
            assertArrayEquals(new int[]{1,1},clicks);
        }
    }
    @Test void hitSlopPosedClippingNegative() {
        int[] clicks={0,0};
        try (var t=new UiTester(() -> Ui.column().style(S.gap(40),S.padding(20)).children(() -> {
            Ui.box().style(S.size(18,18),S.overflow(Style.Overflow.HIDDEN),S.hitSlop(8)).onClick(() -> clicks[0]++);
            Ui.box().style(S.size(18,18),S.hitSlop(-4)).onClick(() -> clicks[1]++);
        }),200,200)) {
            t.view().mouseClicked(43,29,0);
            t.view().mouseReleased(43,29,0);
            t.view().mouseClicked(21,79,0);
            t.view().mouseReleased(21,79,0);
            assertArrayEquals(new int[]{1,1},clicks);
        }
    }
    @Test void selectableCopyDataAsTheTextsGrow() {
        var a=Ui.newSignal("Alpha beta");
        var b=Ui.newSignal("Gamma");
        try (var t=new UiTester(() -> first=Ui.column().selectable().children(() -> {
            Ui.text(() -> Component.literal(a.get()));
            Ui.text(() -> Component.literal(b.get()));
        }),300,120)) {
            first.focus(false);
            t.key(65,0,2);
            b.set("Gamma delta");
            a.set("Alpha beta and more");
            t.frame();
            assertEquals("Alpha beta and more\nGamma",first.copyText());
            a.set("different text");
            t.frame();
            assertEquals("",first.copyText());
        }
    }

    @Test void breakAllEmojiAndCombining() {
        var clusters=List.of("e\u0301","👩‍👩‍👧","👨‍💻","🏳️‍🌈","x","🇯🇵","👍🏽","a\u0308\u0323");
        var rich=Component.literal(String.join("",clusters.subList(0,4)))
                .append(Component.literal(String.join("",clusters.subList(4,8))).withStyle(s -> s.withBold(true)));
        try (var t=new UiTester(() -> Ui.column().style(S.breakAll(true)).children(() -> {
            first=Ui.text(String.join("",clusters)).style(S.width(1),S.fontSize(16));
            second=Ui.text(rich).style(S.width(1),S.fontSize(16));
        }),200,400)) {
            for (Node n:List.of(first,second)) {
                var text=(top.wxwind.minego.widget.Text)n;
                assertEquals(String.join("\n",clusters),text.displayedText().getString());
                assertEquals(128,text.bounds().height());
                assertEquals(2,text.indexAt(0,17));
            }
        }
    }
    @Test void breakAllTextAndRichText() {
        var rich=Component.literal("ab ").append(Component.literal("cdef").withStyle(s -> s.withBold(true)));
        try (var t=new UiTester(() -> Ui.column().style(S.breakAll(true)).children(() -> {
            first=Ui.text(rich).style(S.fontSize(9),S.width(30));
            second=Ui.text("ab cdef").style(S.fontSize(9),S.width(30),S.breakAll(false));
        }),200,100)) {
            var result=((top.wxwind.minego.widget.Text)first).displayedText();
            assertEquals("ab cd\nef",result.getString());
            assertTrue(result.getSiblings().getLast().getSiblings().getFirst().getStyle().isBold());
            assertEquals("ab\ncdef",((top.wxwind.minego.widget.Text)second).displayedText().getString());
        }
    }
    @Test void truncatedCuts() {
        var width=Ui.newSignal(120);
        String longText="A long name that does not fit ".repeat(4);
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            first=Ui.text(longText).style(() -> S.of(S.width(width.get()),S.maxLines(2)));
            second=Ui.text(longText).style(() -> S.of(S.width(width.get()),S.noWrap(true)));
            third=Ui.text(longText).style(() -> S.of(S.width(width.get())));
        }),2000,300)) {
            assertTrue(first.truncated().peek());
            assertTrue(second.truncated().peek());
            assertFalse(third.truncated().peek());
            width.set(2000);
            t.frame();
            assertFalse(first.truncated().peek());
            assertFalse(second.truncated().peek());
        }
    }

    @Test void selectableContainerOwnMenuAndKeys() {
        var copied=new java.util.ArrayList<String>();
        try (var t=new UiTester(() -> first=Ui.column().label(Component.literal("Document"))
                .contextMenu(menu -> { menu.editItems(); menu.item("Extra"); })
                .selectable().copyData(parts -> {
                    copied.add(parts.getFirst().text());
                    return parts.getFirst().text();
                }).children(() -> Ui.text("One two")),300,150)) {
            t.focus("Document");
            t.key(65,0,2);
            t.rightClick("Document");
            assertTrue(t.hasExactText("Extra"));
            t.click("ui.minego_ui.edit.copy");
            assertEquals(List.of("One two"),copied);
        }
    }

    @Test void hitSlopRightToLeft() {
        int[] clicks={0};
        try (var t=new UiTester(() -> Ui.box().style(S.padding(20)).direction(Node.Direction.RTL).children(() ->
                first=Ui.box().style(S.size(18,18),S.hitSlopStart(8)).onClick(() -> clicks[0]++)),200,100)) {
            var r=first.bounds();
            t.view().mouseClicked(r.x()-5,r.y()+9,0);
            t.view().mouseReleased(r.x()-5,r.y()+9,0);
            assertEquals(0,clicks[0]);
            t.view().mouseClicked(r.right()+5,r.y()+9,0);
            t.view().mouseReleased(r.right()+5,r.y()+9,0);
            assertEquals(1,clicks[0]);
        }
    }
    @Test void zIndexOrder() {
        int[] clicked={0};
        try (var t=new UiTester(() -> Ui.box().children(() -> {
            Ui.box().style(S.size(40,40),S.zIndex(1)).onClick(() -> clicked[0]=1);
            Ui.box().style(S.size(40,40),S.position(Style.Position.ABSOLUTE)).onClick(() -> clicked[0]=2);
            Ui.box().style(S.size(40,40)).onClick(() -> clicked[0]=3);
        }),100,100)) {
            t.view().mouseClicked(10,10,0);
            t.view().mouseReleased(10,10,0);
            assertEquals(1,clicked[0]);
        }
    }
    @Test void inputTextAlign() {
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            first=Ui.textInput(Ui.newSignal("abc")).label(Component.literal("left")).style(S.width(200));
            second=Ui.textInput(Ui.newSignal("abc")).label(Component.literal("right"))
                    .style(S.width(200),S.textAlign(Align.END));
        }),300,100)) {
            for (var n:List.of(first,second)) {
                t.view().mouseClicked(100,n.bounds().y()+8,0);
                t.view().mouseReleased(100,n.bounds().y()+8,0);
            }
            assertEquals(3,((top.wxwind.minego.widget.TextInput)first).textSelection().start());
            assertEquals(0,((top.wxwind.minego.widget.TextInput)second).textSelection().start());
        }
    }

    @Test void invisibleGivesUpTheFocus() {
        var hide=Ui.newSignal(false);
        try (var t=new UiTester(() -> first=Ui.buttonBase().label(Component.literal("b"))
                .style(() -> S.of(S.size(40,20),S.invisible(hide.get()))).onClick(() -> fail("invisible button")),100,100)) {
            t.key(258,0,0);
            assertTrue(first.focused());
            var before=first.bounds();
            hide.set(true);
            t.frame();
            assertFalse(first.focused());
            assertEquals(before,first.bounds());
            t.key(257,0,0);
        }
    }
    @Test void ellipsis() {
        try (var t=new UiTester(() -> first=Ui.text("A long name that does not fit ".repeat(4))
                .style(S.width(120),S.maxLines(1),S.ellipsis(" →")),400,100)) {
            assertTrue(first.truncated().peek());
            assertTrue(((top.wxwind.minego.widget.Text)first).displayedText().getString().endsWith("→"));
        }
    }
}
