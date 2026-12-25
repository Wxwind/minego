package top.wxwind.minego.testing;

import java.util.*;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.style.S;
import top.wxwind.minego.widget.ScrollView;
import static org.junit.jupiter.api.Assertions.*;

// MyGo ui/for_snapshot, reparent, disabled_cascade, disabled_more, focus_reveal and wheel_more.
class MyGoInteractionTest {
    @Test
    void forSnapshotKeys() {
        var rows = Ui.newSignal(List.of("a1", "b1", "c1"));
        var made = new HashMap<String, Integer>();
        try (var t = new UiTester(() -> Ui.forEach(rows::get, s -> s.charAt(0), s -> {
            made.merge(s, 1, Integer::sum);
            Ui.text(s);
        }), 300, 300)) {
            rows.set(List.of("c1", "a1", "a2"));
            t.frame();
            assertEquals(List.of("c1", "a1"), t.texts());
            rows.set(List.of("a2", "a1", "c1", "b1"));
            t.frame();
            assertEquals(List.of("a2", "c1", "b1"), t.texts());
            rows.set(List.of());
            assertTrue(t.texts().isEmpty());
            rows.set(List.of("c1", "c2"));
            t.frame();
            assertEquals(List.of("c1"), t.texts());
            assertEquals(Map.of("a1", 1, "a2", 1, "b1", 2, "c1", 2), made);
        }
    }
    private Node left, right, card;
    private int clicks;
    private void panels() {
        Ui.row().children(() -> {
            left = Ui.box().style(S.size(80, 40)).children(() -> {
                card = Ui.button("Card").style(S.size(70, 30)).onClick(() -> clicks++);
            });
            right = Ui.box().style(S.size(80, 40));
        });
    }
    @Test
    void reparentFocusedSubtree() {
        try (var t = new UiTester(this::panels, 160, 40)) {
            t.key(258, 0, 0);
            assertTrue(card.focused());
            card.reparentTo(right);
            t.frame();
            assertTrue(card.focused());
            t.key(257, 0, 0);
            assertEquals(1, clicks);
        }
    }
    @Test
    void reparentUnderPointer() {
        try (var t = new UiTester(this::panels, 160, 40)) {
            t.moveTo(90, 10);
            assertFalse(card.hovered());
            card.reparentTo(right);
            t.frame();
            assertTrue(card.hovered());
        }
    }
    @Test
    void reparentHovered() {
        try (var t = new UiTester(() -> {
            left = Ui.box().style(S.size(80, 40)).children(() -> card = Ui.button("Card"));
            right = Ui.box().style(S.size(80, 40));
        }, 80, 40)) {
            t.moveTo(5, 5);
            assertTrue(left.hovered());
            card.reparentTo(right);
            t.frame();
            assertFalse(left.hovered());
            assertTrue(right.hovered());
            assertTrue(card.hovered());
        }
    }
    @Test
    void reparentPressedIntoDisabled() {
        try (var t = new UiTester(() -> {
            panels();
            right.disabled(() -> true);
        }, 160, 40)) {
            assertTrue(t.view().mouseClicked(5, 5, 0));
            assertTrue(card.focused());
            card.reparentTo(right);
            assertFalse(card.focused());
            card.reparentTo(left);
            t.view().mouseReleased(5, 5, 0);
            assertEquals(0, clicks);
        }
    }
    @Test
    void reparentRejectsTextAndCyclesBeforeMutation() {
        try (var t = new UiTester(() -> {
            left = Ui.box().children(() -> card = Ui.box());
            right = Ui.text("text");
        }, 160, 40)) {
            assertThrows(IllegalArgumentException.class, () -> left.reparentTo(card));
            assertThrows(IllegalArgumentException.class, () -> card.reparentTo(right));
            assertSame(left, card.parent());
        }
    }
    @Test
    void disabledInsideIncludingLaterChildren() {
        var off = Ui.newSignal(true);
        var more = Ui.newSignal(false);
        try (var t = new UiTester(()
                                          -> Ui.column().disabled(off::get).children(() -> {
            card = Ui.button("Card").style(S.background(1), S.disabled(S.background(2)));
            Ui.show(more::get,
                    () -> right = Ui.button("Later").style(S.background(1), S.disabled(S.background(2))));
        }),
                     160, 80)) {
            more.set(true);
            assertEquals(2, card.style().background());
            assertEquals(2, right.style().background());
            off.set(false);
            assertEquals(1, card.style().background());
            assertEquals(1, right.style().background());
        }
    }
    @Test
    void disabledByRelease() {
        var off = Ui.newSignal(false);
        try (var t = new UiTester(()
                                          -> Ui.box().disabled(off::get).children(() -> {
            new Node() {
                @Override
                public boolean pointerReleased(double x, double y, int button) {
                    off.set(true);
                    return super.pointerReleased(x, y, button);
                }
            }.style(S.size(70, 30))
                    .onClick(() -> clicks++);
        }),
                     100, 50)) {
            t.clickAt(5, 5);
            assertTrue(off.peek());
            assertEquals(0, clicks);
        }
    }
    private ScrollView outer, inner;
    @Test
    void tabRevealsNestedTargetWithoutOverscrolling() {
        try (var t = new UiTester(() -> {
            outer = Ui.scrollView();
            outer.style(S.size(120, 100)).children(() -> {
                inner = Ui.scrollView();
                inner.style(S.size(120, 60)).children(() -> {
                    Ui.box().style(S.size(120, 200));
                    card = Ui.button("B").style(S.size(120, 20)).onClick(() -> clicks++);
                });
                Ui.box().style(S.size(120, 300));
            });
        }, 120, 100)) {
            t.key(258, 0, 0);
            assertTrue(card.focused());
            assertEquals(160, inner.offset());
            assertEquals(0, outer.offset());
            assertEquals(40, card.bounds().y());
        }
    }
    @Test
    void removingHandlerWhileSpaceHeldCancelsActivation() {
        try (var t = new UiTester(() -> card = Ui.button("B").onClick(() -> clicks++), 120, 100)) {
            t.key(258, 0, 0);
            assertTrue(t.view().keyPressed(32, 0, 0));
            card.onClick(null);
            assertTrue(t.view().keyReleased(32, 0, 0));
            assertEquals(0, clicks);
        }
    }
    @Test
    void enterActivatesOnPressOnly() {
        for (int key : new int[]{257, 335}) {
            clicks = 0;
            try (var t = new UiTester(() -> card = Ui.button("B").onClick(() -> clicks++), 120, 100)) {
                t.key(258, 0, 0);
                assertTrue(t.view().keyPressed(key, 0, 0));
                assertEquals(1, clicks);
                t.view().keyReleased(key, 0, 0);
                assertEquals(1, clicks);
            }
        }
    }
    private void partial() {
        outer = Ui.scrollView();
        outer.style(S.size(120, 60)).children(() -> {
            Ui.box().style(S.size(120, 45));
            card = Ui.button("Line").style(S.size(120, 30)).onClick(() -> clicks++);
            Ui.box().style(S.size(120, 100));
        });
    }
    @Test
    void focusUnderAPressKeepsTheScroll() {
        try (var t = new UiTester(this::partial, 120, 60)) {
            t.clickAt(10, 50);
            assertTrue(card.focused());
            assertEquals(0, outer.offset());
            assertEquals(1, clicks);
        }
    }
    @Test
    void tabBringsFocusIntoView() {
        try (var t = new UiTester(this::partial, 120, 60)) {
            t.key(258, 0, 0);
            assertTrue(card.focused());
            assertTrue(card.bounds().bottom() <= 60);
            t.scroll(10, 10, 0, 1);
            t.frame();
            assertEquals(0, outer.offset());
        }
    }
    @Test
    void wheelInnerAtEnd() {
        try (var t = new UiTester(() -> {
            outer = Ui.scrollView();
            outer.style(S.size(120, 80)).children(() -> {
                inner = Ui.scrollView();
                inner.style(S.size(120, 40)).children(() -> Ui.box().style(S.size(120, 65)));
                Ui.box().style(S.size(120, 200));
            });
        }, 120, 80)) {
            t.scroll(5, 5, 0, -1);
            t.scroll(5, 5, 0, -1);
            assertEquals(25, inner.offset());
            assertEquals(0, outer.offset());
            t.scroll(5, 5, 0, -1);
            assertEquals(18, outer.offset());
        }
    }

