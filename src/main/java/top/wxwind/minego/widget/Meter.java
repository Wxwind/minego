package top.wxwind.minego.widget;

import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.style.*;

public final class Meter extends Node {
    private final double low, high;
    private double current;
    private DoubleFunction<Integer> colors;
    public Meter(Supplier<? extends Number> value, double low, double high) {
        if (!(low < high && Double.isFinite(high-low))) throw new IllegalArgumentException("Invalid meter bounds");
        this.low = low;
        this.high = high;
        baseStyle(S.size(100, 6));
        role(Semantics.Role.PROGRESS);
        new Binding<>(owner(), value, v -> {
            double d = v.doubleValue();
            current = Double.isFinite(d) ? Math.clamp(d, low, high) : low;
            value(Component.literal(Math.round(fraction()*100) + "%"));
            repaint();
        });
    }
    public Meter levels(DoubleFunction<Integer> colors) { this.colors = colors; repaint(); return this; }
    public double fraction() { return (current-low)/(high-low); }
    @Override protected void paintSelf(PaintContext c) {
        Rect r = bounds();
        float width = (float)(fraction()*r.width());
        c.fill(r, theme().surface(), r.height()/2);
        if (width > 0) c.fill(new Rect(rtl() ? r.right()-width : r.x(), r.y(), width, r.height()),
                colors == null ? drawnTheme().accent() : colors.apply(current), Math.min(width, r.height())/2);
    }
}
