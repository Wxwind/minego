package top.wxwind.minego.widget;

import java.util.function.*;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

public final class SearchField extends Container {
    private TextInput input;
    private Consumer<String> submit;
    public SearchField(Signal<String> query) {
        super(Flow.ROW);
        baseStyle(S.align(Align.CENTER), S.gap(2));
        children(() -> {
            input = Ui.textInput(query);
            input.onKey(e -> {
                if ((e.key() == 257 || e.key() == 335) && submit != null) {
                    submit.accept(query.peek());
                    return true;
                }
                if (e.key() == 256 && !query.peek().isEmpty()) { clear(query); return true; }
                return false;
            }).onChange(this::setChanged);
            Ui.button("×").style(S.size(18, 18), S.padding(4)).tabStop(false).keepFocus()
                    .hidden(() -> query.get().isEmpty()).onClick(() -> clear(query))
                    .label(Component.translatable("ui.minego_ui.clear"));
        });
    }
    private void clear(Signal<String> query) {
        query.set("");
        input.focus(true);
        setChanged();
    }
    public TextInput input() { return input; }
    public SearchField placeholder(Component text) { input.placeholder(text); return this; }
    public SearchField onSubmit(Consumer<String> fn) { submit = fn; return this; }
}
