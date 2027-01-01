package top.wxwind.minego.testing;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.Rect;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.runtime.UiRuntime;
import top.wxwind.minego.style.Length;
import top.wxwind.minego.style.S;
import top.wxwind.minego.style.ScrollbarStyle;
import top.wxwind.minego.style.Theme;
import top.wxwind.minego.widget.ScrollView;

import static org.junit.jupiter.api.Assertions.*;

class ThemeTest {
    private Node button, input, fixed, segmented;
    private ScrollView scroll;
    private UiRuntime runtime;

    // theme_helpers_test.go
    @Test void themeInverse() {
        var theme = Theme.light();
        assertEquals(theme.text(), theme.resolve(Theme.Color.INVERSE));
        assertEquals(theme.background(), theme.resolve(Theme.Color.INVERSE_TEXT));
        var custom = theme.inverse(0xff334155).inverseText(0xfff8fafc);
        assertEquals(0xff334155, custom.resolve(Theme.Color.INVERSE));
        assertEquals(0xfff8fafc, custom.resolve(Theme.Color.INVERSE_TEXT));
    }

    @Test void themeSpaceAndRem() {
        var theme = Theme.light().spacing(0).fontSize(0);
        assertEquals(8, theme.space(2));
        assertEquals(Theme.light().fontSize(), theme.rem(1));
        var compact = theme.spacing(3).fontSize(16);
        assertEquals(6, compact.space(2));
        assertEquals(24, compact.rem(1.5f));
    }

    // preferences_test.go
    @Test void accentUsesAppearanceAndLuminance() {
        var light = Theme.light().withAccent(0x80ffff00);
        assertEquals(0xffffff00, light.accent());
        assertEquals(0xff18181b, light.accentText());
        assertEquals(0xffe0e000, light.accentHover());
        assertEquals(0xffbfbf00, light.accentPressed());
        assertEquals(0x40ffff00, light.selection());
        assertEquals(0x8cffff00, light.focus());
        var dark = Theme.dark().withAccent(0xff000000);
        assertEquals(0xff333333, dark.accentHover());
        assertEquals(0x99333333, dark.focus());
        assertEquals(-1, dark.accentText());
        assertEquals(0x66000000, dark.selection());
        assertNotEquals(0xff000000, Theme.dark().accent());
    }

    @Test void preferencesRestoreOnlyUnmodifiedFields() {
        var base = Theme.light().fontSize(10);
        var prefs = new Theme.Preferences(0xff113355, true, 1.5f);
        var none = new Theme.Preferences(null, false, 1);
        var once = base.withPreferences(prefs);
        assertEquals(once, once.withPreferences(prefs));
        assertEquals(15, once.fontSize());
        assertNotEquals(base.border(), once.border());
        assertNotEquals(base.textMuted(), once.textMuted());
        assertEquals(255, once.focus() >>> 24);
        assertEquals(131, once.scrollbar() >>> 24);
        var cleared = once.border(123).spacing(8).withPreferences(none);
        assertEquals(123, cleared.border());
        assertEquals(8, cleared.spacing());
        assertEquals(10, cleared.fontSize());
        assertEquals(base.accent(), cleared.accent());
        assertEquals(base.textMuted(), cleared.textMuted());
        assertEquals(base.border(123).borderStrong(), cleared.borderStrong());
    }

