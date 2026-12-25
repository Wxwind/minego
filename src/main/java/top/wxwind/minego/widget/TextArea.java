package top.wxwind.minego.widget;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.style.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.MultiLineEditBox;

/** Native multiline editing in game. The test driver uses a plain buffer without a font. */
public final class TextArea extends Node {
    private final Signal<String> text;
    private MultiLineEditBox editor;
    private int width, height, cursor;
    private boolean applying;
    private Component hint = Component.empty();
    public TextArea(Signal<String> text) {
        this.text = text;
        focusable(true).multiline(true).role(Semantics.Role.TEXT_FIELD).value(() -> Component.literal(text.get()));
        baseStyle(S.size(160,64));
        new Binding<>(owner(),text::get,s -> {
            cursor = s.length();
            if (editor != null && !s.equals(editor.getValue())) sync(s);
        });
    }
    public TextArea placeholder(Component value) {
        hint = value;
        label(hint);
        width = -1;
        relayout();
        return this;
    }
    private void sync(String s) {
        applying = true;
        try { editor.setValue(s); } finally { applying = false; }
    }
    private void edit(String s) {
        if (applying || text.peek().equals(s)) return;
        text.set(s);
        setChanged();
    }
    @Override public void arrange(Rect box) {
        super.arrange(box);
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) return;
        int w = Math.max(10, Math.round(box.width())), h = Math.max(10,Math.round(box.height()));
        if (editor == null || width != w || height != h) {
            width = w; height = h;
            editor = new MultiLineEditBox(mc.font,0,0,w,h,hint,hint);
            editor.setValueListener(this::edit);
            sync(text.peek());
            editor.setFocused(focused());
        }
        editor.setX(Math.round(box.x())); editor.setY(Math.round(box.y()));
    }
    @Override protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        if (editor != null) editor.render(c.graphics(),-1,-1,0);
    }
    @Override protected void onFocus(boolean on) { if (editor != null) editor.setFocused(on); }
    @Override public boolean pointerPressed(double x,double y,int button) {
        Point p = toLayout(x,y);
        if (editor != null) editor.mouseClicked(p.x(),p.y(),button);
        return super.pointerPressed(x,y,button);
    }
    @Override public boolean pointerDragged(double x,double y,int button,double dx,double dy) {
        Point p = toLayout(x,y), prev = toLayout(x-dx,y-dy);
        return editor != null && editor.mouseDragged(p.x(),p.y(),button,p.x()-prev.x(),p.y()-prev.y());
    }
    @Override public boolean pointerReleased(double x,double y,int button) {
        Point p = toLayout(x,y);
        if (editor != null) editor.mouseReleased(p.x(),p.y(),button);
        return super.pointerReleased(x,y,button);
    }
    @Override public boolean acceptsScroll() { return true; }
    @Override public boolean scroll(double x,double y,double dx,double dy) {
        Point p = toLayout(x,y);
        return editor != null && editor.mouseScrolled(p.x(),p.y(),dx,dy);
    }
    @Override public boolean charTyped(char ch,int mods) {
        if (editor != null) return editor.charTyped(ch, mods);
        if (Character.isISOControl(ch) && ch != '\n') return false;
        String s = text.peek();
        edit(s.substring(0,cursor)+ch+s.substring(cursor));
        cursor = text.peek().length();
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (editor != null) return editor.keyPressed(key,scan,mods);
        String s = text.peek();
        if (key == 257 || key == 335) return charTyped('\n',mods);
        if (key == 259 && cursor > 0) {
            int from = s.offsetByCodePoints(cursor,-1);
            edit(s.substring(0,from)+s.substring(cursor)); cursor = from; return true;
        }
        return false;
    }
}
