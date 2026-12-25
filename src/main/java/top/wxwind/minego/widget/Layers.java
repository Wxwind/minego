package top.wxwind.minego.widget;

import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

import top.wxwind.minego.runtime.UiRuntime;

/** The overlay is laid out at the window root but disposed by the declaring scope. */
public final class Layers {
    private Layers() {}
    public static Container overlay(Runnable build) {
        UiRuntime rt = Ui.current();
        Node origin = rt.parent();
        var owner = rt.owner();
        Container[] result = new Container[1];
        rt.children(rt.windowRoot(), () -> {
            Container layer = result[0] = Ui.box();
            try {
                layer.windowLayer().style(S.width(Length.FILL), S.height(Length.FILL));
                if (origin != null) layer.themeScope(origin::observeTheme);
                layer.children(build);
            } catch (RuntimeException | Error ex) {
                layer.close();
                throw ex;
            }
        });
        if (owner != rt.windowRoot().owner()) owner.cleanup(result[0]::close);
        return result[0];
    }
    public static void popup(Node anchor, Signal<Boolean> open, Runnable content) {
        UiRuntime rt = Ui.current();
        var owner = rt.owner();
        Node origin = anchor == null ? rt.parent() : anchor;
        Container[] current = new Container[1];
        Runnable close = () -> {
            Container old = current[0];
            current[0] = null;
            if (old != null) old.close();
        };
        owner.cleanup(close);
        new Binding<>(owner, open::get, visible -> {
            close.run();
            if (!visible) return;
            rt.children(rt.windowRoot(), () -> {
                Container layer = current[0] = Ui.box();
                try {
                    layer.windowLayer().style(S.width(Length.FILL), S.height(Length.FILL), S.background(anchor == null ? 0x87000000 : 0))
                            .modal().overlayShortcut(0, 256, () -> open.set(false));
                    if (origin != null) layer.themeScope(origin::observeTheme);
                    if (anchor != null) layer.onClick(() -> open.set(false)).focusable(false);
                    layer.children(() -> {
                        Container panel = Ui.column();
                        panel.themedStyle(t -> S.of(S.background(t.background()), S.textColor(t.text()),
                                S.border(1, t.border()), S.padding(2*t.spacing()), S.gap(t.spacing()), S.radius(5)))
                                .onPointer(e -> {}).children(content);
                        layer.placer(new Node.Placer() {
                            public Size contentSize() { return Size.ZERO; }
                            public void place(float w, float h) {
                                Size size = panel.measureWithin(w, h);
                                float x = (w-size.width())/2, y = (h-size.height())/2;
                                if (anchor != null) {
                                    Rect r = anchor.screenBounds();
                                    x = Math.clamp(r.x(), 0, Math.max(0, w-size.width()));
                                    y = r.bottom()+2;
                                    if (y+size.height() > h) y = Math.max(0, r.y()-2-size.height());
                                }
                                panel.place(x,y,size.width(),size.height());
                            }
                        });
                    });
                } catch (RuntimeException | Error ex) { close.run(); throw ex; }
            });
        });
        if (anchor != null) anchor.owner().cleanup(close);
    }
}
