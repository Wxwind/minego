package top.wxwind.minego.style;

/** Immutable local palette. Dimensions are in logical Minecraft GUI pixels. */
public record Theme(int background, int surface, int hover, int pressed, int text, int muted,
                    int border, int accent, int onAccent, float fontSize, float spacing) {
    public static final Theme LIGHT = new Theme(0xfffaf7ef, 0xffe9e2d5, 0xfff1eadd, 0xffd8cdbb,
            0xff30281e, 0xff5c5145, 0xffb9ac95, 0xff78945c, 0xffffffff, 9, 4);
    public static final Theme DARK = new Theme(0xff1e2227, 0xff333a42, 0xff414b55, 0xff262d34,
            0xfff2f5f7, 0xffb8c3ce, 0xff596775, 0xff95ca87, 0xff102510, 9, 4);
    public Theme {
        if (!(fontSize > 0 && spacing >= 0 && Float.isFinite(fontSize + spacing)))
            throw new IllegalArgumentException("Invalid theme metrics");
    }
    public Theme metrics(float size, float gap) {
        return new Theme(background, surface, hover, pressed, text, muted, border, accent, onAccent, size, gap);
    }
}
