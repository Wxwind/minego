package top.wxwind.minego.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.node.Semantics;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.render.PaintContext;

/** Native editing/IME behavior with framework-owned placement, focus and lifetime. */
public final class TextInput extends Node {
    private final EditBox editor;
    private final boolean nativeFont;
    private Component label = Component.empty();
    private boolean applying;
    private boolean readOnly;
    public TextInput readOnly(boolean value) {
        readOnly = value;
        editor.setEditable(!value && interactive());
        return this;
    }
    public TextInput readOnly(java.util.function.Supplier<Boolean> value) {
        new top.wxwind.minego.reactive.Binding<>(owner(), value, this::readOnly);
        return this;
    }
    public TextInput(Signal<String> value) {
        Minecraft client = Minecraft.getInstance();
        nativeFont = client != null && client.font != null;
        editor = new EditBox(nativeFont ? client.font : null, 0, 0, 120, 18, label);
        editor.setBordered(false);
        editor.setMaxLength(Integer.MAX_VALUE);
        editor.setResponder(text -> {
            if (!applying && !text.equals(value.peek())) {
                value.set(text);
                setChanged();
            }
        });
        new top.wxwind.minego.reactive.Binding<>(owner(), value::get, text -> {
            if (editor.getValue().equals(text))
                return;
            applying = true;
            try {
                editor.setValue(text);
            } finally {
                applying = false;
            }
        });
        focusable(true);
        semantics(()
                          -> new Semantics(
                                  Semantics.Role.TEXT_FIELD, label, Component.literal(value.get()), false, false));
    }
    public TextInput placeholder(Component hint) {
        label = hint;
        editor.setHint(hint);
        semantics(new Semantics(
                Semantics.Role.TEXT_FIELD, label, Component.literal(editor.getValue()), false, false));
        return this;
    }
    /** Select a UTF-16 range using vanilla EditBox offsets. */
    public void select(int anchor, int cursor) {
        editor.setHighlightPos(anchor);
        editor.setCursorPosition(cursor);
    }
    public String selection() {
        return editor.getHighlighted();
    }
    public TextInput shadow(boolean shadow) {
        editor.setTextShadow(shadow);
        return this;
    }
    @Override
    protected Size measureContent(Constraints c) {
        return new Size(c.width(120), c.height(18));
    }
    @Override
    public void arrange(Rect value) {
        super.arrange(value);
        Insets p = style().padding() == null ? Insets.ZERO : style().padding();
        editor.setX(Math.round(value.x() + p.left()));
        editor.setY(Math.round(value.y() + p.top()));
        editor.setWidth(Math.max(1, Math.round(value.width() - p.horizontal())));
        editor.setHeight(Math.max(1, Math.round(value.height() - p.vertical())));
        editor.setCursorPosition(editor.getCursorPosition());
    }
    @Override
    protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        editor.setTextColor(style().textColor() == null ? 0xFFE0E0E0 : style().textColor());
        editor.setEditable(interactive() && !readOnly);
        editor.render(c.graphics(), -1, -1, 0);
    }
    @Override
    public boolean pointerPressed(double x, double y, int button) {
        if (!super.pointerPressed(x, y, button))
            return false;
        Point p = toLayout(x, y);
        if (nativeFont)
            editor.onClick(Math.max(editor.getX(), Math.min(editor.getRight(), p.x())), p.y());
        return true;
    }
    @Override
    public boolean pointerReleased(double x, double y, int button) {
        super.pointerReleased(x, y, button);
        Point p = toLayout(x, y);
        return editor.mouseReleased(p.x(), p.y(), button);
    }
    @Override
    public boolean pointerDragged(double x, double y, int button, double dx, double dy) {
        Point p = toLayout(x, y), prev = toLayout(x - dx, y - dy);
        return editor.mouseDragged(p.x(), p.y(), button, p.x() - prev.x(), p.y() - prev.y());
    }
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return editor.keyPressed(key, scan, modifiers);
    }
    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        return editor.keyReleased(key, scan, modifiers);
    }
    @Override
    public boolean charTyped(char c, int modifiers) {
        return editor.charTyped(c, modifiers);
    }
    @Override
    protected void onFocus(boolean value) {
        editor.setFocused(value);
    }
}
