package top.wxwind.minego.testing;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.S;
import top.wxwind.minego.widget.ScrollView;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Structural and hit-testing cases ported from MyGo flow/tester tests. */
class UiTesterStructureTest {
    @Test
    void showReplacesItsBranch() {
        Signal<Boolean> shown = new Signal<>(true);
        try (UiTester tester = new UiTester(
                     () -> Ui.show(shown::get, () -> Ui.text("yes"), () -> Ui.text("no")), 120, 60)) {
            assertTrue(tester.hasExactText("yes"));
            shown.set(false);
            tester.frame();
            assertFalse(tester.hasExactText("yes"));
            assertTrue(tester.hasExactText("no"));
        }
    }

    @Test
    void keyedRowsAreRetainedAndReordered() {
        Signal<List<Integer>> values = new Signal<>(List.of(1, 2, 3));
        try (UiTester tester = new UiTester(
                     () -> Ui.forEach(values::get, v -> v, v -> Ui.text(Integer.toString(v))), 120, 100)) {
            assertEquals(List.of("1", "2", "3"), tester.texts());
            values.set(List.of(3, 1));
            tester.frame();
            assertEquals(List.of("3", "1"), tester.texts());
        }
    }

    @Test
    void namedClickRejectsAClippedElement() {
        try (UiTester tester = new UiTester(
                     ()
                             -> Ui.box().style(S.size(100, 20), S.clip(true))
                                        .children(() -> Ui.button("target").style(S.size(80, 18), S.y(50))),
                     100, 100)) {
            assertTrue(tester.find("target").isPresent());
            assertThrows(IllegalStateException.class, () -> tester.click("target"));
        }
    }

    @Test
    void scrollOffsetIsClampedWhenContentShrinks() {
        Signal<Boolean> tall = new Signal<>(true);
        ScrollView[] scroll = {null};
        try (UiTester tester = new UiTester(() -> {
            scroll[0] = Ui.scrollView();
            scroll[0]
                    .style(S.size(80, 20))
                    .children(() -> Ui.show(tall::get, () -> Ui.box().style(S.size(80, 100))));
        }, 80, 20)) {
            assertTrue(scroll[0].scroll(10, 10, 0, -10));
            assertTrue(scroll[0].offset() > 0);
            tall.set(false);
            tester.frame();
            assertEquals(0, scroll[0].offset());
        }
    }

    @Test
    void failedDynamicBuildRemovesPartialNodesAndCanRecover() {
        Signal<Integer> page = new Signal<>(0);
        try (UiTester tester = new UiTester(() -> Ui.dynamicOn(page::get, value -> {
            Ui.text("page " + value);
            if (value == 1)
                throw new IllegalStateException("broken page");
        }), 120, 60)) {
            assertTrue(tester.hasExactText("page 0"));
            assertThrows(IllegalStateException.class, () -> page.set(1));
            assertFalse(tester.hasExactText("page 1"));
            page.set(2);
            tester.frame();
            assertEquals(List.of("page 2"), tester.texts());
        }
    }
}
