package top.wxwind.minego.style;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Immutable, copy-on-write theme. Colors are ARGB and distances are Minecraft GUI pixels. */
public final class Theme {
    public enum Color {
        BACKGROUND, SURFACE, SURFACE_HOVER, SURFACE_PRESSED, BORDER,
        TEXT, TEXT_MUTED, ACCENT, ACCENT_HOVER, ACCENT_PRESSED,
        ACCENT_TEXT, INACTIVE_ACCENT, DANGER, WARNING, SUCCESS,
        SELECTION, FOCUS, SCROLLBAR, BORDER_STRONG, INVERSE,
        INVERSE_TEXT
    }

    /** Pass null for accent to keep the application's accent. */
    public record Preferences(Integer accent, boolean highContrast, float textScale) {}
    private record Followed(Theme from, Theme to) {}
    private final EnumMap<Color, Integer> colors;
    private Followed followed;
    private boolean dark, disableAutoDimming;
    private float disabledOpacity = .5f, focusRingWidth = 2, focusRingOffset = 1;
    private float scrollbarWidth = 6, radius = 6, fontSize = 9, spacing = 4;
    private ScrollbarStyle scrollbarStyle = ScrollbarStyle.defaults();
    private ResourceLocation font;
    private Duration tooltipDelay = Duration.ZERO, tooltipWarm = Duration.ZERO;

    private static final Theme LIGHT = new Theme(false);
    private static final Theme DARK = new Theme(true);
    public static Theme light() { return LIGHT; }
    public static Theme dark() { return DARK; }

    private Theme(boolean dark) {
        this.dark = dark;
        colors = new EnumMap<>(Color.class);
        colors.put(Color.BACKGROUND, dark ? 0xff18181b : 0xffffffff);
        colors.put(Color.SURFACE, dark ? 0xff27272a : 0xfff4f4f5);
        colors.put(Color.SURFACE_HOVER, dark ? 0xff323236 : 0xffe9e9ec);
        colors.put(Color.SURFACE_PRESSED, dark ? 0xff3c3c41 : 0xffdddde1);
        colors.put(Color.BORDER, dark ? 0xff3f3f46 : 0xffd9d9de);
        colors.put(Color.TEXT, dark ? 0xfff4f4f5 : 0xff18181b);
        colors.put(Color.TEXT_MUTED, dark ? 0xffa1a1aa : 0xff71717a);
        colors.put(Color.ACCENT, dark ? 0xff3b82f6 : 0xff2563eb);
        colors.put(Color.ACCENT_HOVER, dark ? 0xff60a5fa : 0xff1d4ed8);
        colors.put(Color.ACCENT_PRESSED, dark ? 0xff2563eb : 0xff1e40af);
        colors.put(Color.ACCENT_TEXT, 0xffffffff);
        colors.put(Color.INACTIVE_ACCENT, 0xff71717a);
        colors.put(Color.DANGER, dark ? 0xffef4444 : 0xffdc2626);
        colors.put(Color.WARNING, dark ? 0xfff59e0b : 0xffd97706);
        colors.put(Color.SUCCESS, dark ? 0xff22c55e : 0xff16a34a);
        colors.put(Color.SELECTION, dark ? 0x663b82f6 : 0x402563eb);
        colors.put(Color.FOCUS, dark ? 0x9960a5fa : 0x8c2563eb);
        colors.put(Color.SCROLLBAR, dark ? 0x59ffffff : 0x52000000);
    }

    private Theme(Theme source) {
        colors = new EnumMap<>(source.colors);
        followed = source.followed;
        dark = source.dark;
        disableAutoDimming = source.disableAutoDimming;
        disabledOpacity = source.disabledOpacity;
        focusRingWidth = source.focusRingWidth;
        focusRingOffset = source.focusRingOffset;
        scrollbarWidth = source.scrollbarWidth;
        scrollbarStyle = source.scrollbarStyle;
        radius = source.radius;
        fontSize = source.fontSize;
        font = source.font;
        spacing = source.spacing;
        tooltipDelay = source.tooltipDelay;
        tooltipWarm = source.tooltipWarm;
    }

    public int resolve(Color key) {
        Integer color = colors.get(key);
        if (color != null) return color;
        return switch (key) {
            case BORDER_STRONG -> mix(border(), text(), .25f);
            case INVERSE -> text();
            case INVERSE_TEXT -> background();
            default -> throw new IllegalArgumentException("Missing theme color " + key);
        };
    }

    private Theme color(Color key, int value) {
        Theme copy = new Theme(this);
        copy.colors.put(key, value);
        return copy;
    }

