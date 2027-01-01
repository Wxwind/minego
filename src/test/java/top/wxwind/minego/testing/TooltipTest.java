package top.wxwind.minego.testing;

import java.time.Duration;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.UiView;
import top.wxwind.minego.render.Svg;
import top.wxwind.minego.style.S;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.Theme;

import static java.time.Duration.ofMillis;
import static org.junit.jupiter.api.Assertions.*;

class TooltipTest {
    private final Signal<Theme> local = new Signal<>(Theme.dark());

    private UiTester create() {
        return new UiTester(() -> Ui.column().children(() -> {
            Ui.button("Default").tooltip(Component.literal("Default tip"));
            Ui.themed(local::get).children(() -> {
                Ui.button("Save").tooltip(Component.literal("Save tip"));
                Ui.button("Open").tooltip(Component.literal("Open tip"));
            });
        }), 240, 200);
    }

    @Test void helpIconShowsOnFirstFrame() {
        var tip = Component.literal("Help");
        var view = UiView.manual(() -> {
            Theme immediate = Ui.theme().tooltipDelay(ofMillis(-1));
            var help = Svg.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 14 14'><circle cx='7' cy='7' r='6'/></svg>");
            Ui.icon(help).themeScope(() -> immediate)
                    .style(S.size(14, 14)).tooltip(tip);
        }, 0);
        try {
            view.resize(14, 14);
            view.mouseMoved(7, 7);
            view.headlessFrame();
            assertEquals(tip, view.tooltip());
        } finally {
            view.close();
        }
    }

    @Test void scopedDelayAndWarmBoundary() {
        local.set(Theme.dark().tooltipDelay(ofMillis(1500)).fontSize(10).spacing(5));
        try (var t = create()) {
            t.hover("Save");
            t.advance(ofMillis(1499));
            assertNull(t.view().tooltip());
            t.advance(ofMillis(1));
            assertEquals("Save tip", t.view().tooltip().getString());
            t.moveTo(235, 195);
            t.advance(ofMillis(1000).minusNanos(UiTester.FRAME_NANOS));
            t.hover("Open");
            assertEquals("Open tip", t.view().tooltip().getString());
            t.moveTo(235, 195);
            t.advance(ofMillis(400));
            t.hover("Default");
            t.advance(ofMillis(599));
            assertNull(t.view().tooltip());
            t.advance(ofMillis(1));
            assertEquals("Default tip", t.view().tooltip().getString());
            t.moveTo(235, 195);
            t.advance(ofMillis(1200));
            local.set(Theme.light().tooltipDelay(ofMillis(-1)));
            t.frame();
            t.hover("Save");
            assertEquals("Save tip", t.view().tooltip().getString());
        }
    }

    @Test void onlyVisibleTipsWarmTheNextTarget() {
        try (var t = create()) {
            t.hover("Save");
            t.advance(ofMillis(500));
            t.hover("Open");
            t.advance(ofMillis(100));
            assertNull(t.view().tooltip());
            t.advance(ofMillis(500));
            t.hover("Default");
            assertEquals("Default tip", t.view().tooltip().getString());
            t.moveTo(235, 195);
            t.advance(ofMillis(300));
            t.hover("Save");
            assertEquals("Save tip", t.view().tooltip().getString());
        }
    }

    @Test void destinationControlsWarmAndDismissalDoesNotExtendIt() {
        local.set(Theme.dark().tooltipDelay(ofMillis(200)).tooltipWarm(ofMillis(-1)));
        try (var t = create()) {
            t.hover("Default");
            t.advance(ofMillis(600));
            t.hover("Save");
            assertNull(t.view().tooltip());
            t.advance(ofMillis(200));
            assertEquals("Save tip", t.view().tooltip().getString());
            t.key(256, 0, 0);
            t.advance(ofMillis(500));
            assertNull(t.view().tooltip());
            t.hover("Default");
            assertNull(t.view().tooltip());
            t.advance(ofMillis(600));
            t.moveTo(235, 195);
            local.set(Theme.dark().tooltipWarm(ofMillis(900)).tooltipDelay(Duration.ZERO));
            t.advance(ofMillis(700));
            t.hover("Open");
            assertEquals("Open tip", t.view().tooltip().getString());
        }
    }

