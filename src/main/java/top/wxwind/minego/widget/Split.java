package top.wxwind.minego.widget;

import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

/** Two panes separated by a draggable, keyboard-operable divider. */
public final class Split extends Container {
    private final Signal<Float> position;
    private final boolean vertical, percent;
    private float firstMin, secondMin, space, start, down;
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
            grip = Ui.box().themedStyle(t -> S.of(S.background(t.border()),S.hover(S.background(t.accent()))))
                    .role(Semantics.Role.SEPARATOR).focusable(true).onPointer(e -> {
                        if (e.button() != 0) return;
                        float p = vertical ? e.window().y() : e.window().x();
                        if (e.kind() == PointerKind.PRESS) { start = pixels(); down = p; }
                        if (e.kind() == PointerKind.MOVE) change(start + p-down);
                    }).onKey(e -> {
                        if (e.key() == (vertical ? 265 : 263)) change(pixels()-4);
                        else if (e.key() == (vertical ? 264 : 262)) change(pixels()+4);
                        else if (e.key() == 268) change(0);
                        else if (e.key() == 269) change(space);
                        else return false;
                        return true;
                    });
        });
        new Binding<>(owner(),position::get, ignored -> relayout());
    }
    public Split minima(float a, float b) {
        firstMin = Math.max(0,a); secondMin = Math.max(0,b); relayout(); return this;
    }
    private float fit(float v) {
        if (firstMin+secondMin > space) return space*firstMin/(firstMin+secondMin);
        return Math.clamp(v,firstMin,space-secondMin);
    }
    private float pixels() { return fit(position.peek()*(percent ? space : 1)); }
    private void change(float px) {
        if (space <= 0) return;
        float v = fit(px)/(percent ? space : 1);
        if (position.peek() != v) { position.set(v); setChanged(); }
    }
    @Override protected void arrangeChildren(Rect r) {
        float full = vertical ? r.height() : r.width(), bar = Math.min(5,full);
        space = full-bar;
        float px = pixels();
        first.arrange(part(r,0,px));
        grip.arrange(part(r,px,bar));
        second.arrange(part(r,px+bar,space-px));
    }
    private Rect part(Rect r, float offset, float size) {
        return vertical ? new Rect(r.x(),r.y()+offset,r.width(),size)
                : new Rect(r.x()+offset,r.y(),size,r.height());
    }
}
