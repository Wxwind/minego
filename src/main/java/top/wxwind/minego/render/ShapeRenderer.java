package top.wxwind.minego.render;
import net.minecraft.client.gui.GuiGraphics;
final class ShapeRenderer {
    private ShapeRenderer() {}
    static void bordered(GuiGraphics g, int x, int y, int w, int h, int radius, int width, int border, int fill) {
        rounded(g, x, y, w, h, radius, border);
        rounded(g, x + width, y + width, w - width * 2, h - width * 2, Math.max(0, radius - width), fill);
    }
    static void rounded(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0)
            return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int dy = 0; dy < r; dy++) {
            double cy = r - dy - .5;
            int inset = r - (int) Math.floor(Math.sqrt(Math.max(0, r * r - cy * cy)));
            g.fill(x + inset, y + dy, x + w - inset, y + dy + 1, color);
            g.fill(x + inset, y + h - dy - 1, x + w - inset, y + h - dy, color);
        }
    }
}
