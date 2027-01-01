package top.wxwind.minego.style;

import top.wxwind.minego.layout.Insets;
import top.wxwind.minego.motion.Transition;

/** Immutable resolved target style. */
public record Style(Length width, Length height, Float minWidth, Float maxWidth, Float minHeight, Float maxHeight,
        Insets padding, Insets margin, Float gap, Integer columns, Float gapX, Float gapY, Float grow, Float shrink, Integer columnSpan, Integer rowSpan, java.util.List<Length> tracks,
        Float aspectRatio, Float left, Float right, Float top, Float bottom, Float hitSlop, Float lineHeight,
        Float fixedLineHeight, Float letterSpacing, Float baselineShift, Float caretWidth, Integer order,
        Integer rowStart, Integer columnStart, Integer maxLines, Integer tabSize, Integer caretColor, Integer
        placeholderColor, Integer selectionColor, Boolean wrap, Boolean reverse, Boolean autoFit, Boolean
        noWrap, Boolean breakAll, Length basis, Length repeatTrack, Align justifyItems, Justify alignContent,
        java.util.List<Length> rows, java.util.List<Length> autoRows, java.util.List<Length> autoColumns,
        Style.GridFlow autoFlow, Style.Position position, Style.Overflow overflow,
        Edges paddingEdges, Edges marginEdges, Edges hitEdges,
        Float insetStart, Float insetEnd,
        Integer zIndex, Integer textBackground,
        Align textAlign,
        Boolean bold, Boolean italic, Boolean underline, Boolean strikethrough, Boolean wrapReverse,
        Boolean invisible, Boolean singleLine, String ellipsis,
        Align align, Justify justify, Integer background,
        Integer borderColor, Float borderWidth, Float radius, Integer textColor, Float fontSize, Float opacity,
        Transform transform, Boolean clip, Style hover, Style pressed, Style focused, Style disabled, Style checked,
        Style enter, Style exit, Transition transition) {
    /** Partial overrides keep unspecified sides of the component's base style. */
    public record Edges(Float top,Float right,Float bottom,Float left,Float start,Float end) {
        static Edges merge(Edges base,Edges over) {
            if (base==null) return over;
            if (over==null) return base;
            return new Edges(over.top!=null?over.top:base.top,over.right!=null?over.right:base.right,
                    over.bottom!=null?over.bottom:base.bottom,over.left!=null?over.left:base.left,
                    over.start!=null?over.start:base.start,over.end!=null?over.end:base.end);
        }
        Insets apply(Insets original,boolean rtl) {
            Insets b=original==null?Insets.ZERO:original;
            Float l=rtl?end:start,r=rtl?start:end;
            return new Insets(top==null?b.top():top,r!=null?r:right==null?b.right():right,
                    bottom==null?b.bottom():bottom,l!=null?l:left==null?b.left():left);
        }
    }
    public Style directional(boolean rtl) {
        if (paddingEdges==null && marginEdges==null && insetStart==null && insetEnd==null) return this;
        Builder b=new Builder();
        b.merge(this);
        if (paddingEdges!=null) b.padding=paddingEdges.apply(padding,rtl);
        if (marginEdges!=null) b.margin=marginEdges.apply(margin,rtl);
        if (insetStart!=null) { if (rtl) b.right=insetStart; else b.left=insetStart; }
        if (insetEnd!=null) { if (rtl) b.left=insetEnd; else b.right=insetEnd; }
        b.paddingEdges=b.marginEdges=null;
        b.insetStart=b.insetEnd=null;
        return b.build();
    }
    public Insets hitInsets(boolean rtl) {
        Insets base=hitSlop==null?Insets.ZERO:Insets.all(hitSlop);
        return hitEdges==null?base:hitEdges.apply(base,rtl);
    }
    public enum GridFlow { ROW, COLUMN, ROW_DENSE, COLUMN_DENSE }
    public enum Position { RELATIVE, ABSOLUTE }
    public enum Overflow { VISIBLE, HIDDEN, SCROLL_X, SCROLL_Y, SCROLL }
    public static final Style EMPTY = new Builder().build();
    /** Base metrics use a spacing unit of four. Explicit styles are merged after this step. */
    public Style spaced(float factor) {
        if (factor == 1) return this;
        Builder result = new Builder();
        result.merge(this);
        result.padding = scaled(padding, factor);
        result.margin = scaled(margin, factor);
        if (gap != null) result.gap = gap * factor;
        if (gapX!=null) result.gapX=gapX*factor;
        if (gapY!=null) result.gapY=gapY*factor;
        if (tracks!=null) result.tracks=tracks.stream().map(l -> scaled(l,factor)).toList();
        result.width = scaled(width, factor);
        result.height = scaled(height, factor);
        result.minWidth = scaled(minWidth, factor);
        result.maxWidth = scaled(maxWidth, factor);
        result.minHeight = scaled(minHeight, factor);
        result.maxHeight = scaled(maxHeight, factor);
        return result.build();
    }
    private static Insets scaled(Insets in, float factor) {
        return in == null ? null : new Insets(in.top() * factor, in.right() * factor,
                in.bottom() * factor, in.left() * factor);
    }
    private static Length scaled(Length length, float factor) {
        return length != null && length.unit() == Length.Unit.PX && length.value() > 1
                ? Length.px(length.value() * factor) : length;
    }
    private static Float scaled(Float length, float factor) {
        if (length == null || length <= 1) return length;
        return length * factor;
    }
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
        return new Style(width, height, minWidth, maxWidth, minHeight, maxHeight, padding, margin, gap, columns, gapX, gapY, grow, shrink, columnSpan, rowSpan, tracks,
                aspectRatio, left, right, top, bottom, hitSlop, lineHeight, fixedLineHeight, letterSpacing,
                baselineShift, caretWidth, order, rowStart, columnStart, maxLines, tabSize, caretColor,
                placeholderColor, selectionColor, wrap, reverse, autoFit, noWrap, breakAll, basis, repeatTrack,
                justifyItems, alignContent, rows, autoRows, autoColumns, autoFlow, position, overflow,
                paddingEdges, marginEdges, hitEdges,
                insetStart, insetEnd,
                zIndex, textBackground,
                textAlign,
                bold, italic, underline, strikethrough, wrapReverse,
                invisible, singleLine, ellipsis,

                align, justify, background, borderColor, borderWidth, radius, textColor, fontSize, opacity,
                transform, clip, hover, pressed, focused, disabled, checked, enter, exit, transition);
    }
    public static final class Builder {
        Length width, height;
        Float minWidth, maxWidth, minHeight, maxHeight;
        Insets padding, margin;
        Float gap;
        Integer columns;
        Float gapX;
        Float gapY;
        Float grow;
        Float shrink;
        Integer columnSpan;
        Integer rowSpan;
        java.util.List<Length> tracks;
        Float aspectRatio;
        Float left;
        Float right;
        Float top;
        Float bottom;
        Float hitSlop;
        Float lineHeight;
        Float fixedLineHeight;
        Float letterSpacing;
        Float baselineShift;
        Float caretWidth;
        Integer order;
        Integer rowStart;
        Integer columnStart;
        Integer maxLines;
        Integer tabSize;
        Integer caretColor;
        Integer placeholderColor;
        Integer selectionColor;
        Boolean wrap;
        Boolean reverse;
        Boolean autoFit;
        Boolean noWrap;
        Boolean breakAll;
        Length basis;
        Length repeatTrack;
        Align justifyItems;
        Justify alignContent;
        java.util.List<Length> rows;
        java.util.List<Length> autoRows;
        java.util.List<Length> autoColumns;
        Style.GridFlow autoFlow;
        Style.Position position;
        Style.Overflow overflow;
        Edges paddingEdges, marginEdges, hitEdges;
        Float insetStart, insetEnd;
        Integer zIndex, textBackground;
        Align textAlign;
        Boolean bold, italic, underline, strikethrough, wrapReverse, invisible, singleLine;
        String ellipsis;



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
            if (s.gapX!=null) gapX=s.gapX;
            if (s.gapY!=null) gapY=s.gapY;
            if (s.grow!=null) grow=s.grow;
            if (s.shrink!=null) shrink=s.shrink;
            if (s.columnSpan!=null) columnSpan=s.columnSpan;
            if (s.rowSpan!=null) rowSpan=s.rowSpan;
            if (s.aspectRatio!=null) aspectRatio=s.aspectRatio;
            if (s.left!=null) left=s.left;
            if (s.right!=null) right=s.right;
            if (s.top!=null) top=s.top;
            if (s.bottom!=null) bottom=s.bottom;
            if (s.hitSlop!=null) hitSlop=s.hitSlop;
            if (s.lineHeight!=null) lineHeight=s.lineHeight;
            if (s.fixedLineHeight!=null) fixedLineHeight=s.fixedLineHeight;
            if (s.letterSpacing!=null) letterSpacing=s.letterSpacing;
            if (s.baselineShift!=null) baselineShift=s.baselineShift;
            if (s.caretWidth!=null) caretWidth=s.caretWidth;
            if (s.order!=null) order=s.order;
            if (s.rowStart!=null) rowStart=s.rowStart;
            if (s.columnStart!=null) columnStart=s.columnStart;
            if (s.maxLines!=null) maxLines=s.maxLines;
            if (s.tabSize!=null) tabSize=s.tabSize;
            if (s.caretColor!=null) caretColor=s.caretColor;
            if (s.placeholderColor!=null) placeholderColor=s.placeholderColor;
            if (s.selectionColor!=null) selectionColor=s.selectionColor;
            if (s.wrap!=null) wrap=s.wrap;
            if (s.reverse!=null) reverse=s.reverse;
            if (s.autoFit!=null) autoFit=s.autoFit;
            if (s.noWrap!=null) noWrap=s.noWrap;
            if (s.breakAll!=null) breakAll=s.breakAll;
            if (s.basis!=null) basis=s.basis;
            if (s.repeatTrack!=null) repeatTrack=s.repeatTrack;
            if (s.justifyItems!=null) justifyItems=s.justifyItems;
            if (s.alignContent!=null) alignContent=s.alignContent;
            if (s.rows!=null) rows=s.rows;
            if (s.autoRows!=null) autoRows=s.autoRows;
            if (s.autoColumns!=null) autoColumns=s.autoColumns;
            if (s.autoFlow!=null) autoFlow=s.autoFlow;
            if (s.position!=null) position=s.position;
            if (s.overflow!=null) overflow=s.overflow;
            if (s.padding!=null) paddingEdges=null;
            if (s.margin!=null) marginEdges=null;
            if (s.hitSlop!=null) hitEdges=null;
            paddingEdges=Edges.merge(paddingEdges,s.paddingEdges);
            marginEdges=Edges.merge(marginEdges,s.marginEdges);
            hitEdges=Edges.merge(hitEdges,s.hitEdges);
            if (s.insetStart!=null) insetStart=s.insetStart;
            if (s.insetEnd!=null) insetEnd=s.insetEnd;
            if (s.zIndex!=null) zIndex=s.zIndex;
            if (s.textBackground!=null) textBackground=s.textBackground;
            if (s.textAlign!=null) textAlign=s.textAlign;
            if (s.bold!=null) bold=s.bold;
            if (s.italic!=null) italic=s.italic;
            if (s.underline!=null) underline=s.underline;
            if (s.strikethrough!=null) strikethrough=s.strikethrough;
            if (s.invisible!=null) invisible=s.invisible;
            if (s.singleLine!=null) singleLine=s.singleLine;
            if (s.ellipsis!=null) ellipsis=s.ellipsis;
            if (s.wrapReverse!=null) wrapReverse=s.wrapReverse;

            if (s.tracks!=null) tracks=s.tracks;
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
            return new Style(width, height, minWidth, maxWidth, minHeight, maxHeight, padding, margin, gap, columns, gapX, gapY, grow, shrink, columnSpan, rowSpan, tracks,
                aspectRatio, left, right, top, bottom, hitSlop, lineHeight, fixedLineHeight, letterSpacing,
                baselineShift, caretWidth, order, rowStart, columnStart, maxLines, tabSize, caretColor,
                placeholderColor, selectionColor, wrap, reverse, autoFit, noWrap, breakAll, basis, repeatTrack,
                justifyItems, alignContent, rows, autoRows, autoColumns, autoFlow, position, overflow,
                paddingEdges, marginEdges, hitEdges,
                insetStart, insetEnd,
                zIndex, textBackground,
                textAlign,
                bold, italic, underline, strikethrough, wrapReverse,
                invisible, singleLine, ellipsis,

                    align, justify, background, borderColor, borderWidth, radius, textColor, fontSize, opacity,
                    transform, clip, hover, pressed, focused, disabled, checked, enter, exit, transition);
        }
    }
}
