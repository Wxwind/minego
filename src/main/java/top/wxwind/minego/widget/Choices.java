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
        n.themedStyle(t -> S.of(S.padding(t.spacing(), t.spacing()*2), S.radius(4),
                S.background(t.surface()), S.textColor(t.text()), S.hover(S.background(t.hover())),
                S.checked(S.background(t.accent()), S.textColor(t.onAccent()))));
        return n.onClick(() -> { choose.run(); n.setChanged(); });
    }
    public static Node bar(Signal<Integer> selected, Semantics.Role role, String... labels) {
        Container row = Ui.row();
        row.style(S.gap(2)).focusGroup(Node.Orientation.HORIZONTAL).children(() -> {
            for (int j = 0; j < labels.length; j++) {
                int index = j;
                Node n = choice(labels[j], () -> selected.get() == index, () -> {
                    if (selected.peek() != index) { selected.set(index); row.setChanged(); }
                }, role);
                n.onFocus(on -> {
                    if (on && n.focusVisible() && selected.peek() != index) {
                        selected.set(index);
                        row.setChanged();
                    }
                });
            }
        });
        return row;
    }
    public static Node select(Signal<String> selected, Supplier<List<String>> options) {
        Node button = Ui.button(() -> Component.literal(selected.get() == null ? "" : selected.get()));
        return button.popoverMenuButton(m -> {
            for (String option : options.get()) m.item(option, () -> {
                if (!Objects.equals(option, selected.peek())) { selected.set(option); button.setChanged(); }
            });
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
                c.fill(r, on ? n.theme().accent() : n.theme().border(), 6);
                c.fill(new Rect(r.x() + (on ? 12 : 2), r.y()+2, 8, 8), 0xffffffff, 4);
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
                        ? n.observeTheme().accent() : n.observeTheme().muted()),
                        S.checked(S.background(0), S.textColor(n.observeTheme().accent()))))
                        .onFocus(on -> { if (on && n.focusVisible()) choose.run(); });
            }
        });
    }
}
