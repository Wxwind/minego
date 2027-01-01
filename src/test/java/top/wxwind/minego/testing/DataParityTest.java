package top.wxwind.minego.testing;

import java.util.*;
import java.util.stream.IntStream;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.widget.*;
import top.wxwind.minego.style.*;

class DataParityTest {
    private final List<Integer> rows=IntStream.range(0,100).boxed().toList();
    private VirtualList<Integer,Integer> list;
    private ScrollView scroll;
    private Node wide;
    private DataViews.Table<Integer,Integer> table;

    @Test void trackScrollRightToLeft() {
        ScrollState state=new ScrollState();
        try (var t=new UiTester(() -> {
            scroll=Ui.scrollView().scrollAxes(true,true).scrollbars(true).trackScroll(state);
            scroll.direction(Node.Direction.RTL).style(S.size(200,50)).children(() ->
                    wide=Ui.box().style(S.size(600,150)));
        },200,50)) {
            assertEquals(400,state.maxX());
            assertEquals(100,state.maxY());
            assertEquals(-400,wide.bounds().x());
            state.scrollTo(100,30);
            t.frame();
            assertEquals(100,state.x());
            assertEquals(-300,wide.bounds().x());
            assertTrue(scroll.horizontalThumb().width()>0);
            scroll.scrollbarAxes(false,true);
            assertEquals(0,scroll.horizontalThumb().width());
            assertTrue(scroll.scrollbarThumb().height()>0);
        }
    }
    @Test void trackScrollAnimates() {
        ScrollState state=new ScrollState();
        try (var t=new UiTester(() -> Ui.scrollView().scrollAxes(true,true).trackScroll(state)
                .style(S.size(100,100)).children(() -> Ui.box().style(S.size(500,500))),100,100)) {
            state.scrollTo(400,400,Animation.curve(160,Easings.LINEAR));
            t.frame();
            t.advance(Duration.ofMillis(48));
            assertTrue(state.scrolling());
            assertTrue(state.x()>0 && state.x()<400);
            assertEquals(state.x(),state.y());
            t.advance(Duration.ofMillis(200));
            assertEquals(400,state.x());
            assertFalse(state.scrolling());
        }
    }
    @Test void listKeepFocus() {
        var selected=Ui.newSignal(0);
        try (var t=new UiTester(() -> Ui.column().children(() -> {
            Ui.textInput(Ui.newSignal("")).label(net.minecraft.network.chat.Component.literal("field"));
            list=Ui.list(() -> rows,v -> v,v -> Ui.text("row"+v)).rowHeight(20).select(selected).keepFocus();
            list.style(S.size(100,100));
        }),160,160)) {
            t.focus("field");
            t.click("row2");
            assertEquals(2,selected.peek());
            assertTrue(t.focused("field"));
        }
    }
    @Test void listHoldPlace() {
        var data=Ui.newSignal(rows);
        try (var t=new UiTester(() -> {
            list=Ui.list(data::get,v -> v,v -> Ui.text("row"+v)).rowHeight(20).followEnd();
            list.style(S.size(100,100));
        },100,100)) {
            assertTrue(list.atEnd());
            float old=list.offset();
            list.holdPlace();
            data.set(IntStream.range(0,105).boxed().toList());
            t.frame();
            assertEquals(old,list.offset());
            assertFalse(list.atEnd());
        }
    }
    @Test void listSelectMany() {
        var selected=Ui.newSignal(Set.<Integer>of());
        List<Integer> activated=new ArrayList<>();
        try (var t=new UiTester(() -> {
            list=Ui.list(() -> rows,v -> v,v -> Ui.text("row"+v)).rowHeight(20).selectMany(selected).onActivate(activated::add);
            list.style(S.size(100,100));
        },100,100)) {
            t.clickAt(5,5);
            t.key(264,0,1);
            assertEquals(Set.of(0,1),selected.peek());
            t.key(264,0,2);
            assertEquals(Set.of(0,1),selected.peek());
            t.key(32,0,2);
            assertEquals(Set.of(0,1,2),selected.peek());
            t.key(257,0,0);
            assertEquals(List.of(2),activated);
            t.key(65,0,2);
            assertEquals(100,selected.peek().size());
        }
    }
    @Test void listKeepsPlaceAsRowsComeAbove() {
        var data=Ui.newSignal(rows);
        try (var t=new UiTester(() -> {
            list=Ui.list(data::get,v -> v,v -> Ui.text("row"+v)).rowHeight(20).overscan(0);
            list.style(S.size(100,100));
        },100,100)) {
            list.scrollToIndex(20);
            t.frame();
            assertEquals(5,list.mountedCount());
            Node n=list.mounted(20);
            List<Integer> next=new ArrayList<>(rows);
            next.addFirst(-1);
            data.set(next);
            t.frame();
            assertSame(n,list.mounted(20));
            assertEquals(0,n.bounds().y());
            list.keepOffset(true);
            data.set(rows);
            t.frame();
            assertEquals(420,list.offset());
        }
    }
    @Test void listVariableHeights() {
        try (var t=new UiTester(() -> {
            list=Ui.list(() -> rows,v -> v,v -> Ui.box().style(S.height(v%2==0?10:30))).estimatedRowHeight(20);
            list.style(S.size(100,100));
        },100,100)) {
            t.frame();
            assertEquals(10,list.mounted(1).bounds().y());
            assertEquals(40,list.mounted(2).bounds().y());
            assertTrue(list.mountedCount()<12);
        }
    }
    @Test void listEndReachedNotByTheApp() {
        List<Integer> calls=new ArrayList<>();
        try (var t=new UiTester(() -> {
            list=Ui.list(() -> rows,v -> v,v -> Ui.text("row"+v)).rowHeight(20).nearEnd(1).endReached(calls::add);
            list.style(S.size(100,100));
        },100,100)) {
            list.scrollToEnd();
            t.frame();
            assertTrue(calls.isEmpty());
            list.scrollToIndex(80);
            t.frame();
            t.view().mouseScrolled(10,10,0,-100);
            t.frame();
            assertEquals(List.of(99),calls);
        }
    }
    @Test void treeKeys() {
        var expanded=Ui.newSignal(Set.<String>of());
        var selected=Ui.newSignal("A");
        try (var t=new UiTester(() -> Ui.tree(() -> List.of("A"),v -> v,
                v -> v.equals("A")?List.of("B"):List.of(),expanded,Ui::text).indent(20)
                .select(selected).style(S.size(120,100)),120,100)) {
            t.clickAt(60,8);
            t.key(262,0,0);
            assertTrue(t.hasExactText("B"));
            t.key(262,0,0);
            assertEquals("B",selected.peek());
            t.key(263,0,0);
            t.key(263,0,0);
            assertTrue(expanded.peek().isEmpty());
        }
    }
    @Test void tableVirtualColumnsScrolls() {
        var cols=rows.stream().map(i -> DataViews.Column.<Integer>text("H"+i,60,v -> "cell"+i)).toList();
        try (var t=new UiTester(() -> {
            table=Ui.table(() -> List.of(1),v -> v,cols).virtualColumns();
            table.style(S.size(120,100));
        },120,100)) {
            assertFalse(t.hasExactText("cell99"));
            table.body().scrollTo(120,0);
            t.frame();
            assertFalse(t.hasExactText("cell0"));
            assertTrue(t.hasExactText("cell2"));
            assertEquals(t.find("H2").orElseThrow().x(),t.find("cell2").orElseThrow().x(),5);
        }
    }
    @Test void tableColumnsSaved() {
        var layout=Ui.newSignal(new DataViews.TableLayout(List.of("B"),Map.of("B",80f)));
        try (var t=new UiTester(() -> {
            table=Ui.table(() -> rows,v -> v,List.of(DataViews.Column.text("A",60,Object::toString),
                    DataViews.Column.text("B",60,Object::toString))).columns(layout);
        },180,160)) {
            assertTrue(t.find("B").orElseThrow().x()<t.find("A").orElseThrow().x());
            table.resizeColumn(0,90);
            table.moveColumn(0,2);
            t.frame();
            assertEquals(List.of("A","B"),layout.peek().order());
            assertEquals(90f,layout.peek().widths().get("B"));
            assertTrue(t.find("A").orElseThrow().x()<t.find("B").orElseThrow().x());
        }
    }
    @Test void cellSelectKeys() {
        var range=Ui.<DataViews.ColumnRange>newSignal(null);
        var selected=Ui.newSignal(Set.<Integer>of());
        try (var t=new UiTester(() -> {
            table=Ui.table(() -> rows,v -> v,List.of(DataViews.Column.text("A",60,Object::toString),
                    DataViews.Column.text("B",60,Object::toString))).selectMany(selected).cellSelect(range);
        },180,160)) {
            t.clickAt(10,25);
            assertTrue(table.cellSelected(0,0));
            t.key(262,0,1);
            assertEquals(List.of("A","B"),table.selectedColumns());
            t.key(264,0,1);
            assertTrue(table.cellSelected(1,1));
        }
    }

