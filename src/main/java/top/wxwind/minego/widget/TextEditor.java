package top.wxwind.minego.widget;

import java.util.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.node.*;
import top.wxwind.minego.reactive.*;
import top.wxwind.minego.style.S;

/** Shared editor. Public positions count code points, internal string offsets count UTF-16 units. */
public abstract class TextEditor<T extends TextEditor<T>> extends EditorLayout {
    public record Selection(int start, int end) {}
    private record Snapshot(String text, int anchor, int cursor) {}
    private final Deque<Snapshot> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private final Signal<String> model;
    private final top.wxwind.minego.runtime.UiRuntime clock = top.wxwind.minego.Ui.current();
    private int typingEnd = -1;
    private long typedAt;
    private final Signal<Component> hint = new Signal<>(Component.empty());
    private final Signal<Boolean> masked = new Signal<>(false);
    private int limit;
    private boolean readOnly;
    private char pending;
    private Predicate<String> pasteHook;
    private Predicate<TextKey> keyHook;
    private Runnable submit;

    TextEditor(Signal<String> model, boolean multi) {
        super(multi);
        this.model = model;
        focusable(true);
        if (multi) multiline(true);
        themedStyle(t -> S.of(S.background(t.surface()), S.textColor(t.text()),
                S.border(1,t.border()), S.radius(t.radius())));
        semantics(() -> new Semantics(Semantics.Role.TEXT_FIELD,hint.get(),
                masked.get() ? null : Component.literal(model.get()),false,false));
        new Binding<>(owner(),model::get, s -> {
            if (s.equals(content)) return;
            typingEnd = -1;
            undo.clear();
            redo.clear();
            update(s,s.length(),s.length());
        });
    }
    abstract T self();
    @Override Component placeholderText() { return hint.peek(); }
    public T placeholder(Component v) { hint.set(v); repaint(); return self(); }
    public T placeholder(Supplier<Component> v) { new Binding<>(owner(),v,this::placeholder); return self(); }
    public T readOnly(boolean v) { super.readOnly(v); readOnly = v; repaint(); return self(); }
    public T readOnly(Supplier<Boolean> v) { new Binding<>(owner(),v,this::readOnly); return self(); }
    public T maxLength(int n) { limit = n; return self(); }
    public T onSubmit(Runnable fn) { submit = fn; return self(); }
    public T onPaste(Predicate<String> fn) { pasteHook = fn; return self(); }
    public T onTextKey(Predicate<TextKey> fn) { keyHook = fn; return self(); }
    public T textRanges(List<TextRange> v) { ranges = List.copyOf(v); invalidateRows(); return self(); }
    public T textRanges(Supplier<List<TextRange>> v) { new Binding<>(owner(),v,this::textRanges); return self(); }
    void mask(boolean v) {
        password = v;
        masked.set(v);
        invalidateRows();
    }
    public boolean canUndo() { return !readOnly && !undo.isEmpty(); }
    public boolean canRedo() { return !readOnly && !redo.isEmpty(); }
    public boolean readOnly() { return readOnly; }
    public boolean password() { return password; }
    public String selection() { return password ? "" : content.substring(left(),right()); }
    public Selection textSelection() { return new Selection(index(left()), index(right())); }
    private int index(int offset) { return content.codePointCount(0,offset); }
    private int offset(int i) { return content.offsetByCodePoints(0, Math.clamp(i,0,index(content.length()))); }
    public T setTextSelection(int start,int end) { select(offset(start),offset(end)); return self(); }
    /** Vanilla-compatible UTF-16 offsets. */
    public void select(int start,int end) {
        typingEnd = -1;
        anchor = boundary(content,start);
        cursor = boundary(content,end);
        revealCaret();
    }
    private static int boundary(String s,int i) {
        i = Math.clamp(i,0,s.length());
        return i > 0 && i < s.length() && Character.isSurrogatePair(s.charAt(i-1),s.charAt(i)) ? i-1 : i;
    }
    public T replaceText(int start,int end,String s) {
        int a = offset(start), b = offset(end);
        replace(Math.min(a,b),Math.max(a,b),s,false);
        return self();
    }
    public boolean paste(String s) {
        if (readOnly) return false;
        if ((pasteHook == null || !pasteHook.test(s)) && !s.isEmpty()) replace(left(),right(),s,true);
        return true;
    }
    private void update(String s,int a,int b) {
        setContent(s);
        anchor = a;
        cursor = b;
        invalidateRows();
    }
    private Snapshot snapshot() { return new Snapshot(content,anchor,cursor); }
    private void replace(int a,int b,String s,boolean user) {
        replace(a,b,s,user,false);
    }
    private void replace(int a,int b,String s,boolean user,boolean typing) {
        if (readOnly && user) return;
        s = s.replace("\r\n","\n").replace('\r','\n');
        if (!multi) s = s.replace('\n',' ');
        if (user && limit > 0 && !s.isEmpty()) {
            int room = limit - (content.length()-(b-a));
            s = s.substring(0,boundary(s,room));
            if (s.isEmpty() && a == b) return;
        }
        String next = content.substring(0,a)+s+content.substring(b);
        if (next.equals(content)) return;
        long now = clock.now();
        if (!typing || a != b || a != typingEnd || now-typedAt >= 1_000_000_000L) undo.push(snapshot());
        typingEnd = typing ? a+s.length() : -1;
        typedAt = now;
        if (undo.size() > 100) undo.removeLast();
        redo.clear();
        update(next,a+s.length(),a+s.length());
        model.set(next);
        setChanged();
    }
    private void restore(Deque<Snapshot> from,Deque<Snapshot> to) {
        if (readOnly || from.isEmpty()) return;
        typingEnd = -1;
        to.push(snapshot());
        Snapshot s = from.pop();
        update(s.text,s.anchor,s.cursor);
        model.set(content);
        setChanged();
    }
    public final class TextKey {
        private final KeyEvent event;
        private boolean active = true;
        private TextKey(KeyEvent event) { this.event = event; }
        public int key() { return event.key(); }
        public int modifiers() { return event.modifiers(); }
        private void check() { if (!active) throw new IllegalStateException("Expired text key"); }
        public String text() { check(); return content; }
        public void setText(String s) { check(); model.set(s); }
    }
    @Override protected void onFocus(boolean on) { pending = 0; typingEnd = -1; repaint(); }
    @Override public boolean charTyped(char ch,int mods) {
        if (readOnly || Character.isISOControl(ch) && !(multi && ch == '\n')) return false;
        if (Character.isHighSurrogate(ch)) { pending = ch; return true; }
        char high = pending;
        pending = 0;
        if (Character.isLowSurrogate(ch) && high == 0) return true;
        replace(left(),right(),Character.isLowSurrogate(ch) ? new String(new char[]{high,ch}) : String.valueOf(ch),true,true);
        return true;
    }
    private int next(int dir,boolean word) {
        int end = dir < 0 ? 0 : content.length();
        if (cursor == end) return end;
        return word ? wordEdge(cursor,dir) : adjacent(cursor,dir);
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        boolean shift = (mods&1)!=0, command = (mods&10)!=0;
        if (keyHook != null && (command || key >= 256 && key <= 269 || key == 335)) {
            TextKey event = new TextKey(new KeyEvent(key,scan,mods));
            try { if (keyHook.test(event)) return true; }
            finally { event.active = false; }
        }
        if (key == 257 || key == 335) {
            if (multi && mods == 0) { replace(left(),right(),"\n",true); return true; }
            if (submit == null || (multi ? mods != 2 && mods != 8 : mods != 0)) return false;
            submit.run();
            return true;
        }
        if (command) {
            Minecraft mc = Minecraft.getInstance();
            switch (key) {
                case 65 -> { select(0,content.length()); return true; }
                case 67,88 -> {
                    if (!password && mc != null && left()!=right()) {
                        mc.keyboardHandler.setClipboard(selection());
                        if (key == 88) replace(left(),right(),"",true);
                    }
                    return true;
                }
                case 86 -> { paste(mc == null ? "" : mc.keyboardHandler.getClipboard()); return true; }
                case 90,89 -> {
                    if (shift || key == 89) restore(redo,undo); else restore(undo,redo);
                    return true;
                }
            }
        }
        switch (key) {
            case 259,261 -> {
                int to = next(key == 259 ? -1 : 1,command);
                if (left()!=right()) replace(left(),right(),"",true);
                else replace(Math.min(cursor,to),Math.max(cursor,to),"",true);
            }
            case 262,263 -> {
                int to = !shift && left()!=right() ? (key == 262 ? right() : left()) : next(key == 262 ? 1 : -1,command);
                select(shift ? anchor : to,to);
            }
            case 268,269,264,265,266,267 -> {
                if (!multi && key < 268) return false;
                int to = vertical(key,command);
                select(shift ? anchor : to,to);
            }
            default -> { return false; }
        }
        return true;
    }
}
