package top.wxwind.minego.widget;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.style.S;

/** A label, its associated control and optional explanatory and validation text. */
public final class Field extends Container {
    private final Signal<Component> detail = new Signal<>(Component.empty());
    private final Signal<Component> problem = new Signal<>(Component.empty());
    private Node control;
    Field(String label,Runnable content) {
        super(Flow.COLUMN);
        style(S.gap(2));
        children(() -> {
            Node caption = Ui.text(label);
            content.run();
            control = findControl(this);
            if (control == null) return;
            control.label(Component.literal(label));
            caption.onClick(this::activate).focusable(false).keepFocus();
            Node help = Ui.text(detail::get).themedStyle(t -> S.of(S.textColor(t.textMuted())))
                    .hidden(() -> detail.get().getString().isEmpty());
            if (control instanceof TextInput input) {
                Ui.text(() -> input.validation.get() == null ? Component.empty() : input.validation.get())
                        .themedStyle(t -> S.of(S.textColor(t.danger())))
                        .hidden(() -> input.validation.get()==null);
            }
            Ui.text(problem::get).themedStyle(t -> S.of(S.textColor(t.danger())))
                    .hidden(() -> problem.get().getString().isEmpty());
            control.describedBy(help);
        });
    }
    private void activate() {
        if (!control.interactive()) return;
        control.focus();
        switch (control.semantics().role()) {
            case CHECKBOX, SWITCH, RADIO -> {
                if (control.clickHandler()!=null) control.clickHandler().run();
            }
            default -> {}
        }
    }
    private static Node findControl(Node n) {
        if (n.focusable()) return n;
        for (Node child : n.children()) {
            Node found = findControl(child);
            if (found != null) return found;
        }
        return null;
    }
    public Node control() { return control; }
    @Override public Field description(Component v) { detail.set(v); return this; }
    @Override public Field description(Supplier<Component> v) { new Binding<>(owner(),v,this::description); return this; }
    @Override public Field error(Component v) {
        problem.set(v);
        if (control!=null) control.error(v);
        return this;
    }
    @Override public Field error(Supplier<Component> v) { new Binding<>(owner(),v,this::error); return this; }
    @Override public boolean invalid() { return control != null && control.invalid(); }
    @Override public Field invalid(boolean v) { if (control!=null) control.invalid(v); return this; }
    @Override public Field invalid(Supplier<Boolean> v) { new Binding<>(owner(),v,this::invalid); return this; }
    @Override public Field describedBy(Node n) { if (control!=null) control.describedBy(n); return this; }
    @Override public Field errorMessage(Node n) { if (control!=null) control.errorMessage(n); return this; }
}