    @Test
    void singularTransformDoesNotHitDescendants() {
        try (var t = new UiTester(()
                                          -> Ui.box().style(S.size(100, 50), S.scale(0)).children(() -> {
            card = Ui.button("Collapsed").style(S.size(100, 50)).onClick(() -> clicks++);
        }),
                     120, 60)) {
            t.clickAt(50, 25);
            assertEquals(0, clicks);
            assertFalse(card.localContains(50, 25));
        }
    }

    @Test
    void clickOffWindowElement() {
        try (var t = new UiTester(() -> Ui.button("off").style(S.x(200)).onClick(() -> clicks++), 120, 40)) {
            assertThrows(IllegalStateException.class, () -> t.click("off"));
            assertEquals(0, clicks);
        }
    }
    @Test
    void namedClickRejectsNestedControlWithoutInput() {
        try (var t = new UiTester(()
                                          -> Ui.button("outer")
                                                     .style(S.size(90, 35))
                                                     .onClick(() -> clicks++)
                                                     .children(()
                                                                       -> card = Ui.button("inner")
                                                                                         .style(S.size(90, 35))
                                                                                         .onClick(() -> clicks++)),
                     120, 40)) {
            assertThrows(IllegalStateException.class, () -> t.click("outer"));
            assertFalse(card.focused());
            assertEquals(0, clicks);
        }
    }
    @Test
    void namedClickUsesReachableDuplicate() {
        try (var t = new UiTester(() -> {
            Ui.button("same").style(S.x(200)).onClick(() -> fail("off window"));
            Ui.button("same").onClick(() -> clicks++);
        }, 120, 40)) {
            t.click("same");
            assertEquals(1, clicks);
        }
    }
    @Test
    void namedClickOnDisabledButtonIsInert() {
        try (var t = new UiTester(() -> Ui.button("off").disabled(() -> true).onClick(() -> clicks++), 120, 40)) {
            t.click("off");
            assertEquals(0, clicks);
        }
    }
}
