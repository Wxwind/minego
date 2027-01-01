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
        return b -> { b.padding=Insets.all(v); b.paddingEdges=null; };
    }
    public static Attr padding(float vertical, float horizontal) {
        return b -> { b.padding=Insets.symmetric(vertical, horizontal); b.paddingEdges=null; };
    }
    public static Attr margin(Insets value) {
        return b -> { b.margin=value; b.marginEdges=null; };
    }
    public static Attr margin(float v) {
        return b -> { b.margin=Insets.all(v); b.marginEdges=null; };
    }
    public static Attr aspectRatio(float value) { return b -> b.aspectRatio=value; }
    public static Attr left(float value) { return b -> b.left=value; }
    public static Attr right(float value) { return b -> b.right=value; }
    public static Attr top(float value) { return b -> b.top=value; }
    public static Attr bottom(float value) { return b -> b.bottom=value; }
    public static Attr hitSlop(float value) { return b -> { b.hitSlop=value; b.hitEdges=null; }; }
    public static Attr lineHeight(float value) { return b -> b.lineHeight=value; }
    public static Attr fixedLineHeight(float value) { return b -> b.fixedLineHeight=value; }
    public static Attr letterSpacing(float value) { return b -> b.letterSpacing=value; }
    public static Attr baselineShift(float value) { return b -> b.baselineShift=value; }
    public static Attr caretWidth(float value) { return b -> b.caretWidth=value; }
    public static Attr order(int value) { return b -> b.order=value; }
    public static Attr rowStart(int value) { return b -> b.rowStart=value; }
    public static Attr columnStart(int value) { return b -> b.columnStart=value; }
    public static Attr maxLines(int value) { return b -> b.maxLines=value; }
    public static Attr tabSize(int value) { return b -> b.tabSize=value; }
    public static Attr caretColor(int value) { return b -> b.caretColor=value; }
    public static Attr placeholderColor(int value) { return b -> b.placeholderColor=value; }
    public static Attr selectionColor(int value) { return b -> b.selectionColor=value; }
    public static Attr wrap(boolean value) { return b -> b.wrap=value; }
    public static Attr reverse(boolean value) { return b -> b.reverse=value; }
    public static Attr noWrap(boolean value) { return b -> b.noWrap=value; }
    public static Attr breakAll(boolean value) { return b -> b.breakAll=value; }
    public static Attr basis(Length value) { return b -> b.basis=value; }
    public static Attr justifyItems(Align value) { return b -> b.justifyItems=value; }
    public static Attr alignContent(Justify value) { return b -> b.alignContent=value; }
    public static Attr rows(Length... value) { return b -> b.rows=java.util.List.of(value); }
    public static Attr autoRows(Length... value) { return b -> b.autoRows=java.util.List.of(value); }
    public static Attr autoColumns(Length... value) { return b -> b.autoColumns=java.util.List.of(value); }
    public static Attr autoFlow(Style.GridFlow value) { return b -> b.autoFlow=value; }
    public static Attr position(Style.Position value) { return b -> b.position=value; }
    public static Attr overflow(Style.Overflow value) { return b -> b.overflow=value; }
    public static Attr repeatAutoFill(Length track) { return b -> { b.repeatTrack=track; b.autoFit=false; }; }
    public static Attr repeatAutoFit(Length track) { return b -> { b.repeatTrack=track; b.autoFit=true; }; }
    public static Attr tracks(Length... values) {
        var tracks=java.util.List.of(values);
        if (tracks.isEmpty()) throw new IllegalArgumentException("Empty tracks");
        return b -> b.tracks=tracks;
    }
    public static Attr repeat(int count,Length value) {
        if (count<=0) throw new IllegalArgumentException("Positive count required");
        return b -> b.tracks=java.util.Collections.nCopies(count,value);
    }
    public static Attr columnSpan(int n) { return b -> b.columnSpan=Math.max(1,n); }
    public static Attr rowSpan(int n) { return b -> b.rowSpan=Math.max(1,n); }
    public static Attr gapX(float v) { return b -> b.gapX=v; }
    public static Attr gapY(float v) { return b -> b.gapY=v; }
    public static Attr grow(float n) { return b -> b.grow=Math.max(0,n); }
    public static Attr shrink(float n) { return b -> b.shrink=Math.max(0,n); }
    public static Attr noShrink(boolean v) { return shrink(v?0:1); }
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
    public static Attr paddingTop(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(v,null,null,null,null,null));
    }
    public static Attr paddingRight(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(null,v,null,null,null,null));
    }
    public static Attr paddingBottom(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(null,null,v,null,null,null));
    }
    public static Attr paddingLeft(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(null,null,null,v,null,null));
    }
    public static Attr paddingStart(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(null,null,null,null,v,null));
    }
    public static Attr paddingEnd(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(null,null,null,null,null,v));
    }
    public static Attr paddingX(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(null,v,null,v,null,null));
    }
    public static Attr paddingY(float v) {
        return b -> b.paddingEdges=Style.Edges.merge(b.paddingEdges,new Style.Edges(v,null,v,null,null,null));
    }
    public static Attr marginTop(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(v,null,null,null,null,null));
    }
    public static Attr marginRight(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(null,v,null,null,null,null));
    }
    public static Attr marginBottom(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(null,null,v,null,null,null));
    }
    public static Attr marginLeft(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(null,null,null,v,null,null));
    }
    public static Attr marginStart(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(null,null,null,null,v,null));
    }
    public static Attr marginEnd(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(null,null,null,null,null,v));
    }
    public static Attr marginX(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(null,v,null,v,null,null));
    }
    public static Attr marginY(float v) {
        return b -> b.marginEdges=Style.Edges.merge(b.marginEdges,new Style.Edges(v,null,v,null,null,null));
    }
    public static Attr hitSlopTop(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(v,null,null,null,null,null));
    }
    public static Attr hitSlopRight(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(null,v,null,null,null,null));
    }
    public static Attr hitSlopBottom(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(null,null,v,null,null,null));
    }
    public static Attr hitSlopLeft(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(null,null,null,v,null,null));
    }
    public static Attr hitSlopStart(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(null,null,null,null,v,null));
    }
    public static Attr hitSlopEnd(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(null,null,null,null,null,v));
    }
    public static Attr hitSlopX(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(null,v,null,v,null,null));
    }
    public static Attr hitSlopY(float v) {
        return b -> b.hitEdges=Style.Edges.merge(b.hitEdges,new Style.Edges(v,null,v,null,null,null));
    }
    public static Attr insetStart(float value) { return b -> b.insetStart=value; }
    public static Attr insetEnd(float value) { return b -> b.insetEnd=value; }
    public static Attr zIndex(int value) { return b -> b.zIndex=value; }
    public static Attr textBackground(int value) { return b -> b.textBackground=value; }
    public static Attr textAlign(Align value) { return b -> b.textAlign=value; }
    public static Attr bold(boolean value) { return b -> b.bold=value; }
    public static Attr italic(boolean value) { return b -> b.italic=value; }
    public static Attr underline(boolean value) { return b -> b.underline=value; }
    public static Attr strikethrough(boolean value) { return b -> b.strikethrough=value; }
    public static Attr wrapReverse(boolean value) { return b -> { b.wrapReverse=value; if (value) b.wrap=true; }; }
    public static Attr invisible(boolean value) { return b -> b.invisible=value; }
    public static Attr ellipsis(String value) { return b -> b.ellipsis=value; }
    public static Attr singleLine() { return singleLine(true); }
    public static Attr singleLine(boolean value) { return b -> b.singleLine=value; }
    public static Attr when(boolean test,Attr... values) {
        return b -> { if (test) for (Attr value:values) if (value!=null) value.apply(b); };
    }
}
