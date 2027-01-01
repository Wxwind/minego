package top.wxwind.minego.widget;

import top.wxwind.minego.Ui;
import java.util.function.*;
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
    public static final class Backdrop extends Container {
        private final Runnable dismiss;
        private final boolean pass;
        private final Node anchor;
        private Node panel;
        private Object shown;
        Backdrop(Node anchor,boolean pass,Runnable dismiss) {
            super(Flow.BOX);
            this.anchor=anchor;
            this.pass=pass;
            this.dismiss=dismiss;
        }
        public boolean outside(double x,double y) { return panel!=null && !panel.screenBounds().contains(x,y); }
        public boolean dismissOutside(double x,double y) {
            if (dismiss!=null) dismiss.run();
            return !pass || anchor!=null && anchor.screenBounds().contains(x,y);
        }
        public boolean anchored() { return anchor!=null; }
    }
    public static void popup(Node anchor,Signal<Boolean> open,Runnable content) {
        popup(anchor,open,Placement.DEFAULT,true,true,(back,panel) -> content.run());
    }
    public static void popup(Node anchor,Signal<Boolean> open,Placement place,boolean themed,boolean outside,
                             BiConsumer<Container,Container> content) {
        bind(anchor,open::get,Boolean.TRUE::equals,() -> open.set(false),place,themed,outside,
                (v,parts) -> content.accept(parts.back,parts.panel));
    }
    public static <T> void dialogFor(Signal<T> item,BiConsumer<T,Container> content) {
        bind(null,item::get,java.util.Objects::nonNull,() -> item.set(null),Placement.DEFAULT,true,true,
                (v,parts) -> content.accept(v,parts.panel));
    }
    private record Parts(Container back,Container panel) {}
    private static <T> void bind(Node anchor,Supplier<T> source,Predicate<T> visible,Runnable dismiss,Placement place,
                                 boolean themed,boolean outside,BiConsumer<T,Parts> content) {
        UiRuntime rt = Ui.current();
        var owner = rt.owner();
        Node origin = anchor == null ? rt.parent() : anchor;
        Backdrop[] current = new Backdrop[1];
        Runnable close = () -> {
            Backdrop old=current[0];
            current[0]=null;
            if (old!=null) old.close();
        };
        owner.cleanup(close);
        new Binding<>(owner,source,value -> {
            if (!visible.test(value)) return;
            if (current[0]!=null && java.util.Objects.equals(current[0].shown,value)) return;
            close.run();
            rt.children(rt.windowRoot(), () -> {
                Backdrop layer=current[0]=new Backdrop(anchor,anchor!=null && !place.swallowOutside(),outside ? dismiss : null);
                try {
                    layer.shown=value;
                    layer.windowLayer().baseStyle(S.width(Length.FILL),S.height(Length.FILL),
                            S.background(themed && anchor==null ? 0x87000000 : 0)).modal().overlayShortcut(0,256,dismiss);
                    if (origin!=null) layer.themeScope(origin::observeTheme);
                    layer.children(() -> {
                        Container panel=Ui.column();
                        layer.panel=panel;
                        if (themed) panel.themedStyle(t -> S.of(S.background(t.background()),S.textColor(t.text()),
                                S.border(1,t.border()),S.padding(2*t.spacing()),S.gap(t.spacing()),S.radius(t.radiusBy(2))));
                        panel.onPointer(e -> {}).children(() -> content.accept(value,new Parts(layer,panel)));
                        layer.placer(new Node.Placer() {
                            public Size contentSize() { return Size.ZERO; }
                            public void place(float w,float h) {
                                if (anchor!=null) {
                                    if (!anchor.valid()) return;
                                    Rect a=anchor.screenBounds();
                                    Size size=panel.measureWithin(place.matchWidth()?a.width():w,h);
                                    Rect r=place.fit(a,size,w,h,anchor.rtl());
                                    panel.place(r.x(),r.y(),r.width(),r.height());
                                } else {
                                    Size size=panel.measureWithin(w,h);
                                    Align align=layer.style().align();
                                    Justify justify=layer.style().justify();
                                    float x=align==Align.START?0:align==Align.END?w-size.width():(w-size.width())/2;
                                    float y=justify==Justify.START?0:justify==Justify.END?h-size.height():(h-size.height())/2;
                                    panel.place(x,y,size.width(),size.height());
                                }
                            }
                        });
                    });
                    // Check after the declaring owner's watchers, which can refuse dismissal.
                    new Binding<>(layer.owner(),source,v -> {
                        if (!visible.test(v) && current[0]==layer) close.run();
                    });
                } catch (RuntimeException | Error ex) { close.run(); throw ex; }
            });
        });
    }
}