    @Test void trackScrollTarget() {
        var state=new ScrollState();
        var shown=Ui.newSignal(false);
        try (var t=new UiTester(() -> Ui.show(shown::get,() ->
                Ui.scrollView().trackScroll(state).style(S.size(200,100))
                    .children(() -> Ui.box().style(S.height(1000)))),200,100)) {
            assertFalse(state.hasTarget());
            state.scrollTo(0,300);
            t.frame();
            assertEquals(0,state.y());
            assertEquals(new ScrollState.Target(0,300),state.pendingTarget());
            shown.set(true);
            t.frame();
            assertEquals(300,state.y());
            assertFalse(state.hasTarget());
        }
    }
    @Test void gridViewReorder() {
        List<Integer> slots=new ArrayList<>();
        try (var t=new UiTester(() -> {
            list=Ui.gridView(() -> rows,v -> v,v -> Ui.text("item"+v)).cellSize(60,40)
                    .reorder((indices,slot) -> slots.add(slot));
            list.style(S.size(180,120));
        },180,120)) {
            t.drag(30,20,170,5);
            t.drag(150,20,128,70);
            t.drag(30,20,50,15);
            assertEquals(List.of(3,5),slots);
        }
    }
    @Test void listMadeWhileShown() {
        try (var t=new UiTester(() -> {
            scroll=Ui.scrollView();
            scroll.style(S.size(200,100)).children(() -> {
                list=Ui.list(() -> rows,v -> v,v -> Ui.text("item"+v)).rowHeight(20).madeWhileShown(v -> true);
                list.style(S.size(200,2000));
            });
        },200,100)) {
            assertNotNull(list.mounted(0));
            assertNull(list.mounted(50));
            scroll.scrollTo(1000);
            t.frame();
            assertNotNull(list.mounted(50));
            assertNull(list.mounted(0));
        }
    }
    @Test void tableSortFollowsSortBy() {
        var first=Ui.<DataViews.SortOrder>newSignal(null);
        var all=Ui.newSignal(List.<DataViews.SortOrder>of());
        try (var t=new UiTester(() -> {
            table=Ui.table(() -> rows,v -> v,List.of(DataViews.Column.text("A",90,Object::toString),
                    DataViews.Column.text("B",90,Object::toString))).sort(first).sortBy(all);
        },200,160)) {
            t.clickAt(30,9);
            t.view().modifiers(2);
            t.clickAt(120,9);
            assertEquals(List.of(new DataViews.SortOrder(0,false),new DataViews.SortOrder(1,false)),all.peek());
            t.clickAt(30,9);
            assertEquals(new DataViews.SortOrder(0,true),first.peek());
            t.clickAt(30,9);
            assertEquals(List.of(new DataViews.SortOrder(1,false)),all.peek());
            assertEquals(all.peek().getFirst(),first.peek());
        }
    }
    @Test void cellSelectRightClick() {
        var range=Ui.<DataViews.ColumnRange>newSignal(null);
        var selected=Ui.newSignal(Set.<Integer>of());
        try (var t=new UiTester(() -> {
            table=Ui.table(() -> rows,v -> v,List.of(DataViews.Column.text("A",60,v -> "a"+v),
                    DataViews.Column.text("B",60,v -> "b"+v))).selectMany(selected).cellSelect(range)
                    .cellMenu((m,v,col) -> m.item("Copy"));
        },180,160)) {
            t.clickAt(10,25);
            t.view().mouseClicked(80,45,1);
            t.frame();
            assertEquals(Set.of(1),selected.peek());
            assertEquals(List.of("B"),table.selectedColumns());
        }
    }

