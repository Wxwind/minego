package top.wxwind.minego.widget;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.node.*;
import top.wxwind.minego.style.*;
import java.util.function.Supplier;
public final class Badge extends Container {
    public Badge(Supplier<Component> label) {
        super(Flow.BOX);
        themedStyle(t -> S.of(S.padding(t.spacing()/2, t.spacing()*1.5f), S.radius(t.radius()),
                S.background(t.surface()), S.textColor(t.textMuted())));
        children(() -> new Text(label));
    }
}
