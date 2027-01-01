package top.wxwind.minego.widget;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.style.*;

public final class ColorPicker extends Container {
    private Node firstChannel;
    public ColorPicker(Signal<Integer> color) {
        super(Flow.COLUMN);
        children(() -> {
            Ui.text(() -> Component.literal(hex(color.get())));
            channel(color,"R",16);
            channel(color,"G",8);
            channel(color,"B",0);
            channel(color,"A",24);
        });
    }
    static String hex(int argb) { return String.format(Locale.ROOT,"#%08X",argb); }
    private void channel(Signal<Integer> color,String name,int shift) {
        Signal<Double> value = new Signal<>(0d);
        new Binding<>(owner(), () -> (color.get() >>> shift) & 255, v -> value.set(v.doubleValue()));
        Ui.row().style(S.gap(4)).children(() -> {
            Ui.text(name).style(S.width(9));
            Node slider = Ui.stepSlider(value,0,255,1).label(Component.literal(name)).onChange(() -> {
                color.update(c -> (c & ~(255 << shift)) | (value.peek().intValue() << shift));
                setChanged();
            });
            if (firstChannel==null) firstChannel=slider;
            Ui.text(() -> Component.literal(Integer.toString(value.get().intValue())));
        });
    }
    public static Node well(Signal<Integer> color) {
        Signal<Boolean> open = new Signal<>(false);
        Node anchor = Ui.button(() -> Component.literal(hex(color.get())))
                .style(() -> S.of(S.border(3,color.get()))).onClick(() -> open.set(true));
        Ui.popover(anchor,open,() -> {
            ColorPicker picker=Ui.colorPicker(color);
            picker.onChange(anchor::setChanged);
            picker.firstChannel.autoFocus();
        });
        return anchor;
    }
}
