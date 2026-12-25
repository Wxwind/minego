package top.wxwind.minego.style;

import top.wxwind.minego.layout.Insets;
import top.wxwind.minego.motion.Transition;

/** Immutable resolved target style. */
public record Style(Length width, Length height, Float minWidth, Float maxWidth, Float minHeight, Float maxHeight,
        Insets padding, Insets margin, Float gap, Integer columns, Align align, Justify justify, Integer background,
        Integer borderColor, Float borderWidth, Float radius, Integer textColor, Float fontSize, Float opacity,
        Transform transform, Boolean clip, Style hover, Style pressed, Style focused, Style disabled, Style checked,
        Style enter, Style exit, Transition transition) {
    public static final Style EMPTY = new Builder().build();
    public Style merge(Style over) {
        if (over == null)
            return this;
        Builder b = new Builder();
        b.merge(this);
        b.merge(over);
        return b.build();
    }
    public Style interaction(boolean hovered, boolean pressed, boolean focused, boolean enabled, boolean checked) {
        Style value = this;
        if (hovered)
            value = value.merge(hover);
        if (pressed)
            value = value.merge(this.pressed);
        if (focused)
            value = value.merge(this.focused);
        if (checked)
            value = value.merge(this.checked);
        if (!enabled)
            value = value.merge(disabled);
        return value;
    }
    public Style presentation(Integer background, Integer borderColor, Integer textColor, Float borderWidth,
            Float radius, Float opacity, Transform transform, Length width, Length height) {
        return new Style(width, height, minWidth, maxWidth, minHeight, maxHeight, padding, margin, gap, columns,
                align, justify, background, borderColor, borderWidth, radius, textColor, fontSize, opacity,
                transform, clip, hover, pressed, focused, disabled, checked, enter, exit, transition);
    }
    public static final class Builder {
        Length width, height;
        Float minWidth, maxWidth, minHeight, maxHeight;
        Insets padding, margin;
        Float gap;
        Integer columns;
        Align align;
        Justify justify;
        Integer background, borderColor, textColor;
        Float borderWidth, radius, fontSize, opacity;
        Transform transform;
        Boolean clip;
        Style hover, pressed, focused, disabled, checked, enter, exit;
        Transition transition;
        public void merge(Style s) {
            if (s == null)
                return;
            if (s.width != null)
                width = s.width;
            if (s.height != null)
                height = s.height;
            if (s.minWidth != null)
                minWidth = s.minWidth;
            if (s.maxWidth != null)
                maxWidth = s.maxWidth;
            if (s.minHeight != null)
                minHeight = s.minHeight;
            if (s.maxHeight != null)
                maxHeight = s.maxHeight;
            if (s.padding != null)
                padding = s.padding;
            if (s.margin != null)
                margin = s.margin;
            if (s.gap != null)
                gap = s.gap;
            if (s.columns != null)
                columns = s.columns;
            if (s.align != null)
                align = s.align;
            if (s.justify != null)
                justify = s.justify;
            if (s.background != null)
                background = s.background;
            if (s.borderColor != null)
                borderColor = s.borderColor;
            if (s.borderWidth != null)
                borderWidth = s.borderWidth;
            if (s.radius != null)
                radius = s.radius;
            if (s.textColor != null)
                textColor = s.textColor;
            if (s.fontSize != null)
                fontSize = s.fontSize;
            if (s.opacity != null)
                opacity = s.opacity;
            if (s.transform != null)
                transform = s.transform;
            if (s.clip != null)
                clip = s.clip;
            if (s.hover != null)
                hover = s.hover;
            if (s.pressed != null)
                pressed = s.pressed;
            if (s.focused != null)
                focused = s.focused;
            if (s.disabled != null)
                disabled = s.disabled;
            if (s.checked != null)
                checked = s.checked;
            if (s.enter != null)
                enter = s.enter;
            if (s.exit != null)
                exit = s.exit;
            if (s.transition != null)
                transition = s.transition;
        }
        public Style build() {
            return new Style(width, height, minWidth, maxWidth, minHeight, maxHeight, padding, margin, gap, columns,
                    align, justify, background, borderColor, borderWidth, radius, textColor, fontSize, opacity,
                    transform, clip, hover, pressed, focused, disabled, checked, enter, exit, transition);
        }
    }
}
