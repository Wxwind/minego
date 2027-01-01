package top.wxwind.minego.widget;

import top.wxwind.minego.Ui;
import java.util.function.*;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

/** Two panes separated by a draggable, keyboard-operable divider. */
public final class Split extends Container {
    private final Signal<Float> position;
    private final boolean vertical, percent;
    public record Limits(float firstMin, float firstMax, float secondMin, float secondMax) {
        private Limits swapped() { return new Limits(secondMin,secondMax,firstMin,firstMax); }
        private float fit(float value, float room, boolean bounded) {
            float lo = Math.max(firstMin,40), other = Math.max(secondMin,40);
            float hi = firstMax > 0 ? Math.max(firstMax,lo) : Float.POSITIVE_INFINITY;
            value = Math.min(value,hi);
            if (bounded) {
                if (secondMax > 0) value = Math.max(value,Math.min(hi,room-Math.max(secondMax,other)));
                value = Math.min(value,room-other);
            }
            return Math.max(lo,value);
        }
    }
    private final top.wxwind.minego.runtime.UiRuntime clock = Ui.current();
    private Function<Float,Limits> boundsFn = size -> new Limits(0,0,0,0);
    private Limits limits = boundsFn.apply(0f);
    private boolean fromSecond, collapsed, customGap, dragging;
    private float room, start, down, gap = 1, handle;
    private Float reset;
    private long lastPress = -1;
    private Node first, second, grip;
    public Split(Signal<Float> position, boolean vertical, boolean percent, Runnable left, Runnable right) {
        super(Flow.BOX);
        this.position = position;
        this.vertical = vertical;
        this.percent = percent;
        baseStyle(S.width(Length.FILL), S.height(Length.FILL));
        children(() -> {
            first = Ui.box().style(S.clip(true)).children(left);
            second = Ui.box().style(S.clip(true)).children(right);
            grip = Ui.box().role(Semantics.Role.SEPARATOR).step(10).focusable(true)
                    .onPointer(this::pointer).onKey(e -> {
                        if (e.modifiers()!=0) return false;
                        int dir = e.key()==(vertical ? 265 : 263) ? -1 : e.key()==(vertical ? 264 : 262) ? 1 : 0;
                        if (dir == 0) return false;
                        change(pixels()+dir*direction()*10);
                        return true;
                    }).draw((c,r) -> {
                        if (customGap && !grip.hovered() && !dragging) return;
                        float thickness = grip.hovered() || dragging ? 2 : 1;
                        float span = vertical ? r.height() : r.width();
                        c.fill(part(r,(span-thickness)/2,thickness),grip.hovered() || dragging ? theme().accent() : theme().border(),0);
                    });
        });
        new Binding<>(owner(),position::get, ignored -> relayout());
    }
    private int direction() { return fromSecond != (!vertical && rtl()) ? -1 : 1; }
    private void pointer(PointerEvent e) {
        if (e.kind()==PointerKind.RELEASE || e.kind()==PointerKind.CANCEL) { dragging=false; repaint(); return; }
        if (e.button()!=0) return;
        Point local = windowToLocal(e.window().x(),e.window().y());
        float at = vertical ? local.y() : local.x();
        if (e.kind()==PointerKind.PRESS) {
            long now = clock.now();
            if (reset!=null && lastPress>=0 && now-lastPress<500_000_000L && Math.abs(at-down)<=4) {
                lastPress = -1;
                write(percent ? Math.clamp(reset,0,100) : limits.fit(reset,0,false));
                return;
            }
            lastPress = now;
            dragging = true;
            start = pixels();
            down = at;
        } else if (dragging && e.kind()==PointerKind.MOVE) change(start+(at-down)*direction());
    }
    public Split reset(float v) { reset=v; return this; }
    public Split second() { fromSecond=true; return collapsed(collapsed); }
    public Split collapsed(Supplier<Boolean> v) { new Binding<>(owner(),v,this::collapsed); return this; }
    public Split collapsed(boolean v) {
        collapsed=v;
        first.hidden(v && !fromSecond);
        second.hidden(v && fromSecond);
        grip.hidden(v);
        relayout();
        return this;
    }
    public Split gap(float v) { gap=Math.max(0,v); customGap=true; relayout(); return this; }
    public Split handle(float v) { handle=Math.max(0,v); relayout(); return this; }
    public Split minima(float a,float b) { return limits(new Limits(a,0,b,0)); }
    public Split limits(Limits v) { return limitsFunc(size -> v); }
    public Split limitsFunc(Function<Float,Limits> fn) { boundsFn=fn==null ? size -> new Limits(0,0,0,0) : fn; relayout(); return this; }
    private float pixels() {
        float v = position.peek();
        return limits.fit(percent ? Math.clamp(v,0,100)*room/100 : v,room,true);
    }
    private void write(float v) {
        if (position.peek()!=v) { position.set(v); setChanged(); }
    }
    private void change(float px) {
        if (room<=0) return;
        float v = limits.fit(px,room,true);
        write(percent ? v*100/room : v);
    }
    @Override protected void arrangeChildren(Rect r) {
        if (collapsed) { (fromSecond ? first : second).arrange(r); return; }
        float total = vertical ? r.height() : r.width();
        room = Math.max(0,total-gap);
        limits = boundsFn.apply(total);
        if (fromSecond) limits=limits.swapped();
        float sized = pixels();
        float rest = Math.max(room-sized,Math.max(40,limits.secondMin));
        if (limits.secondMax>0) rest=Math.min(rest,Math.max(40,Math.max(limits.secondMin,limits.secondMax)));
        float a = fromSecond ? rest : sized, b = fromSecond ? sized : rest;
        float band = Math.max(handle>0 ? handle : 6,gap);
        first.arrange(part(r,0,a));
        second.arrange(part(r,a+gap,b));
        grip.arrange(part(r,a+(gap-band)/2,band));
    }
    private Rect part(Rect r,float offset,float size) {
        return vertical ? new Rect(r.x(),r.y()+offset,r.width(),size)
                : new Rect(rtl()?r.right()-offset-size:r.x()+offset,r.y(),size,r.height());
    }
}
