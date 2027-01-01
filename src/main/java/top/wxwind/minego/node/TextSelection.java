package top.wxwind.minego.node;

import java.util.*;
import net.minecraft.client.Minecraft;
import top.wxwind.minego.layout.Point;
import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.widget.Text;

/** Selection across retained labels. Offsets use UTF-16, matching EditBox. */
public final class TextSelection {
    public record Part(long id, int start, int end, String text) {}
    private record Cursor(int row, int index) {}
    private final Node root;
    private final Signal<List<Part>> parts = new Signal<>(List.of());
    private final Signal<Boolean> selecting = new Signal<>(false);
    private Cursor anchor;
    private List<Text> selectedRows=List.of();
    private List<String> originals=List.of();
    private Cursor first,last;
    private void refresh() {
        if (first==null) return;
        boolean changed=false;
        for (int i=0;i<selectedRows.size();i++) {
            Text text=selectedRows.get(i);
            if (!text.valid() || !text.attachedTo(root) || !text.interactive()) { clear(); return; }
            String now=text.value().getString(),old=originals.get(i);
            if (!now.startsWith(old)) { clear(); return; }
            changed|=!now.equals(old);
        }
        if (changed) set(selectedRows,first,last);
    }
    java.util.function.Function<List<Part>,String> format;
    String copyText() {
        var selected=parts.peek();
        if (selected.isEmpty()) return "";
        return format==null?String.join("\n",selected.stream().map(Part::text).toList()):
                Objects.requireNonNullElse(format.apply(selected),"");
    }
    TextSelection(Node root) {
        this.root = root;
        root.watchLayout(this::refresh);
        root.focusable(true).onPointer(this::pointer).onKey(this::key);
    }
    public List<Part> parts() { return parts.get(); }
    public boolean selecting() { return selecting.get(); }
    void clear() {
        first=last=null;
        selectedRows=List.of();
        originals=List.of();
        anchor = null; selecting.set(false); parts.set(List.of()); }
    private void collect(Node node, List<Text> rows) {
        if (!node.interactive() || node.excludedFromSelection()) return;
        if (node != root && node.focusable()) return;
        if (node instanceof Text text) rows.add(text);
        else for (Node child : node.children()) collect(child, rows);
    }
    private Cursor cursor(List<Text> rows, Point p) {
        float distance = Float.POSITIVE_INFINITY;
        Cursor result = null;
        for (int i = 0; i < rows.size(); i++) {
            Text text = rows.get(i);
            Point local = text.windowToLocal(p.x(), p.y());
            float dx = local.x() - Math.clamp(local.x(), 0, text.bounds().width());
            float dy = local.y() - Math.clamp(local.y(), 0, text.bounds().height());
            float d = dx * dx + dy * dy;
            if (d < distance) {
                distance = d;
                result = new Cursor(i, text.indexAt(local.x(),local.y()));
            }
        }
        return result;
    }
    private void set(List<Text> rows, Cursor a, Cursor b) {
        if (a == null || b == null || a.row >= rows.size() || b.row >= rows.size()) { clear(); return; }
        if (a.row > b.row || a.row == b.row && a.index > b.index) { set(rows, b, a); return; }
        List<Part> out = new ArrayList<>();
        for (int i = a.row; i <= b.row; i++) {
            Text text = rows.get(i);
            String s = text.value().getString();
            int start = i == a.row ? a.index : 0;
            int end = i == b.row ? Math.min(b.index, s.length()) : s.length();
            if (start < end) out.add(new Part(text.id(), start, end, s.substring(start, end)));
        }
        selectedRows=List.copyOf(rows.subList(a.row,b.row+1));
        originals=selectedRows.stream().map(text -> text.value().getString()).toList();
        first=new Cursor(0,a.index);
        last=new Cursor(b.row-a.row,Math.min(b.index,originals.getLast().length()));
        parts.set(List.copyOf(out));
    }
    private void pointer(Node.PointerEvent e) {
        if (e.button() != 0) return;
        if (e.kind() == Node.PointerKind.CANCEL) { clear(); return; }
        List<Text> rows = new ArrayList<>();
        collect(root, rows);
        Cursor at = cursor(rows, e.window());
        if (e.kind() == Node.PointerKind.PRESS) {
            anchor = at;
            selecting.set(at != null);
        }
        set(rows, anchor, at);
        if (e.kind() == Node.PointerKind.RELEASE) { selecting.set(false); anchor = null; }
    }
    private boolean key(Node.KeyEvent event) {
        if (event.modifiers()!=2 && event.modifiers()!=8 || !root.focused()) return false;
        return command(event.key());
    }
    boolean command(int key) {
        if (key==65) {
            List<Text> rows = new ArrayList<>();
            collect(root, rows);
            if (rows.isEmpty()) return false;
            set(rows, new Cursor(0, 0), new Cursor(rows.size() - 1, Integer.MAX_VALUE));
            return true;
        }
        if (key!=67 || parts.peek().isEmpty()) return false;
        String content=copyText();
        Minecraft client = Minecraft.getInstance();
        if (client != null) client.keyboardHandler.setClipboard(content);
        return true;
    }
}