    // themeradius_test.go, spacing_test.go
    @Test void scopedRadiusAndSpacingFollowChangesUnderExplicitStyles() {
        var theme = Ui.newSignal(Theme.light().radius(12).spacing(8));
        try (var t = new UiTester(() -> Ui.themed(theme::get).children(() -> {
            button = Ui.button("OK");
            input = Ui.textInput(Ui.newSignal(""));
            fixed = Ui.box().baseStyle(S.size(20, 1), S.padding(3), S.gap(2))
                    .style(S.padding(7), S.radius(0));
            segmented = Ui.segmented(Ui.newSignal(0), "One", "Two");
        }), 400, 400)) {
            assertEquals(12f, button.style().radius());
            assertEquals(12f, input.style().radius());
            assertEquals(12f, segmented.style().radius());
            assertEquals(10f, segmented.children().getFirst().style().radius());
            assertEquals(Length.px(40), fixed.style().width());
            assertEquals(Length.px(1), fixed.style().height());
            assertEquals(4f, fixed.style().gap());
            assertEquals(7, fixed.style().padding().left());
            theme.set(Theme.dark().radius(0));
            t.frame();
            assertEquals(0f, button.style().radius());
            assertEquals(0f, input.style().radius());
            assertEquals(0f, segmented.children().getFirst().style().radius());
            assertEquals(0f, fixed.style().radius());
            assertEquals(Length.px(20), fixed.style().width());
            assertEquals(2f, fixed.style().gap());
        }
    }

    // themed_test.go
    @Test void inactivePaletteDoesNotReplaceTheConfiguredTheme() {
        var theme = Theme.dark().accent(123).accentHover(456).accentPressed(789).inactiveAccent(0xff772244);
        try (var t = new UiTester(() -> {
            runtime = Ui.current();
            Ui.themed(theme).children(() -> button = Ui.primaryButton("Go"));
        }, 200, 100)) {
            t.moveTo(190, 90);
            assertEquals(123, button.style().background());
            t.hover("Go");
            assertEquals(456, button.style().background());
            runtime.windowActive(false);
            t.frame();
            assertEquals(theme.inactiveAccent(), button.style().background());
            assertEquals(0x66772244, button.drawnTheme().selection());
            assertSame(theme, button.theme());
            runtime.windowActive(true);
            t.frame();
            assertEquals(456, button.style().background());
            assertSame(button.theme(), button.drawnTheme());
        }
    }

    // scrollbar_test.go, scrollbar_pref_test.go
    @Test void scrollbarDefaultsAndLocalOverrides() {
        var empty = ScrollbarStyle.defaults();
        var defaults = empty.resolve(Theme.light());
        assertEquals(6, defaults.thumbWidth());
        assertEquals(12, defaults.trackWidth());
        assertEquals(3, defaults.radius());
        assertEquals(24, defaults.minLength());
        assertEquals(Theme.light().scrollbar(), defaults.thumb());
        var theme = Theme.dark().scrollbarWidth(10).scrollbarStyle(empty.trackWidth(8).radius(4)
                .track(123).thumb(456).hover(789).active(987).maxLengthRatio(.5f));
        var style = empty.square(true).maxLengthRatio(1).thumb(0).resolve(theme);
        assertEquals(8, style.thumbWidth());
        assertEquals(0, style.radius());
        assertEquals(1, style.maxLengthRatio());
        assertEquals(123, style.track());
        assertEquals(0, style.thumb());
        assertEquals(789, style.hover());
        assertEquals(987, style.active());
        assertEquals(4, empty.resolve(theme).radius());
    }

    @Test void scrollbarTracksThemeAndDragUsesTheSameInsets() {
        var theme = Ui.newSignal(Theme.light().scrollbarWidth(8).scrollbarStyle(
                ScrollbarStyle.defaults().minLength(10).maxLengthRatio(.25f)));
        try (var t = new UiTester(() -> {
            scroll = Ui.scrollView().scrollbars(true);
            scroll.themeScope(theme::get).style(S.size(100, 100)).children(() -> Ui.box().style(S.size(60, 200)));
        }, 100, 100)) {
            assertEquals(new Rect(86, 0, 14, 100), scroll.scrollbarTrack());
            assertEquals(new Rect(89, 2, 8, 24), scroll.scrollbarThumb());
            t.drag(87, 10, 87, 82);
            assertEquals(100, scroll.offset());
            assertEquals(74, scroll.scrollbarThumb().y());
            theme.set(Theme.dark().scrollbarStyle(ScrollbarStyle.defaults().flush(true).thumbWidth(4)));
            t.frame();
            assertEquals(new Rect(93, 50, 4, 50), scroll.scrollbarThumb());
        }
    }
}
