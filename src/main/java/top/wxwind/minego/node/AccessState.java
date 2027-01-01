package top.wxwind.minego.node;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Extra state read on demand by Minecraft narration. */
final class AccessState {
    boolean hidden,disabled,mixed,readOnly;
    Boolean selected;
    int position,size;
    Node labelledBy,active;
    Component shortcuts;
    boolean resolving;
    boolean busy, multiline, invalid;
    Boolean expanded;
    Node.Current current = Node.Current.NONE;
    Component error, value, validation;
    Node message;
    final java.util.List<Node> descriptions = new java.util.ArrayList<>();
    double step;

    boolean invalid() { return invalid || validation != null || error != null && !error.getString().isBlank(); }
    private static Component state(String key, Object... values) {
        return Component.translatable("ui.minego_ui.state." + key, values);
    }
    private static void add(MutableComponent result, Component part) {
        if (part == null || part.getString().isBlank()) return;
        if (!result.getSiblings().isEmpty()) result.append(". ");
        result.append(part);
    }
    Component describe(Component original) {
        MutableComponent result = Component.empty();
        if (invalid()) {
            Component reason = validation == null ? error : validation;
            if ((reason == null || reason.getString().isBlank()) && message != null && message.valid())
                reason = message.accessLabel();
            add(result, reason == null || reason.getString().isBlank() ? state("invalid") : reason);
        }
        add(result, original);
        if (mixed) add(result,state("mixed"));
        if (readOnly) add(result,state("readonly"));
        if (disabled) add(result,state("disabled"));
        if (position>0 && size>=position) add(result,state("position",position,size));
        add(result,shortcuts);
        for (Node n : descriptions) if (n.valid() && n.visible()) add(result,n.accessLabel());
        add(result, value);
        if (busy) add(result, state("busy"));
        if (expanded != null) add(result, state(expanded ? "expanded" : "collapsed"));
        if (multiline) add(result, state("multiline"));
        if (step > 0) add(result, state("step", step));
        if (current != Node.Current.NONE) add(result, state(current.name().toLowerCase(java.util.Locale.ROOT)));
        return result.getSiblings().isEmpty() ? null : result;
    }
}
