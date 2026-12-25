package top.wxwind.minego.widget;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;

public final class EditableText extends Container {
    private final Signal<Boolean> editing = new Signal<>(false);
    private final Signal<String> draft = new Signal<>("");
    private final Signal<String> value;
    public EditableText(Signal<String> value) {
        super(Flow.BOX);
        this.value = value;
        children(() -> Ui.show(editing::get,
                () -> Ui.textInput(draft).autoFocus().onKey(e -> {
                    if (e.key() == 256) { editing.set(false); return true; }
                    if (e.key() == 257 || e.key() == 335) { commit(); return true; }
                    return false;
                }).onFocus(on -> { if (!on && editing.peek() && valid()) commit(); }),
                () -> Ui.text(() -> Component.literal(value.get())).onClick(this::begin)));
    }
    public void begin() { draft.set(value.peek()); editing.set(true); }
    private void commit() {
        editing.set(false);
        if (!Objects.equals(value.peek(), draft.peek())) { value.set(draft.peek()); setChanged(); }
    }
}
