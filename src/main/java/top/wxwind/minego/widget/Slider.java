package top.wxwind.minego.widget;

import java.util.*;
import top.wxwind.minego.Ui;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.style.*;

/** A continuous, stepped or two-thumb horizontal slider. */
public final class Slider extends Container {
    private final Signal<Double> first, second;
    private double min,max,largeStep;
    private final double step;
    private boolean vertical;
    private boolean upper, joined;
    private Node low, high;
    private double increment;
    private float pressX;
    private final boolean plain;
    public Slider(Signal<Double> first, Signal<Double> second, double min, double max, double step) {
        this(first,second,min,max,step,false);
    }
    public Slider(Signal<Double> first, Signal<Double> second, double min, double max, double step,boolean plain) {
        super(Flow.BOX);
        if (!(min < max && Double.isFinite(max-min) && step >= 0 && Double.isFinite(step)))
            throw new IllegalArgumentException("Invalid slider range");
        this.first = first;
        this.second = second;
        this.min = min;
        this.max = max;
        this.step = step;
        this.plain=plain;
        if (!plain) baseStyle(S.size(120, 14));
        increment = step > 0 ? step : (max-min)/(second == null && !plain ? 20 : 100);
        if (second == null) focusable(true).role(Semantics.Role.SLIDER).step(increment);
        else {
            children(() -> {
                low = knob(false, first);
                high = knob(true, second);
            });
            new top.wxwind.minego.reactive.Binding<>(owner(), () -> List.of(first.get(), second.get()), v -> relayout());
        }
        value(() -> Component.literal(first.get() + (second == null ? "" : " – " + second.get())));
        onPointer(e -> {
            if (e.button() != 0 || e.kind() != PointerKind.PRESS && e.kind() != PointerKind.MOVE) return;
            Insets pad=style().padding()==null?Insets.ZERO:style().padding();
            double f=vertical ? (e.y()-pad.top())/Math.max(1,bounds().height()-pad.vertical())
                    : plain ? (e.x()-pad.left())/Math.max(1,bounds().width()-pad.horizontal())
                    : (e.x()-5)/Math.max(1,bounds().width()-10);
            f=Math.clamp(f,0,1);
            double target = this.min + (vertical || rtl() ? 1-f : f)*(this.max-this.min);
            if (second != null) {
                if (e.kind() == PointerKind.PRESS) {
                    pressX = e.x();
                    joined = Objects.equals(first.peek(),second.peek()) && Math.abs(e.x()+bounds().x()-x(first.peek())) <= 5;
                    upper = joined || target > second.peek() || Math.abs(second.peek()-target) < Math.abs(first.peek()-target);
                    (upper ? high : low).focus();
                }
                if (joined) {
                    if (e.x() == pressX) return;
                    joined = false;
                    upper = (e.x() > pressX) != rtl();
                    (upper ? high : low).focus();
                }
            }
            setValue(target);
        });
    }
    public Slider orientation(Orientation orientation) {
        if (!plain || orientation==Orientation.BOTH) throw new IllegalArgumentException("Expected a single base slider axis");
        vertical=orientation==Orientation.VERTICAL;
        return this;
    }
    public Slider largeStep(double n) {
        if (n<0 || !Double.isFinite(n)) throw new IllegalArgumentException("Invalid large step");
        largeStep=n;
        return this;
    }
    public Slider range(java.util.function.DoubleSupplier lower,java.util.function.DoubleSupplier upper) {
        new top.wxwind.minego.reactive.Binding<>(owner(),() -> List.of(lower.getAsDouble(),upper.getAsDouble()),v -> {
            double lo=v.getFirst(),hi=v.getLast();
            if (!(lo<hi && Double.isFinite(hi-lo))) throw new IllegalArgumentException("Invalid slider range");
            min=lo; max=hi;
            increment=step>0?step:(max-min)/(plain || second!=null?100:20);
            step(increment);
            repaint();
        });
        return this;
    }
    private Node knob(boolean top, Signal<Double> value) {
        return Ui.box().focusable(true).passThrough(true).role(Semantics.Role.SLIDER)
                .label(Component.literal(top ? "maximum" : "minimum")).step(increment)
                .value(() -> Component.literal(value.get().toString()))
                .onFocus(on -> { if (on) { upper = top; repaint(); } });
    }
    @Override protected void arrangeChildren(Rect area) {
        if (second == null) { super.arrangeChildren(area); return; }
        low.arrange(new Rect(x(first.peek())-5,area.y(),10,area.height()));
        high.arrange(new Rect(x(second.peek())-5,area.y(),10,area.height()));
    }
    private Signal<Double> active() { return upper ? second : first; }
    private void setValue(double v) {
        v = Math.clamp(v,min,max);
        if (step > 0) {
            long last = (long)Math.floor((max-min)/step+1e-9);
            long tick = Math.min(Math.round((v-min)/step),last);
            v = java.math.BigDecimal.valueOf(step).multiply(java.math.BigDecimal.valueOf(tick))
                    .add(java.math.BigDecimal.valueOf(min)).doubleValue();
        }
        v = Math.clamp(v, min, max);
        if (second != null) v = upper ? Math.max(first.peek(), v) : Math.min(second.peek(), v);
        if (active().peek() != v) { active().set(v); setChanged(); repaint(); }
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (modifiers != 0 || second != null && (key == 266 || key == 267)) return false;
        double d = increment;
        double page = largeStep>0?largeStep:(max-min)/(plain?10:5);
        if (step > 0 && largeStep==0) page = step*Math.max(1,Math.round(page/step));
        switch (key) {
            case 268 -> setValue(min);
            case 269 -> setValue(max);
            case 262, 263 -> setValue(active().peek() + ((key == 262) != (!vertical && rtl()) ? d : -d));
            case 264, 265 -> setValue(active().peek() + (key == 265 ? d : -d));
            case 266, 267 -> setValue(active().peek() + (key == 266 ? page : -page));
            default -> { return false; }
        }
        return true;
    }
    private float x(double value) {
        float f = (float)Math.clamp((value-min)/(max-min), 0, 1);
        return bounds().x()+5+(rtl()?1-f:f)*Math.max(0,bounds().width()-10);
    }
    @Override protected void paintSelf(PaintContext c) {
        if (plain) { super.paintSelf(c); return; }
        float y = bounds().y()+bounds().height()/2;
        float a = x(first.peek()), b = x(second == null ? min : second.peek());
        c.fill(new Rect(bounds().x(),y-2,bounds().width(),4),theme().border(),2);
        c.fill(new Rect(Math.min(a,b),y-2,Math.abs(a-b),4),drawnTheme().accent(),2);
        if (step > 0 && (max-min)/step < 61) {
            int ticks = (int)Math.floor((max-min)/step+1e-9);
            for (int i=0; i<=ticks; i++)
                c.fill(new Rect(x(min+i*step)-1,y-1,2,2),theme().text(),1);
        }
        c.fill(new Rect(a-5,y-5,10,10),upper ? theme().textMuted() : drawnTheme().accent(),5);
        if (second != null) c.fill(new Rect(b-5,y-5,10,10),upper ? drawnTheme().accent() : theme().textMuted(),5);
    }
}