    public int background() { return resolve(Color.BACKGROUND); }
    public Theme background(int value) { return color(Color.BACKGROUND, value); }
    public int surface() { return resolve(Color.SURFACE); }
    public Theme surface(int value) { return color(Color.SURFACE, value); }
    public int surfaceHover() { return resolve(Color.SURFACE_HOVER); }
    public Theme surfaceHover(int value) { return color(Color.SURFACE_HOVER, value); }
    public int surfacePressed() { return resolve(Color.SURFACE_PRESSED); }
    public Theme surfacePressed(int value) { return color(Color.SURFACE_PRESSED, value); }
    public int border() { return resolve(Color.BORDER); }
    public Theme border(int value) { return color(Color.BORDER, value); }
    public int text() { return resolve(Color.TEXT); }
    public Theme text(int value) { return color(Color.TEXT, value); }
    public int textMuted() { return resolve(Color.TEXT_MUTED); }
    public Theme textMuted(int value) { return color(Color.TEXT_MUTED, value); }
    public int accent() { return resolve(Color.ACCENT); }
    public Theme accent(int value) { return color(Color.ACCENT, value); }
    public int accentHover() { return resolve(Color.ACCENT_HOVER); }
    public Theme accentHover(int value) { return color(Color.ACCENT_HOVER, value); }
    public int accentPressed() { return resolve(Color.ACCENT_PRESSED); }
    public Theme accentPressed(int value) { return color(Color.ACCENT_PRESSED, value); }
    public int accentText() { return resolve(Color.ACCENT_TEXT); }
    public Theme accentText(int value) { return color(Color.ACCENT_TEXT, value); }
    public int inactiveAccent() { return resolve(Color.INACTIVE_ACCENT); }
    public Theme inactiveAccent(int value) { return color(Color.INACTIVE_ACCENT, value); }
    public int danger() { return resolve(Color.DANGER); }
    public Theme danger(int value) { return color(Color.DANGER, value); }
    public int warning() { return resolve(Color.WARNING); }
    public Theme warning(int value) { return color(Color.WARNING, value); }
    public int success() { return resolve(Color.SUCCESS); }
    public Theme success(int value) { return color(Color.SUCCESS, value); }
    public int selection() { return resolve(Color.SELECTION); }
    public Theme selection(int value) { return color(Color.SELECTION, value); }
    public int focus() { return resolve(Color.FOCUS); }
    public Theme focus(int value) { return color(Color.FOCUS, value); }
    public int scrollbar() { return resolve(Color.SCROLLBAR); }
    public Theme scrollbar(int value) { return color(Color.SCROLLBAR, value); }
    public int borderStrong() { return resolve(Color.BORDER_STRONG); }
    public Theme borderStrong(int value) { return color(Color.BORDER_STRONG, value); }
    public int inverse() { return resolve(Color.INVERSE); }
    public Theme inverse(int value) { return color(Color.INVERSE, value); }
    public int inverseText() { return resolve(Color.INVERSE_TEXT); }
    public Theme inverseText(int value) { return color(Color.INVERSE_TEXT, value); }

    public boolean isDark() { return dark; }
    public Theme dark(boolean value) {
        Theme copy = new Theme(this);
        copy.dark = value;
        return copy;
    }
    public boolean disableAutoDimming() { return disableAutoDimming; }
    public Theme disableAutoDimming(boolean value) {
        Theme copy = new Theme(this);
        copy.disableAutoDimming = value;
        return copy;
    }
    public float disabledOpacity() { return disabledOpacity; }
    public Theme disabledOpacity(float value) {
        Theme copy = new Theme(this);
        copy.disabledOpacity = value > 0 && value <= 1 ? value : .5f;
        return copy;
    }
    public float focusRingWidth() { return focusRingWidth; }
    public Theme focusRingWidth(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite focusRingWidth");
        Theme copy = new Theme(this);
        copy.focusRingWidth = value > 0 ? value : 2;
        return copy;
    }
    public float focusRingOffset() { return focusRingOffset; }
    public Theme focusRingOffset(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite focusRingOffset");
        Theme copy = new Theme(this);
        copy.focusRingOffset = value;
        return copy;
    }
    public float scrollbarWidth() { return scrollbarWidth; }
    public Theme scrollbarWidth(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite scrollbarWidth");
        Theme copy = new Theme(this);
        copy.scrollbarWidth = value > 0 ? value : 6;
        return copy;
    }
    public ScrollbarStyle scrollbarStyle() { return scrollbarStyle; }
    public Theme scrollbarStyle(ScrollbarStyle value) {
        Theme copy = new Theme(this);
        copy.scrollbarStyle = Objects.requireNonNull(value);
        return copy;
    }
    public float radius() { return radius; }
    public Theme radius(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite radius");
        Theme copy = new Theme(this);
        copy.radius = Math.max(0, value);
        return copy;
    }
    public float fontSize() { return fontSize; }
    public Theme fontSize(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite fontSize");
        Theme copy = new Theme(this);
        copy.fontSize = value > 0 ? value : 9;
        return copy;
    }
    public String font() { return font == null ? "" : font.toString(); }
    public Theme font(String value) {
        Theme copy = new Theme(this);
        copy.font = value.isEmpty() ? null : ResourceLocation.parse(value);
        return copy;
    }
    public float spacing() { return spacing; }
    public Theme spacing(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite spacing");
        Theme copy = new Theme(this);
        copy.spacing = value > 0 ? value : 4;
        return copy;
    }
    public Duration tooltipDelay() { return tooltipDelay; }
    public Theme tooltipDelay(Duration value) {
        Theme copy = new Theme(this);
        copy.tooltipDelay = Objects.requireNonNull(value);
        return copy;
    }
    public Duration tooltipWarm() { return tooltipWarm; }
    public Theme tooltipWarm(Duration value) {
        Theme copy = new Theme(this);
        copy.tooltipWarm = Objects.requireNonNull(value);
        return copy;
    }

