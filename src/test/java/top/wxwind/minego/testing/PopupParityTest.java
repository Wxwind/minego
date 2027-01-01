package top.wxwind.minego.testing;

import java.time.Duration;
import java.util.*;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.style.*;
import top.wxwind.minego.widget.*;

class PopupParityTest {
    private final List<String> log=new ArrayList<>();
    private Node anchor, panel;
    private ToastViewport notices;

    @Test void popoverMenuKeyboardAndSubmenu() {
        try (var t=new UiTester(() -> Ui.button("File").popoverMenuButton(m -> {
            m.item("Open").onClick(() -> log.add("Open"));
            m.separator();
            m.item("Delete").disabled(true).danger();
            m.submenu("Move",sub -> sub.item("Inbox",() -> log.add("Inbox")));
        }),400,280)) {
            t.focus("File");
            t.key(264,0,0);
            assertTrue(t.focused("Open"));
            t.key(77,0,0);
            t.key(79,0,0);
            assertTrue(t.focused("Move"));
            t.key(264,0,0);
            assertTrue(t.focused("Open"));
            t.key(264,0,0);
            assertTrue(t.focused("Move"));
            t.key(262,0,0);
            assertTrue(t.focused("Inbox"));
            t.key(263,0,0);
            assertTrue(t.focused("Move"));
            t.key(262,0,0);
            t.key(257,0,0);
            assertEquals(List.of("Inbox"),log);
            assertTrue(t.focused("File"));
        }
    }
    @Test void menuFollowsBuildAndItemId() {
        var count=Ui.newSignal(3);
        try (var t=new UiTester(() -> Ui.button("Area").contextMenu(m -> {
            if (count.get()==0) return;
            m.maxWidth(128).itemStyle(S.padding(3)).separatorStyle(S.height(2));
            m.item("Sync "+count.get()).id("sync").subtitle("Files").trailing("Pending")
                    .shortcut(2,83).tooltip("Upload").onHighlight(on -> log.add("highlight "+on))
                    .onClick(() -> log.add("clicked"));
            m.separator();
            m.item("More").content(c -> Ui.text("Details"));
        }),360,240)) {
            t.rightClick("Area");
            assertTrue(t.hasExactText("Files"));
            assertTrue(t.hasExactText("Details"));
            assertTrue(t.findKey("sync").orElseThrow().bounds().width()<=128);
            assertTrue(t.focused("Sync 3"));
            count.set(4);
            t.frame();
            assertTrue(t.focused("Sync 4"));
            t.key(257,0,0);
            assertEquals(List.of("highlight true","highlight false","clicked"),log);
            t.rightClick("Area");
            count.set(0);
            t.frame();
            assertFalse(t.hasExactText("Details"));
        }
    }
    @Test void popoverMenuOpenAndFlips() {
        var open=Ui.newSignal(false);
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            Ui.button("Edit");
            Ui.box().style(S.size(1,97));
            anchor=Ui.button("More").popoverMenuButton(open,Placement.DEFAULT,m -> m.item("First"));
        }),240,150)) {
            open.set(true);
            t.frame();
            assertTrue(anchor.popoverMenuOpen());
            assertFalse(t.focused("First"));
            t.key(264,0,0);
            assertTrue(t.focused("First"));
            assertTrue(t.find("First").orElseThrow().bottom()<=anchor.bounds().y());
            t.key(256,0,0);
            assertFalse(open.peek());
            t.click("More");
            assertTrue(open.peek());
            Rect edit=t.find("Edit").orElseThrow();
            t.clickAt(edit.x()+edit.width()/2,edit.y()+edit.height()/2);
            assertTrue(t.focused("Edit"));
            assertFalse(open.peek());
            assertFalse(t.hasExactText("First"));
        }
    }
    @Test void dialogFor() {
        var item=Ui.<String>newSignal(null);
        try (var t=new UiTester(() -> {
            Ui.button("Main").autoFocus();
            Ui.dialogFor(item,(v,p) -> Ui.button(v));
        },300,200)) {
            item.set("First");
            t.frame();
            assertTrue(t.focused("First"));
            item.set("Second");
            t.frame();
            assertTrue(t.focused("Second"));
            assertFalse(t.hasExactText("First"));
            t.clickAt(2,2);
            assertNull(item.peek());
            assertTrue(t.focused("Main"));
        }
    }
    @Test void popoverTabAndFocusReturn() {
        var open=Ui.newSignal(false);
        try (var t=new UiTester(() -> {
            anchor=Ui.button("More").style(S.width(100)).onClick(() -> open.set(true));
            Ui.popoverBase(anchor,open,new Placement(Placement.Side.BOTTOM,Align.END,6,4,true,false),p -> {
                panel=p;
                Ui.button("Rename");
            });
        },320,220)) {
            t.key(258,0,0);
            t.key(257,0,0);
            assertEquals(100,panel.bounds().width());
            assertEquals(anchor.bounds().bottom()+6,panel.bounds().y());
            t.key(258,0,0);
            assertTrue(t.focused("Rename"));
            t.key(256,0,0);
            assertTrue(t.focused("More"));
        }
    }
    @Test void alertDialogDestructiveAndEscape() {
        var open=Ui.newSignal(true);
        try (var t=new UiTester(() -> Ui.alertDialog(open,"Erase","Confirm",
                new Ui.AlertButton("Delete",true,() -> log.add("delete"))),300,180)) {
            t.key(257,0,0);
            t.clickAt(1,1);
            assertTrue(open.peek());
            assertTrue(log.isEmpty());
            t.key(256,0,0);
            assertFalse(open.peek());
        }
    }
    @Test void alertDialogDefaultAndKeepOpen() {
        var open=Ui.newSignal(true);
        try (var t=new UiTester(() -> {
            Ui.alertDialog(open,"Update","",
                    new Ui.AlertButton("Later",false,null),
                    new Ui.AlertButton("Restart",false,() -> log.add("restart")),
                    new Ui.AlertButton("Remove",true,null));
            Ui.watch(open::get,(on,old) -> { if (!on && log.isEmpty()) open.set(true); });
        },280,180)) {
            assertTrue(t.focused("Restart"));
            t.key(256,0,0);
            assertTrue(open.peek());
            assertTrue(t.focused("Restart"));
            t.key(257,0,0);
            assertEquals(List.of("restart"),log);
            assertFalse(open.peek());
        }
    }
    @Test void toastManagerAndDescription() {
        try (var t=new UiTester(() -> {
            notices=Ui.toastViewport();
            Ui.button("Save").onClick(() -> Ui.toast("Saved"));
        },400,300)) {
            t.click("Save");
            assertTrue(t.find("Saved").orElseThrow().y()>200);
            notices.add(new ToastViewport.Toast("sync","Syncing"));
            notices.add(new ToastViewport.Toast("sync",Component.literal("Done"),Component.literal("Files saved"),
                    "success",100,null,null,() -> log.add("closed")));
            t.frame();
            assertFalse(t.hasExactText("Syncing"));
            assertTrue(t.hasExactText("Files saved"));
            t.advance(Duration.ofMillis(150));
            assertEquals(List.of("closed"),log);
            notices.dismiss("");
            t.frame();
            assertFalse(t.hasExactText("Saved"));
        }
    }
    @Test void toastViewportBase() {
        try (var t=new UiTester(() -> notices=Ui.toastViewportBase(parts -> {
            Ui.text(parts.toast().title());
            parts.actionButton().children(() -> Ui.text("Undo"));
            parts.closeButton().children(() -> Ui.text("Close"));
        }),320,200)) {
            notices.add(new ToastViewport.Toast("test",Component.literal("Deleted"),null,"",-1,"Undo",
                    () -> log.add("action"),() -> log.add("close")));
            t.frame();
            t.click("Undo");
            assertEquals(List.of("close","action"),log);
            assertFalse(t.hasExactText("Deleted"));
        }
    }
}