    @Test void listDragRowsAndReorder() {
        try (var t=new UiTester(() -> list=Ui.list(() -> rows,v -> v,v -> Ui.text("row"+v))
                .reorder((indices,slot) -> {}),120,80)) {
            assertThrows(IllegalStateException.class,() -> list.dragRows(indices -> null));
        }
    }

    @Test void listRowWidth() {
        try (var t=new UiTester(() -> Ui.column().style(S.size(300,200)).children(() -> {
            var head=Ui.row().style(S.size(300,20),S.overflow(Style.Overflow.HIDDEN)).children(() -> {
                Ui.text("Name").style(S.width(500),S.noShrink(true));
                wide=Ui.text("Size").style(S.width(100),S.noShrink(true));
            });
            list=Ui.list(() -> rows,v -> v,v -> Ui.text("file"+v)).rowHeight(20).rowWidth(600).scrollWith(head);
            list.style(S.size(300,180),S.padding(0));
        }),300,200)) {
            assertEquals(500,wide.bounds().x());
            list.scrollTo(300,0);
            t.frame();
            assertEquals(200,wide.bounds().x());
            list.scrollTo(600,200);
            t.frame();
            assertEquals(200,wide.bounds().x());
            assertEquals(0,wide.bounds().y());
        }
    }

    @Test void scrollIntoViewAlign() {
        for (boolean sideways:List.of(false,true)) {
            var state=new ScrollState();
            try (var t=new UiTester(() -> {
                var box=sideways?Ui.row():Ui.column();
                box.trackScroll(state).style(S.size(100,100),S.overflow(sideways?
                        Style.Overflow.SCROLL_X:Style.Overflow.SCROLL_Y)).children(() -> {
                    for (int i=0;i<30;i++) {
                        Node row=Ui.box().style(S.size(20,20));
                        if (i==15) wide=row;
                    }
                });
            },100,100)) {
                wide.scrollIntoView();
                t.frame();
                assertEquals(220,sideways?state.x():state.y());
                wide.scrollIntoView(Align.START,false);
                t.frame();
                assertEquals(300,sideways?state.x():state.y());
                wide.scrollIntoView(Align.CENTER,false);
                t.frame();
                assertEquals(260,sideways?state.x():state.y());
            }
        }
    }
    @Test void scrollIntoViewSmooth() {
        var state=new ScrollState();
        try (var t=new UiTester(() -> Ui.column().trackScroll(state)
                .style(S.size(100,100),S.overflow(Style.Overflow.SCROLL_Y)).children(() -> {
            for (int i=0;i<30;i++) {
                Node row=Ui.box().style(S.size(20,20));
                if (i==15) wide=row;
            }
        }),100,100)) {
            wide.scrollIntoView(Align.CENTER,false,Animation.curve(200,Easings.LINEAR));
            assertEquals(0,state.y());
            t.advance(Duration.ofMillis(84));
            assertTrue(state.y()>100 && state.y()<160,"offset "+state.y());
            t.advance(Duration.ofSeconds(1));
            assertEquals(260,state.y());
            assertFalse(state.scrolling());
        }
    }

    @Test void scrollIntoViewSmoothSnaps() {
        var state=new ScrollState();
        try (var t=new UiTester(() -> Ui.scrollView().trackScroll(state).scrollSnap(ScrollView.Snap.MANDATORY)
                .style(S.size(100,100)).children(() -> {
            for (int i=0;i<30;i++) {
                Node row=Ui.box().style(S.size(20,30),S.noShrink(true)).snapAlign(Align.START);
                if (i==15) wide=row;
            }
        }),200,200)) {
            wide.scrollIntoView(Align.CENTER,false,Animations.SMOOTH);
            t.frame();
            assertTrue(state.scrolling());
            t.advance(Duration.ofSeconds(3));
            assertEquals(450,state.y(),.01);
        }
    }
}
