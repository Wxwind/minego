package top.wxwind.minego.widget;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;
public final class Checkbox extends Container {
    public Checkbox(Signal<Boolean> value, String label) {
        super(Flow.ROW);
        style(S.gap(5), S.align(Align.CENTER));
        checked(value::get);
        onClick(() -> {
            value.set(!value.peek());
            setChanged();
        });
        children(() -> {
            new Text(() -> Component.literal(value.get() ? "☑" : "☐"));
            new Text(Component.literal(label));
        });
        semantics(()
                          -> new Semantics(Semantics.Role.CHECKBOX, Component.literal(label), null, value.get(),
                                  !enabled()));
    }
}
