package top.wxwind.minego.widget;

import java.util.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

public final class ShortcutRecorder extends Container {
    public record Shortcut(int key, int modifiers) {
        public String display() {
            String name = key >= 65 && key <= 90 || key >= 48 && key <= 57 ? Character.toString(key)
                    : key >= 290 && key <= 314 ? "F"+(key-289) : "Key "+key;
            return ((modifiers & 2)!=0?"Ctrl+":"")+((modifiers & 4)!=0?"Alt+":"")
                    +((modifiers & 1)!=0?"Shift+":"")+((modifiers & 8)!=0?"Super+":"")+name;
        }
    }
    private final Signal<Boolean> armed = new Signal<>(false);
    public ShortcutRecorder(Signal<Shortcut> value) {
        super(Flow.BOX);
        themedStyle(t -> S.of(S.padding(5),S.background(t.surface()),S.textColor(t.text()),
                S.focused(S.border(1,t.accent()))));
        children(() -> Ui.text(() -> armed.get() ? Component.translatable("ui.minego_ui.recording")
                : value.get()==null ? Component.translatable("ui.minego_ui.record")
                : Component.literal(value.get().display())));
        focusable(true).role(Semantics.Role.BUTTON).label(Component.translatable("ui.minego_ui.record"))
                .onClick(() -> armed.set(true)).onFocus(on -> { if (!on) armed.set(false); })
                .onKey(e -> {
                    if (!armed.peek()) return false;
                    int key = e.key();
                    if (key == 258) { armed.set(false); return false; }
                    if (key < 0 || key >= 340 && key <= 347) return true;
                    armed.set(false);
                    if (key != 256) {
                        Shortcut next = key == 259 || key == 261 ? null : new Shortcut(key,e.modifiers() & 15);
                        if (!Objects.equals(value.peek(),next)) { value.set(next); setChanged(); }
                    }
                    return true;
                });
    }
}
