package top.wxwind.minego.widget;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.style.*;

/** A continuous, stepped or two-thumb horizontal slider. */
public final class Slider extends Node {
    private final Signal<Double> first, second;
    private final double min, max, step;
    private boolean upper;
    public Slider(Signal<Double> first, Signal<Double> second, double min, double max, double step) {
        if (!(min < max && Double.isFinite(max-min) && step >= 0 && Double.isFinite(step)))
            throw new IllegalArgumentException("Invalid slider range");
        this.first = first;
        this.second = second;
        this.min = min;
        this.max = max;
        this.step = step;
        baseStyle(S.size(120, 14));
        focusable(true).role(Semantics.Role.SLIDER).step(step);
        value(() -> Component.literal(first.get() + (second == null ? "" : " – " + second.get())));
        onPointer(e -> {
            if (e.button() != 0 || e.kind() != PointerKind.PRESS && e.kind() != PointerKind.MOVE) return;
            double f = Math.clamp((e.x()-5)/Math.max(1, bounds().width()-10), 0, 1);
            double target = min + (rtl() ? 1-f : f)*(max-min);
            if (e.kind() == PointerKind.PRESS && second != null)
                upper = Math.abs(second.peek()-target) < Math.abs(first.peek()-target)
                        || Objects.equals(first.peek(), second.peek()) && target > first.peek();
            setValue(target);
        });
    }
    private Signal<Double> active() { return upper ? second : first; }
    private void setValue(double v) {
        if (step > 0 && v > min && v < max)
            v = java.math.BigDecimal.valueOf(step).multiply(java.math.BigDecimal.valueOf(Math.round((v-min)/step)))
                    .add(java.math.BigDecimal.valueOf(min)).doubleValue();
        v = Math.clamp(v, min, max);
        if (second != null) v = upper ? Math.max(first.peek(), v) : Math.min(second.peek(), v);
        if (active().peek() != v) { active().set(v); setChanged(); repaint(); }
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 32 && second != null) { upper = !upper; repaint(); return true; }
        double d = step == 0 ? (max-min)/100 : step;
        switch (key) {
            case 268 -> setValue(min);
            case 269 -> setValue(max);
            case 262, 263 -> setValue(active().peek() + ((key == 262) != rtl() ? d : -d));
            case 264, 265 -> setValue(active().peek() + (key == 265 ? d : -d));
            case 266, 267 -> setValue(active().peek() + (key == 266 ? d*10 : -d*10));
            default -> { return false; }
        }
        return true;
    }
    private float x(double value) {
        float f = (float)Math.clamp((value-min)/(max-min), 0, 1);
        return bounds().x()+5+(rtl()?1-f:f)*Math.max(0,bounds().width()-10);
    }
    @Override protected void paintSelf(PaintContext c) {
        float y = bounds().y()+bounds().height()/2;
        float a = x(first.peek()), b = x(second == null ? min : second.peek());
        c.fill(new Rect(bounds().x(),y-2,bounds().width(),4),theme().border(),2);
        c.fill(new Rect(Math.min(a,b),y-2,Math.abs(a-b),4),theme().accent(),2);
        c.fill(new Rect(a-5,y-5,10,10),upper ? theme().muted() : theme().accent(),5);
        if (second != null) c.fill(new Rect(b-5,y-5,10,10),upper ? theme().accent() : theme().muted(),5);
    }
}
