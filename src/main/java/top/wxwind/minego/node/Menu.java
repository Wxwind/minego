package top.wxwind.minego.node;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.Ui;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.style.*;

/** Built afresh on each invocation, using the state at the time of the press. */
public final class Menu {
    public static final class Item {
        private final Component title;
        private final Runnable action;
        private boolean disabled, keep;
        private Item(Component title, Runnable action) { this.title = title; this.action = action; }
        public Item disabled(boolean value) { disabled = value; return this; }
        public Item keepOpen() { keep = true; return this; }
    }
    private final List<Item> items = new ArrayList<>();
    public Item item(String title, Runnable action) { return item(Component.literal(title), action); }
    public Item item(Component title, Runnable action) {
        Item item = new Item(title, action);
        items.add(item);
        return item;
    }
    public void separator() { items.add(null); }
    public boolean empty() { return items.isEmpty(); }
    public void mount(Node layer, Point at) {
        layer.onClick(layer::close).focusable(false).overlayShortcut(0, 256, layer::close);
        layer.children(() -> {
            var list = Ui.scrollView();
            list.scrollbar(true).themedStyle(t -> S.of(S.padding(t.spacing()), S.gap(2), S.background(t.background()),
                    S.border(1, t.border()), S.radius(4), S.align(Align.STRETCH)))
                    .focusGroup(Node.Orientation.VERTICAL).children(() -> {
                for (Item item : items) {
                    if (item == null) {
                        Ui.box().style(S.height(1), S.background(0xff978675));
                        continue;
                    }
                    Ui.button(() -> item.title).disabled(item.disabled).dimDisabled(true).onClick(() -> {
                        if (!item.keep) layer.close();
                        item.action.run();
                    });
                }
            });
            layer.placer(new Node.Placer() {
                public Size contentSize() { return Size.ZERO; }
                public void place(float w, float h) {
                    Size s = list.measureWithin(w, h);
                    float width = Math.min(w, Math.max(80, s.width()));
                    list.place(Math.clamp(at.x(), 0, w - width), Math.clamp(at.y(), 0, h - s.height()),
                            width, s.height());
                }
            });
        });
    }
}
