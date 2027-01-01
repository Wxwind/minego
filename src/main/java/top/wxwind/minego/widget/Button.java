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
        themedStyle(t -> S.of(S.padding(t.spacing(), t.spacing() * 2.5f), S.radius(t.radius()),
                S.background(primary ? t.accent() : t.surface()), S.textColor(primary ? t.accentText() : t.text()),
                S.hover(S.background(primary ? t.accentHover() : t.surfaceHover())),
                S.pressed(S.background(primary ? t.accentPressed() : t.surfacePressed()), S.scale(.98f))));
        focusable(true);
        children(() -> new Text(label));
        semantics(() -> new Semantics(Semantics.Role.BUTTON, label.get(), null, false, !enabled()));
    }
}
