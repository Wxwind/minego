package top.wxwind.minego.widget;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.style.*;
public final class Checkbox extends Container {
    public enum CheckState { OFF, ON, MIXED }
    public Checkbox(Signal<Boolean> value, String label) {
        this(() -> value.get() ? CheckState.ON : CheckState.OFF, () -> value.set(!value.peek()), label);
    }
    public static Checkbox state(Signal<CheckState> state, String label) {
        return new Checkbox(state::get, () -> state.set(state.peek()==CheckState.ON ? CheckState.OFF : CheckState.ON),label);
    }
    private Checkbox(java.util.function.Supplier<CheckState> value, Runnable toggle, String label) {
        super(Flow.ROW);
        state = value;
        if (label!=null) themedStyle(t -> S.of(S.gap(t.space(1.25f)), S.align(Align.CENTER)));
        checked(() -> value.get()==CheckState.ON);
        onClick(() -> { toggle.run(); setChanged(); });
        if (label!=null) children(() -> {
            new Text(() -> Component.literal(switch (value.get()) {
                case ON -> "☑"; case OFF -> "☐"; case MIXED -> "⊟";
            })).checked(() -> value.get()!=CheckState.OFF).themedStyle(t -> S.of(S.textColor(t.borderStrong()),
                    S.checked(S.textColor(t.accent()))));
            new Text(Component.literal(label));
        });
        semantics(() -> new Semantics(Semantics.Role.CHECKBOX,label==null?Component.empty():Component.literal(label),
                mixed() ? Component.translatable("ui.minego_ui.state.mixed") : null,value.get()==CheckState.ON,!enabled()));
    }
    private final java.util.function.Supplier<CheckState> state;
    public boolean mixed() { return state.get()==CheckState.MIXED; }
}
