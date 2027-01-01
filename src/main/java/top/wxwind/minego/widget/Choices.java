package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

/** Common keyboard and selection behavior of the choice widgets. */
public final class Choices {
    private Choices() {}
    public static Node choice(String label, Supplier<Boolean> active, Runnable choose, Semantics.Role role) {
        Node n = Ui.button(label).checked(active).role(role);
        n.themedStyle(t -> S.of(S.padding(t.spacing(), t.spacing()*2), S.radius(t.radiusBy(-2)),
                role == Semantics.Role.RADIO || role == Semantics.Role.CHECKBOX ? S.border(1, t.borderStrong()) : null,
                S.background(t.surface()), S.textColor(t.text()), S.hover(S.background(t.surfaceHover())),
                S.checked(S.background(t.accent()), S.textColor(t.accentText()))));
        return n.onClick(() -> { choose.run(); n.setChanged(); });
    }
    public static ChoiceBar bar(Signal<Integer> selected, Semantics.Role role, String... labels) {
        ChoiceBar bar = new ChoiceBar(selected,role);
        for (String label : labels) bar.item(label,() -> Ui.text(label));
        return bar;
    }
    public static Node select(Signal<String> selected, Supplier<List<String>> options) {
        return selectNamed(selected,options,Function.identity());
    }
    public static Node selectNamed(Signal<String> selected,Supplier<List<String>> options,Function<String,String> name) {
        Supplier<Component> label=() -> Component.literal(selected.get()==null ? "" : name.apply(selected.get()));
        Node button=Ui.button(label).value(label);
        return button.popoverMenuButton(m -> {
            m.selectOptions();
            for (String option : new LinkedHashSet<>(options.get())) {
                m.item(name.apply(option),() -> {
                    if (!Objects.equals(option,selected.peek())) { selected.set(option); button.setChanged(); }
                }).id(option).checked(() -> Objects.equals(option,selected.get()));
            }
        });
    }
    public static Node toggle(Signal<Boolean> value, String label, boolean switchLook) {
        if (!switchLook) return choice(label, value::get, () -> value.set(!value.peek()), Semantics.Role.BUTTON);
        Container row = Ui.row();
        row.style(S.align(Align.CENTER), S.gap(5)).checked(value::get).label(Component.literal(label))
                .role(Semantics.Role.SWITCH).onClick(() -> { value.set(!value.peek()); row.setChanged(); });
        row.children(() -> {
            Ui.canvas((n,c) -> {
                Rect r = n.bounds();
                boolean on = value.peek();
                c.fill(r, on ? n.drawnTheme().accent() : n.theme().border(), 6);
                c.fill(new Rect(r.x() + (on ? 12 : 2), r.y()+2, 8, 8), n.theme().accentText(), 4);
            }).style(S.size(22,12));
            Ui.text(label);
        });
        return row;
    }
    public static Node rating(Signal<Integer> value, int max) {
        if (max < 1) throw new IllegalArgumentException("Positive rating maximum required");
        Container row = Ui.row();
        return row.focusGroup(Node.Orientation.HORIZONTAL).children(() -> {
            for (int j = 1; j <= max; j++) {
                int star = j;
                Runnable choose = () -> {
                    if (value.peek() != star) { value.set(star); row.setChanged(); }
                };
                Node n = choice("★", () -> value.get() == star, choose, Semantics.Role.RADIO)
                        .label(Component.literal(star + " / " + max));
                n.style(() -> S.of(S.background(0), S.textColor(value.get() >= star
                        ? n.observeTheme().accent() : n.observeTheme().textMuted()),
                        S.checked(S.background(0), S.textColor(n.observeTheme().accent()))))
                        .onFocus(on -> { if (on && n.focusVisible()) choose.run(); });
            }
        });
    }
}
