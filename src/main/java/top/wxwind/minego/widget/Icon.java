package top.wxwind.minego.widget;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.motion.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.render.Svg;
import top.wxwind.minego.style.Align;

/** A monochrome resource-pack mask, or a scalable application painter. */
public final class Icon extends Node {
    @FunctionalInterface public interface Glyph { void draw(PaintContext c, Rect square, int tint); }
    private Glyph glyph, previous;
    private ContentTransition transition;
    private AnimatedFloat fade;
    public Icon(Supplier<Glyph> source) {
        if (parent() instanceof Container container && (container.flow()==Flow.ROW || container.flow()==Flow.COLUMN))
            alignSelf(Align.CENTER);
        semantics(new Semantics(Semantics.Role.IMAGE, null, null, false, false));
        new Binding<>(owner(), source, next -> {
            if (transition != null && glyph != null) {
                previous = glyph;
                fade.jump(0);
                fade.animate(1, transition.animation());
            }
            glyph = next;
            repaint();
        });
    }
    public Icon contentTransition(ContentTransition value) {
        if (fade == null) inViewScope(() -> fade = owner().own(new AnimatedFloat(1, Animations.SMOOTH)));
        transition = value;
        if (value == null) previous = null;
        return this;
    }
    public static Glyph texture(ResourceLocation id, int size) {
        if (size <= 0) throw new IllegalArgumentException("Invalid icon resolution");
        return id == null ? null : (c, r, color) -> c.tintedImage(id, r, size, size, color);
    }
    private record Vector(Svg svg) implements Glyph {
        @Override public void draw(PaintContext c,Rect r,int tint) { svg.paintIcon(c,r,tint); }
    }
    public static Glyph svg(Svg value) { return value==null?null:new Vector(value); }
    @Override protected Size measureContent(Constraints c) {
        float size = inheritedFontSize();
        return new Size(c.width(size), c.height(size));
    }
    public Rect square() {
        Rect r = bounds();
        float size = Math.min(r.width(), r.height());
        return new Rect(r.x() + (r.width() - size) / 2, r.y() + (r.height() - size) / 2, size, size);
    }
    private void drawGlyph(PaintContext c, Glyph g, float opacity) {
        if (g == null || opacity <= 0) return;
        c.pushOpacity(opacity);
        try {
            if (g instanceof Vector v) v.svg.forTheme(theme().isDark()).paintIcon(c,square(),inheritedTextColor());
            else g.draw(c,square(),inheritedTextColor());
        }
        finally { c.popOpacity(); }
    }
    @Override protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        float f = previous == null ? 1 : fade.peek();
        drawGlyph(c, previous, 1 - f);
        drawGlyph(c, glyph, f);
        if (f >= 1) previous = null;
    }
}
