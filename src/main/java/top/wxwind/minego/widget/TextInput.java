package top.wxwind.minego.widget;

import net.minecraft.network.chat.Component;
import java.util.function.Supplier;
import top.wxwind.minego.reactive.*;

public final class TextInput extends TextEditor<TextInput> {
    final Signal<Component> validation = new Signal<>(null);
    void validateWith(Supplier<Component> check) {
        new Binding<>(owner(),check,message -> {
            validation.set(message);
            validationMessage(message);
        });
    }
    public TextInput(Signal<String> value) { super(value,false); }
    @Override TextInput self() { return this; }
    public TextInput shadow(boolean value) { shadow = value; repaint(); return this; }
    public TextInput password(boolean value) { mask(value); return this; }
    public TextInput password(Supplier<Boolean> value) { new Binding<>(owner(),value,this::mask); return this; }
}