    public float space(float units) { return spacing * units; }
    public float rem(float units) { return fontSize * units; }
    public float radiusBy(float delta) { return Math.max(0, radius + delta); }

    public Component applyFont(Component text) {
        if (font == null) return text;
        return Component.empty().withStyle(s -> s.withFont(font)).append(text);
    }

    private static int mix(int a, int b, float amount) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int left = a >>> shift & 255, right = b >>> shift & 255;
            result |= Math.round(left * (1 - amount) + right * amount) << shift;
        }
        return result;
    }

    private static int alpha(int color, float factor) {
        return color & 0xffffff | Math.min(255, Math.round((color >>> 24) * factor)) << 24;
    }

    /** Derive the whole accent palette. accent(int) changes just the base color. */
    public Theme withAccent(int value) {
        Theme copy = new Theme(this);
        int a = value | 0xff000000;
        int hover = dark ? mix(a, -1, .2f) : mix(a, 0xff000000, .12f);
        int luma = (299 * (a >> 16 & 255) + 587 * (a >> 8 & 255) + 114 * (a & 255)) / 1000;
        copy.colors.put(Color.ACCENT, a);
        copy.colors.put(Color.ACCENT_HOVER, hover);
        copy.colors.put(Color.ACCENT_PRESSED, mix(a, 0xff000000, dark ? .15f : .25f));
        copy.colors.put(Color.ACCENT_TEXT, luma > 165 ? 0xff18181b : -1);
        copy.colors.put(Color.SELECTION, alpha(a, dark ? .4f : .25f));
        copy.colors.put(Color.FOCUS, dark ? alpha(hover, .6f) : alpha(a, .55f));
        return copy;
    }

    /** Reapply preferences from the original values, preserving subsequent manual edits. */
    public Theme withPreferences(Preferences prefs) {
        Theme base = new Theme(this);
        base.followed = null;
        if (followed != null) {
            for (Color key : Color.values()) {
                if (!Objects.equals(colors.get(key), followed.to.colors.get(key))) continue;
                Integer original = followed.from.colors.get(key);
                if (original == null) base.colors.remove(key);
                else base.colors.put(key, original);
            }
            if (fontSize == followed.to.fontSize) base.fontSize = followed.from.fontSize;
        }
        Theme result = prefs.accent == null ? new Theme(base) : base.withAccent(prefs.accent);
        if (prefs.highContrast) {
            result.colors.put(Color.BORDER, mix(base.border(), base.text(), .45f));
            result.colors.put(Color.BORDER_STRONG, mix(base.borderStrong(), base.text(), .45f));
            result.colors.put(Color.TEXT_MUTED, mix(base.textMuted(), base.text(), .4f));
            result.colors.put(Color.FOCUS, result.focus() | 0xff000000);
            result.colors.put(Color.SCROLLBAR, alpha(base.scrollbar(), 1.6f));
        }
        if (prefs.textScale > 0) result = result.fontSize(base.fontSize * prefs.textScale);
        result.followed = new Followed(base, new Theme(result));
        return result;
    }

    public Theme inactive() {
        int a = inactiveAccent();
        if (a == 0) return this;
        Theme copy = new Theme(this);
        copy.colors.put(Color.ACCENT, a);
        copy.colors.put(Color.ACCENT_HOVER, a);
        copy.colors.put(Color.ACCENT_PRESSED, a);
        copy.colors.put(Color.SELECTION, a & 0xffffff | selection() & 0xff000000);
        return copy;
    }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Theme t)) return false;
        return colors.equals(t.colors) && dark == t.dark && disableAutoDimming == t.disableAutoDimming
                && disabledOpacity == t.disabledOpacity && focusRingWidth == t.focusRingWidth
                && Float.compare(focusRingOffset, t.focusRingOffset) == 0 && scrollbarWidth == t.scrollbarWidth
                && scrollbarStyle.equals(t.scrollbarStyle) && radius == t.radius && fontSize == t.fontSize
                && Objects.equals(font, t.font) && spacing == t.spacing && tooltipDelay.equals(t.tooltipDelay)
                && tooltipWarm.equals(t.tooltipWarm) && Objects.equals(followed, t.followed);
    }

    @Override public int hashCode() {
        return Objects.hash(colors, dark, disableAutoDimming, disabledOpacity, focusRingWidth, focusRingOffset,
                scrollbarWidth, scrollbarStyle, radius, fontSize, font, spacing, tooltipDelay, tooltipWarm, followed);
    }
}
