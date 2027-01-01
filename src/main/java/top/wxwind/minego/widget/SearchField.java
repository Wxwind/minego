package top.wxwind.minego.widget;

import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

public final class SearchField extends Container {
    private TextInput input;
    private final Signal<String> query;
    public SearchField(Signal<String> query) {
        super(Flow.ROW);
        this.query = query;
        baseStyle(S.align(Align.CENTER), S.gap(2));
        children(() -> {
            input = Ui.textInput(query).placeholder(Component.translatable("ui.minego_ui.search"));
            input.onKey(e -> {
                if (e.modifiers()!=0) return false;
                if (e.key() == 256 && !query.peek().isEmpty()) { clear(); return true; }
                return false;
            }).onChange(this::setChanged);
            Ui.button("×").style(S.size(18, 18), S.padding(4)).tabStop(false).keepFocus()
                    .hidden(() -> query.get().isEmpty()).onClick(() -> clear())
                    .label(Component.translatable("ui.minego_ui.clear"));
        });
    }
    private void clear() {
        input.replaceText(0,Integer.MAX_VALUE,"");
        input.focus(true);
    }
    public TextInput input() { return input; }
    public SearchField placeholder(Component text) { input.placeholder(text); return this; }
    public SearchField placeholder(Supplier<Component> text) { input.placeholder(text); return this; }
    public SearchField onSubmit(Consumer<String> fn) { input.onSubmit(fn == null ? null : () -> fn.accept(query.peek())); return this; }
}
