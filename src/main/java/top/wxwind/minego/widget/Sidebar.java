package top.wxwind.minego.widget;

import java.util.*;

import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;

public final class Sidebar extends Container {
    private final Signal<String> selected;
    public Sidebar(Signal<String> selected, Runnable build) {
        super(Flow.COLUMN);
        this.selected = selected;
        focusGroup(Orientation.VERTICAL);
        children(build);
    }
    public static Node item(String id, String label) {
        Node n = top.wxwind.minego.runtime.UiRuntime.current().parent();
        while (n != null && !(n instanceof Sidebar)) n = n.parent();
        if (!(n instanceof Sidebar bar)) throw new IllegalStateException("SidebarItem requires Sidebar");
        return Choices.choice(label, () -> Objects.equals(bar.selected.get(), id), () -> {
            if (!Objects.equals(bar.selected.peek(), id)) { bar.selected.set(id); bar.setChanged(); }
        }, Semantics.Role.TAB).key(id);
    }
}
