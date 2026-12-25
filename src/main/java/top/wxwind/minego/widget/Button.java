package top.wxwind.minego.widget;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.node.Container;
import top.wxwind.minego.node.Flow;
import top.wxwind.minego.node.Semantics;
import top.wxwind.minego.style.*;

import java.util.function.Supplier;

public final class Button extends Container {
    public Button(Supplier<Component> label, boolean primary) {
        super(Flow.BOX);
        themedStyle(t -> S.of(S.padding(t.spacing(), t.spacing() * 2.5f), S.radius(8),
                S.background(primary ? t.accent() : t.surface()), S.textColor(primary ? t.onAccent() : t.text()),
                S.hover(S.background(primary ? t.accent() : t.hover())),
                S.pressed(S.background(t.pressed()), S.scale(.98f)), S.focused(S.border(1, t.accent()))));
        focusable(true);
        children(() -> new Text(label));
        semantics(() -> new Semantics(Semantics.Role.BUTTON, label.get(), null, false, !enabled()));
    }
}
