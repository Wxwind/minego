package top.wxwind.minego.widget;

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
        if (!(n instanceof Field) && n.invalid()) return n;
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
    public static Field field(String label, Runnable content) { return new Field(label,content); }
}