    @Test void pendingDelayReactsAndWindowsDoNotShareWarmth() {
        try (var a = create(); var b = create()) {
            a.hover("Save");
            a.advance(ofMillis(100));
            local.set(Theme.light().tooltipDelay(ofMillis(300)));
            a.advance(ofMillis(199));
            assertNull(a.view().tooltip());
            a.advance(ofMillis(1));
            assertEquals("Save tip", a.view().tooltip().getString());
            a.moveTo(235, 195);
            b.advance(ofMillis(310));
            b.hover("Default");
            assertNull(b.view().tooltip());
            a.hover("Default");
            assertNotNull(a.view().tooltip());
        }
    }

    @Test void disabledAndRemovedNodes() {
        var visible = new Signal<>(true);
        try (var t = new UiTester(() -> Ui.show(visible::get, () ->
                Ui.button("Disabled").disabled(true).tooltip(Component.literal("Why"))), 180, 90)) {
            t.hover("Disabled");
            t.advance(ofMillis(600));
            assertEquals("Why", t.view().tooltip().getString());
            visible.set(false);
            t.frame();
            assertNull(t.view().tooltip());
        }
    }

    @Test void keyboardShowsImmediatelyAndEscapeStaysDismissed() {
        try (var t = create()) {
            t.key(258, 0, 0);
            assertEquals("Default tip", t.view().tooltip().getString());
            t.key(256, 0, 0);
            t.advance(ofMillis(800));
            assertNull(t.view().tooltip());
            t.key(258, 0, 0);
            assertEquals("Save tip", t.view().tooltip().getString());
        }
    }

    @Test void wheelSuppressesStationaryTipUntilPointerMoves() {
        try (var t = new UiTester(() -> Ui.scrollView().children(() ->
                Ui.box().style(S.size(180, 400)).tooltip(Component.literal("Scroll"))), 180, 90)) {
            t.moveTo(20, 20);
            t.advance(ofMillis(600));
            assertNotNull(t.view().tooltip());
            t.scroll(20, 20, 0, -1);
            t.advance(ofMillis(900));
            assertNull(t.view().tooltip());
            t.moveTo(25, 20);
            assertNull(t.view().tooltip());
            t.advance(ofMillis(600));
            assertNotNull(t.view().tooltip());
        }
    }

    @Test void defaultWindowIncludesExactly400Milliseconds() {
        try (var t = create()) {
            t.hover("Default");
            t.advance(ofMillis(599));
            assertNull(t.view().tooltip());
            t.advance(ofMillis(1));
            assertNotNull(t.view().tooltip());
            t.moveTo(235, 195);
            t.advance(ofMillis(400).minusNanos(UiTester.FRAME_NANOS));
            t.hover("Save");
            assertNotNull(t.view().tooltip());
            t.moveTo(235, 195);
            t.advance(ofMillis(400).minusNanos(UiTester.FRAME_NANOS).plusNanos(1));
            t.hover("Open");
            assertNull(t.view().tooltip());
        }
    }

    @Test void pressingImmediateTipHidesItUntilReentry() {
        local.set(Theme.dark().tooltipDelay(ofMillis(-1)));
        try (var t = create()) {
            t.hover("Save");
            assertNotNull(t.view().tooltip());
            t.click("Save");
            t.advance(ofMillis(700));
            assertNull(t.view().tooltip());
            t.moveTo(235, 195);
            t.hover("Save");
            assertNotNull(t.view().tooltip());
        }
    }

    @Test void innermostTipWinsAndDialogClearsCoveredTip() {
        var open = new Signal<>(false);
        try (var t = new UiTester(() -> {
            Ui.column().children(() -> Ui.button("Child").tooltip(Component.literal("Inner")))
                    .tooltip(Component.literal("Outer"));
            Ui.dialog(open, () -> Ui.button("Close"));
        }, 240, 160)) {
            t.hover("Child");
            t.advance(ofMillis(600));
            assertEquals("Inner", t.view().tooltip().getString());
            open.set(true);
            t.frame();
            assertNull(t.view().tooltip());
            t.key(256, 0, 0);
            assertFalse(open.peek());
        }
    }

    @Test void emptyTextCannotWarmAnotherTarget() {
        try (var t = new UiTester(() -> Ui.column().children(() -> {
            Ui.button("Empty").tooltip(Component.empty());
            Ui.button("Next").tooltip(Component.literal("Next tip"));
        }), 200, 160)) {
            t.hover("Empty");
            t.advance(ofMillis(700));
            assertNull(t.view().tooltip());
            t.hover("Next");
            assertNull(t.view().tooltip());
            t.advance(ofMillis(600));
            assertNotNull(t.view().tooltip());
        }
    }
}
