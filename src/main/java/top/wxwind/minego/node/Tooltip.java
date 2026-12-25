package top.wxwind.minego.node;

import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.Rect;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.style.Align;

public final class Tooltip {
    public enum Side { TOP, BOTTOM, LEFT, RIGHT }
    enum Anchor { BOX, POINTER, FOLLOW }
    Anchor anchor = Anchor.BOX;
    Component text;
    boolean onlyTruncated;
    Side side = Side.TOP;
    Align align = Align.CENTER;
    float offset = 6;

    /** One tooltip per window. Disabled buttons may still explain why they are disabled. */
    public static final class Host {
        private Node target;
        private long since;
        private boolean keyboard, dismissed;
        private float x, y;
        public void dismiss() { dismissed = true; }
        public void update(Node hit, boolean keys, double px, double py, long time) {
            while (hit != null && hit.tooltipOptions() == null) hit = hit.parent();
            if (target != hit || keyboard != keys) {
                target = hit;
                since = time;
                keyboard = keys;
                dismissed = false;
                x = (float)px;
                y = (float)py;
            }
            if (hit != null && hit.tooltipOptions().anchor == Anchor.FOLLOW) {
                x = (float)px;
                y = (float)py;
            }
        }
        public Component content(long time) {
            if (target == null || !target.valid() || dismissed || !keyboard && time - since < 600_000_000L)
                return null;
            Tooltip tip = target.tooltipOptions();
            if (tip.onlyTruncated && !target.textCut()) return null;
            return tip.text != null ? tip.text : tip.onlyTruncated ? target.semantics().label() : null;
        }
        public void paint(PaintContext c, long time, int width, int height) {
            Component text = content(time);
            if (text == null || text.getString().isEmpty() || width <= 10 || height <= 8) return;
            Tooltip tip = target.tooltipOptions();
            Rect r = keyboard || tip.anchor == Anchor.BOX ? target.screenBounds() : new Rect(x, y, 0, 0);
            var lines = c.font().split(text, width - 10);
            int w = Math.min(width, 10 + lines.stream().mapToInt(line -> c.font().width(line)).max().orElse(0));
            int h = 8 + lines.size() * c.font().lineHeight;
            float f = tip.align == Align.START ? 0 : tip.align == Align.END ? 1 : .5f;
            float left = r.x() + f * (r.width() - w), top = r.y() + f * (r.height() - h);
            if (tip.side == Side.LEFT || tip.side == Side.RIGHT) {
                float before = r.x() - tip.offset - w, after = r.right() + tip.offset;
                left = (tip.side == Side.LEFT ? before >= 0 : after + w > width) ? before : after;
            } else {
                float before = r.y() - tip.offset - h, after = r.bottom() + tip.offset;
                top = (tip.side == Side.TOP ? before >= 0 : after + h > height) ? before : after;
            }
            int tx = Math.clamp(Math.round(left), 0, width - w);
            int ty = Math.clamp(Math.round(top), 0, Math.max(0, height - h));
            c.fill(new Rect(tx, ty, w, h), 0xf0201d27, 3);
            for (var line : lines) {
                if (ty + 4 + c.font().lineHeight > height) break;
                c.graphics().drawString(c.font(), line, tx + 5, ty + 4, 0xffffffff, false);
                ty += c.font().lineHeight;
            }
        }
    }
}
