package top.wxwind.minego.widget;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.node.*;
import top.wxwind.minego.style.*;

public final class Form extends Container {
    private Runnable submit;
    public Form(Runnable content) {
        super(Flow.COLUMN);
        themedStyle(t -> S.of(S.gap(t.spacing())));
        children(content);
    }
    public Form onSubmit(Runnable fn) { submit = fn; return this; }
    private Node firstInvalid(Node n) {
        if (!n.interactive()) return null;
        if (n.invalid()) return n;
        for (Node child : n.children()) {
            Node bad = firstInvalid(child);
            if (bad != null) return bad;
        }
        return null;
    }
    public boolean submit() {
        Node bad = firstInvalid(this);
        if (bad != null) { bad.focus(); bad.scrollIntoView(); return false; }
        if (submit != null) submit.run();
        return true;
    }
    public static Node field(String label, Runnable content) {
        Container group = Ui.column();
        group.style(S.gap(2)).children(() -> { Ui.text(label); content.run(); });
        Node input = control(group);
        if (input != null) input.label(Component.literal(label));
        return group;
    }
    private static Node control(Node node) {
        if (node.focusable()) return node;
        for (Node child : node.children()) {
            Node match = control(child);
            if (match != null) return match;
        }
        return null;
    }
}
