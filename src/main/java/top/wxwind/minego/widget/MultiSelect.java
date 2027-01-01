package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.style.*;

public final class MultiSelect extends Container {
    private final Signal<Component> hint = new Signal<>(Component.empty());
    public MultiSelect(Signal<List<String>> selected,Supplier<List<String>> options) {
        super(Flow.ROW);
        Supplier<Component> summary=() -> selected.get().isEmpty() ? hint.get() : Component.literal(
                String.join(Component.translatableWithFallback("ui.minego_ui.list.separator",", ").getString(),selected.get()));
        semantics(() -> new Semantics(Semantics.Role.BUTTON,summary.get(),null,false,false));
        value(summary);
        themedStyle(t -> S.of(S.maxWidth(280),S.gap(t.spacing()),S.align(Align.CENTER),S.padding(t.spacing(),2*t.spacing()),
                S.background(t.surface()),S.textColor(t.text()),S.radius(t.radius()),S.hover(S.background(t.surfaceHover()))));
        children(() -> {
            Ui.text(summary).truncateEnd().style(() -> S.of(S.textColor(selected.get().isEmpty() ?
                    observeTheme().textMuted() : observeTheme().text())));
            Ui.text("▾");
        });
        popoverMenuButton(m -> {
            m.selectOptions();
            for (String option : new LinkedHashSet<>(options.get())) {
                m.item(option,() -> {
                    Set<String> remaining = new LinkedHashSet<>(selected.peek());
                    if (!remaining.remove(option)) remaining.add(option);
                    List<String> next = new ArrayList<>();
                    for (String v : Ui.untrack(options)) if (remaining.remove(v)) next.add(v);
                    next.addAll(remaining);
                    selected.set(List.copyOf(next));
                    setChanged();
                }).id(option).checked(() -> selected.get().contains(option)).keepOpen();
            }
        });
    }
    @Override public MultiSelect label(Component name) { super.label(name); return this; }
    public MultiSelect placeholder(String text) { return placeholder(Component.literal(text)); }
    public MultiSelect placeholder(Component text) { hint.set(text); return this; }
    public MultiSelect placeholder(Supplier<Component> text) { new Binding<>(owner(),text,this::placeholder); return this; }
}
