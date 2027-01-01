package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;

public final class ShortcutRecorder extends Container {
    public record Shortcut(int key, int modifiers) {
        private static String modifiersText(int modifiers) {
            return ((modifiers & 2)!=0?"Ctrl+":"")+((modifiers & 4)!=0?"Alt+":"")
                    +((modifiers & 1)!=0?"Shift+":"")+((modifiers & 8)!=0?"Super+":"");
        }
        public String display() {
            String name = key >= 65 && key <= 90 || key >= 48 && key <= 57 ? Character.toString(key)
                    : key >= 290 && key <= 314 ? "F"+(key-289) : "Key "+key;
            return modifiersText(modifiers)+name;
        }
    }
    private final Signal<Integer> held = new Signal<>(0);
    private final Signal<Boolean> armed = new Signal<>(false);
    private final Signal<Component> placeholder = new Signal<>(Component.translatable("ui.minego_ui.record"));
    private final Signal<Component> refusal = new Signal<>(null);
    private Function<Shortcut, Component> validate;
    private Consumer<Boolean> listener;
    public ShortcutRecorder placeholder(Component hint) { placeholder.set(hint); return this; }
    public ShortcutRecorder validate(Function<Shortcut, Component> check) { validate = check; return this; }
    public ShortcutRecorder onRecording(Consumer<Boolean> fn) { listener = fn; return this; }
    public boolean recording() { return armed.get(); }
    public void record() {
        if (!interactive() || armed.peek()) return;
        focus();
        if (!focused()) return;
        armed.set(true);
        if (listener != null) listener.accept(true);
    }
    @Override protected void onFocus(boolean on) { if (!on) stop(); }
    private void stop() {
        if (!armed.peek()) return;
        armed.set(false);
        held.set(0);
        refusal.set(null);
        if (listener != null) listener.accept(false);
    }
    public ShortcutRecorder(Signal<Shortcut> value) {
        super(Flow.ROW);
        themedStyle(t -> S.of(S.padding(t.space(1.25f)), S.radius(t.radius()),S.background(t.surface()),S.textColor(t.text()),
                S.focused(S.border(1,t.accent()))));
        owner().cleanup(this::stop);
        children(() -> {
            Ui.text(() -> {
                if (!armed.get()) return value.get()==null ? placeholder.get() : Component.literal(value.get().display());
                if (refusal.get()!=null) return refusal.get();
                if (held.get()==0) return Component.translatable("ui.minego_ui.recording");
                String keys = Shortcut.modifiersText(held.get());
                return Component.literal(keys.substring(0,keys.length()-1));
            });
            Ui.show(() -> armed.get() || value.get()!=null, () -> Ui.button("×").keepFocus().tabStop(false)
                    .label(() -> Component.translatable(armed.get() ? "gui.cancel" : "ui.minego_ui.clear_shortcut"))
                    .onClick(() -> {
                        if (armed.peek()) stop();
                        else { value.set(null); setChanged(); }
                    }));
        });
        focusable(true).role(Semantics.Role.BUTTON).label(Component.translatable("ui.minego_ui.record"))
                .onClick(this::record)
                .onKeyUp(e -> {
                    if (!armed.peek()) return false;
                    held.set(e.modifiers() & 15);
                    return true;
                })
                .onKey(e -> {
                    if (!armed.peek()) return false;
                    int key = e.key();
                    int mods = e.modifiers() & 15;
                    held.set(mods);
                    if (key == 258 && (mods & ~1) == 0) return false;
                    if (key < 0 || key >= 340 && key <= 347) return true;
                    if (key == 256 && mods == 0) { stop(); return true; }
                    Shortcut next = null;
                    if (mods != 0 || key != 259 && key != 261) {
                        if ((mods & ~1) == 0 && (key < 290 || key > 301)) return true;
                        next = new Shortcut(key,mods);
                        if (validate != null && !next.equals(value.peek())) {
                            Component why = validate.apply(next);
                            if (why != null && !why.getString().isBlank()) {
                                refusal.set(why);
                                return true;
                            }
                        }
                    }
                    if (!Objects.equals(value.peek(),next)) { value.set(next); setChanged(); }
                    stop();
                    return true;
                });
    }
}
