package top.wxwind.minego.testing;

import java.time.Duration;
import java.util.*;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.Ui;
import top.wxwind.minego.style.S;
import top.wxwind.minego.widget.*;

/** Cases from MyGo's number, slider, text, form, shortcut, search and toast tests. */
class InputParityTest {
    private TextInput input;
    private TextArea area;
    private Suggestions suggestions;
    private ShortcutRecorder recorder;
    private ToastViewport notices;
    private Field field;

    @Test void numberInputKeepsDraftAndAppliesPrecision() {
        var value = Ui.newSignal(1.0);
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            input = Ui.numberInput(value,0,100,.1).input();
            input.label(Component.literal("N"));
            Ui.button("Next");
        }),220,100)) {
            t.focus("N");
            t.key(65,0,2);
            t.type("2.34");
            assertEquals(2.3,value.peek());
            input.setTextSelection(0,99);
            assertEquals("2.34",input.selection());
            t.type("-");
            t.focus("Next");
            input.setTextSelection(0,99);
            assertEquals("2.3",input.selection());
        }
        try (var t = new UiTester(() -> input = Ui.numberInput(value,0,100,.1).keepPrecision(true).input(),220,80)) {
            input.setTextSelection(0,99).paste("2.345");
            assertEquals(2.345,value.peek());
        }
    }
    @Test void decimalInputGroupingAndFault() {
        var value = Ui.newSignal("");
        try (var t = new UiTester(() -> input = Ui.decimalInput(value,"","","0.01").input(),200,80)) {
            input.paste("1,234.5");
            assertEquals("1234.50",value.peek());
            input.setTextSelection(0,99).paste("1,23.00");
            assertTrue(input.invalid());
            assertEquals("1234.50",value.peek());
        }
    }
    @Test void sliderKeysAndLastTick() {
        var n = Ui.newSignal(0.0);
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.slider(n,0,100);
            Ui.stepSlider(n,0,10,3);
        }),160,80)) {
            t.key(258,0,0);
            t.key(262,0,0);
            assertEquals(5.0,n.peek());
            t.key(266,0,0);
            assertEquals(25.0,n.peek());
            t.key(258,0,0);
            t.key(269,0,0);
            assertEquals(9.0,n.peek());
        }
    }
    @Test void rangeSliderHasTwoStops() {
        var low = Ui.newSignal(20.0);
        var high = Ui.newSignal(80.0);
        try (var t = new UiTester(() -> Ui.rangeSlider(low,high,0,100,0),160,80)) {
            t.key(258,0,0);
            t.key(262,0,0);
            t.key(258,0,0);
            t.key(263,0,0);
            assertEquals(21.0,low.peek());
            assertEquals(79.0,high.peek());
        }
    }
    @Test void shortcutRecorderKeysAndRefusal() {
        var value = Ui.<ShortcutRecorder.Shortcut>newSignal(null);
        var log = new ArrayList<Boolean>();
        try (var t = new UiTester(() -> recorder = Ui.shortcutRecorder(value)
                .onRecording(log::add).validate(s -> s.key()==75 ? Component.literal("Taken") : null),200,80)) {
            recorder.record();
            t.key(65,0,0);
            t.key(75,0,2);
            assertTrue(recorder.recording());
            assertNull(value.peek());
            t.key(261,0,2);
            assertEquals(new ShortcutRecorder.Shortcut(261,2),value.peek());
            assertEquals(List.of(true,false),log);
        }
    }
    @Test void maxLengthPasteSelectionAndUndo() {
        var text = Ui.newSignal("中");
        try (var t = new UiTester(() -> input = Ui.textInput(text).maxLength(4),200,80)) {
            input.focus();
            input.paste("😀😀");
            assertEquals("中😀",text.peek());
            input.setTextSelection(1,2);
            assertEquals("😀",input.selection());
            input.onPaste(s -> true).paste("x");
            assertEquals(new TextEditor.Selection(1,2),input.textSelection());
            input.replaceText(1,99,"ab\ncd");
            assertEquals("中ab cd",text.peek());
            t.key(90,0,2);
            assertEquals("中😀",text.peek());
            input.password(true).setTextSelection(0,99);
            assertEquals("",input.selection());
            assertNull(input.semantics().description());
        }
    }
    @Test void textAreaLinesReadOnlyAndSubmit() {
        var text = Ui.newSignal("a\nb");
        var locked = Ui.newSignal(true);
        int[] sent = {0};
        try (var t = new UiTester(() -> area = Ui.textArea(text).readOnly(locked::get)
                .lines(1,3).onSubmit(() -> sent[0]++),200,100)) {
            area.focus();
            area.setTextSelection(0,1).paste("c");
            assertEquals("a\nb",text.peek());
            locked.set(false);
            area.paste("c");
            t.key(257,0,2);
            t.frame();
            assertEquals("c\nb",text.peek());
            assertEquals(2,area.trackLines().peek().count());
            assertEquals(1,sent[0]);
        }
    }
    @Test void fieldErrorAndDescription() {
        var fault = Ui.newSignal(Component.literal("Required"));
        try (var t = new UiTester(() -> field = Ui.field("Name",() -> input = Ui.textInput(Ui.newSignal("")))
                .description(Component.literal("Player")).error(fault::get),200,100)) {
            assertSame(input,field.control());
            assertTrue(input.invalid());
            assertTrue(input.semantics().description().getString().contains("Player"));
            fault.set(Component.literal(""));
            assertFalse(input.invalid());
        }
    }
    @Test void autocompleteAndTokenQuery() {
        var query = Ui.newSignal("");
        var tags = Ui.newSignal(List.<String>of());
        try (var t = new UiTester(() -> suggestions = Ui.autocomplete(query,() -> List.of("Comparis","Paris")),220,180)) {
            suggestions.input().focus();
            t.type("par");
            t.key(257,0,0);
            assertEquals("par",query.peek());
            t.key(264,0,0);
            t.key(257,0,0);
            assertEquals("Paris",query.peek());
        }
        query.set("");
        try (var t = new UiTester(() -> suggestions = Ui.tokenField(tags,() -> List.of("Émile")).query(query),220,180)) {
            suggestions.input().focus();
            t.type("go,zig,");
            assertEquals(List.of("go","zig"),tags.peek());
            t.key(259,0,0);
            t.type("emi");
            assertEquals("emi",query.peek());
            t.key(264,0,0);
            t.key(257,0,0);
            assertEquals(List.of("go","Émile"),tags.peek());
            assertEquals("",query.peek());
        }
    }
    @Test void toastManager() {
        try (var t = new UiTester(() -> notices = Ui.toastViewport(),240,160)) {
            notices.show("A");
            notices.show("B");
            notices.show("C");
            notices.show("D");
            t.frame();
            assertFalse(t.hasExactText("A"));
            float before=t.find("B").orElseThrow().y();
            notices.show("B");
            t.frame();
            assertEquals(before,t.find("B").orElseThrow().y());
            // Refresh in place, without moving the oldest visible item to the end.
            assertFalse(t.hasExactText("A"));
            assertTrue(t.hasExactText("B"));
            t.hover("B");
            t.advance(Duration.ofSeconds(5));
            assertTrue(t.hasExactText("B"));
            t.moveTo(239,159);
            t.advance(Duration.ofMillis(3500));
            assertTrue(t.hasExactText("B"));
            t.advance(Duration.ofMillis(600));
            assertFalse(t.hasExactText("B"));
        }
    }

    @Test void textAreaNoWrapKeepsLines() {
        var value=Ui.newSignal("abcdef".repeat(30)+"\nend");
        var nowrap=Ui.newSignal(false);
        try (var t=new UiTester(() -> {
            area=Ui.textArea(value);
            area.style(() -> S.of(S.size(120,80),S.noWrap(nowrap.get()),S.fixedLineHeight(16)));
        },200,120)) {
            var lines=area.trackLines();
            assertTrue(lines.peek().rows(0).size()>1);
            nowrap.set(true);
            t.frame();
            assertEquals(1,lines.peek().rows(0).size());
            assertEquals(32,lines.peek().height());
        }
    }
    @Test void textAreaNoWrapWheel() {
        var value=Ui.newSignal("abcdef".repeat(40)+"\nend");
        try (var t=new UiTester(() -> {
            area=Ui.textArea(value);
            area.style(S.size(120,80),S.noWrap(true));
        },200,120)) {
            var lines=area.trackLines();
            t.view().mouseScrolled(50,30,4,0);
            assertEquals(120,lines.peek().scrollX());
            t.view().modifiers(1);
            t.view().mouseScrolled(50,30,0,-2);
            assertEquals(180,lines.peek().scrollX());
            assertEquals(0,lines.peek().scrollY());
            value.set("short");
            t.frame();
            assertEquals(0,lines.peek().scrollX());
        }
    }

    @Test void textInputContextMenu() {
        var value=Ui.newSignal("hello world");
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            input=Ui.textInput(value);
            input.label(Component.literal("field")).style(S.width(300));
            Ui.textArea(Ui.newSignal("")).label(Component.literal("custom")).contextMenu(m -> {
                m.item("Mine");
                m.separator();
                m.editItems();
            });
        }),400,300)) {
            t.rightClick("field");
            assertTrue(input.focused());
            t.click("ui.minego_ui.edit.all");
            assertEquals("hello world",input.selection());
            t.rightClick("custom");
            assertTrue(t.hasExactText("Mine"));
            assertTrue(t.hasExactText("ui.minego_ui.edit.paste"));
        }
    }

    @Test void textAreaNoWrapRTL() {
        var value=Ui.newSignal("שלום עולם ".repeat(40)+"\nקצר");
        try (var t=new UiTester(() -> {
            area=Ui.textArea(value);
            area.style(S.size(300,120),S.noWrap(true)).direction(top.wxwind.minego.node.Node.Direction.RTL);
        },400,300)) {
            var lines=area.trackLines();
            assertEquals(1,lines.peek().rows(0).size());
            assertEquals(0,lines.peek().scrollX());
            t.view().mouseScrolled(50,50,-3,0);
            assertEquals(-90,lines.peek().scrollX());
            t.view().mouseClicked(280,5,0);
            t.view().mouseReleased(280,5,0);
            t.key(269,0,0);
            assertTrue(lines.peek().scrollX()<-90);
        }
    }

    @Test void breakAllTextAreaInheritsAndReflows() {
        var anywhere=Ui.newSignal(true);
        var value=Ui.newSignal("ab "+"c".repeat(40));
        try (var t=new UiTester(() -> Ui.column().style(() -> S.of(S.breakAll(anywhere.get()))).children(() -> {
            area=Ui.textArea(value);
            area.style(S.size(96,100));
        }),200,120)) {
            var lines=area.trackLines();
            assertTrue(lines.peek().rows(0).get(1)>=5);
            anywhere.set(false);
            t.frame();
            assertEquals(3,lines.peek().rows(0).get(1));
        }
    }

    @Test void textEditGraphemes() {
        var value=Ui.newSignal("e\u0301👍🏽z");
        try (var t=new UiTester(() -> {
            area=Ui.textArea(value);
            area.label(Component.literal("area")).style(S.size(24,100),S.breakAll(true));
        },200,120)) {
            assertEquals(List.of(0,2),area.trackLines().peek().rows(0));
            t.focus("area");
            area.setTextSelection(0,0);
            t.key(262,0,0);
            assertEquals(2,area.textSelection().end());
            t.key(261,0,0);
            assertEquals("e\u0301z",value.peek());
            t.key(259,0,0);
            assertEquals("z",value.peek());
        }
    }

    @Test void singleLineShrinksMaxLinesKeepsWord() {
        Text[] labels=new Text[6];
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            for (int i=0;i<labels.length;i++) {
                int index=i;
                Ui.row().style(S.width(30),S.noWrap(i==5)).children(() -> {
                    Text label=labels[index]=Ui.text("Unbreakable words");
                    switch (index) {
                        case 0,5 -> label.style(S.singleLine());
                        case 1,2 -> label.style(S.maxLines(index));
                        case 3 -> label.style(S.ellipsis("…"));
                    }
                });
            }
        }),400,300)) {
            for (int i : new int[]{0,5}) {
                assertTrue(labels[i].bounds().width()<=30);
                assertTrue(labels[i].displayedText().getString().endsWith("…"));
            }
            for (int i=1;i<=4;i++) {
                assertTrue(labels[i].minContentWidth()>30);
                assertEquals(labels[i].minContentWidth(),labels[i].bounds().width(),.001f);
            }
            assertTrue(labels[2].bounds().height()>=1.5f*labels[1].bounds().height());
        }
    }

    @Test void textInputCJKWords() {
        var value=Ui.newSignal("");
        try (var t=new UiTester(() -> {
            input=Ui.textInput(value);
            input.label(Component.literal("field")).style(S.width(400));
        },500,120)) {
            t.focus("field");
            for (var pair:Map.of("hello brave new world","hello brave new ",
                    "今天天气很好，我们去公园散步","今天天气很好，我们去公园散",
                    "今日は直接骨を見た","今日は直接骨を見","한국어 문장","한국어 ","Go语言","Go语").entrySet()) {
                value.set(pair.getKey());
                t.frame();
                t.key(259,0,2);
                assertEquals(pair.getValue(),value.peek());
            }
            value.set("abc语言");
            t.frame();
            t.key(263,0,2);
            t.type("|");
            assertEquals("abc语|言",value.peek());
            value.set("我们去公园散步吧");
            t.frame();
            t.click("field");
            t.click("field");
            assertEquals(1,input.selection().length());
        }
    }
}
