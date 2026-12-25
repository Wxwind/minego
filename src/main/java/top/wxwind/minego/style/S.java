package top.wxwind.minego.style;

import top.wxwind.minego.layout.Insets;
import top.wxwind.minego.motion.Transition;

public final class S {
    private S() {}
    public static Style of(Attr... attrs) {
        Style.Builder b = new Style.Builder();
        for (Attr a : attrs)
            if (a != null)
                a.apply(b);
        return b.build();
    }
    public static Attr bundle(Style s) {
        return b -> b.merge(s);
    }
    public static Attr width(float v) {
        return width(Length.px(v));
    }
    public static Attr width(Length v) {
        return b -> b.width = v;
    }
    public static Attr height(float v) {
        return height(Length.px(v));
    }
    public static Attr height(Length v) {
        return b -> b.height = v;
    }
    public static Attr size(float w, float h) {
        return b -> {
            b.width = Length.px(w);
            b.height = Length.px(h);
        };
    }
    public static Attr minWidth(float v) {
        return b -> b.minWidth = v;
    }
    public static Attr maxWidth(float v) {
        return b -> b.maxWidth = v;
    }
    public static Attr minHeight(float v) {
        return b -> b.minHeight = v;
    }
    public static Attr maxHeight(float v) {
        return b -> b.maxHeight = v;
    }
    public static Attr padding(float v) {
        return b -> b.padding = Insets.all(v);
    }
    public static Attr padding(float vertical, float horizontal) {
        return b -> b.padding = Insets.symmetric(vertical, horizontal);
    }
    public static Attr margin(Insets value) {
        return b -> b.margin = value;
    }
    public static Attr margin(float v) {
        return b -> b.margin = Insets.all(v);
    }
    public static Attr gap(float v) {
        return b -> b.gap = v;
    }
    public static Attr columns(int v) {
        return b -> b.columns = Math.max(1, v);
    }
    public static Attr align(Align v) {
        return b -> b.align = v;
    }
    public static Attr justify(Justify v) {
        return b -> b.justify = v;
    }
    public static Attr background(int v) {
        return b -> b.background = v;
    }
    public static Attr border(float w, int c) {
        return b -> {
            b.borderWidth = w;
            b.borderColor = c;
        };
    }
    public static Attr radius(float v) {
        return b -> b.radius = v;
    }
    public static Attr textColor(int v) {
        return b -> b.textColor = v;
    }
    public static Attr fontSize(float v) {
        return b -> b.fontSize = v;
    }
    public static Attr opacity(float v) {
        return b -> b.opacity = Math.max(0, Math.min(1, v));
    }
    public static Attr clip(boolean v) {
        return b -> b.clip = v;
    }
    public static Attr pose(Transform v) {
        return b -> b.transform = v;
    }
    public static Attr x(float v) {
        return b -> b.transform = (b.transform == null ? Transform.IDENTITY : b.transform).withX(v);
    }
    public static Attr y(float v) {
        return b -> b.transform = (b.transform == null ? Transform.IDENTITY : b.transform).withY(v);
    }
    public static Attr scale(float v) {
        return b -> b.transform = (b.transform == null ? Transform.IDENTITY : b.transform).withScale(v);
    }
    public static Attr rotate(float v) {
        return b -> b.transform = (b.transform == null ? Transform.IDENTITY : b.transform).withRotate(v);
    }
    public static Attr hover(Attr... v) {
        return b -> b.hover = of(v);
    }
    public static Attr pressed(Attr... v) {
        return b -> b.pressed = of(v);
    }
    public static Attr focused(Attr... v) {
        return b -> b.focused = of(v);
    }
    public static Attr disabled(Attr... v) {
        return b -> b.disabled = of(v);
    }
    public static Attr checked(Attr... v) {
        return b -> b.checked = of(v);
    }
    public static Attr enter(Attr... v) {
        return b -> b.enter = of(v);
    }
    public static Attr exit(Attr... v) {
        return b -> b.exit = of(v);
    }
    public static Attr animate(Transition v) {
        return b -> b.transition = v;
    }
}
