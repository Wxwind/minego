package top.wxwind.minego.node;
import net.minecraft.network.chat.Component;
public record Semantics(Role role, Component label, Component description, boolean selected, boolean disabled) {
    public enum Role { NONE, TEXT, BUTTON, TEXT_FIELD, CHECKBOX, IMAGE, SEPARATOR, PROGRESS, SLIDER, TAB, RADIO, SWITCH }
}
