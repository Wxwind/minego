package top.wxwind.minego.node;

import java.time.Duration;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.Rect;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.style.Align;

public final class Tooltip {
    public enum Side { TOP, BOTTOM, LEFT, RIGHT }
    enum Anchor { BOX, POINTER, FOLLOW }
    Anchor anchor = Anchor.BOX;
    Node.Orientation axes=Node.Orientation.BOTH;
    java.util.function.Consumer<Container> render;
    Component text;
    boolean onlyTruncated;
    Side side = Side.TOP;
    Align align = Align.CENTER;
    float offset = 6;

    /** One tooltip per window. Disabled buttons may still explain why they are disabled. */
    public static final class Host {
        private Node target, mountedFor;
        private Container panel;
        private long since, hiddenAt, lastUpdate;
        private boolean keyboard, dismissed, shown, hasHidden, away;
        private float x, y;

        private void hide(long time) {
            if (shown) {
                hiddenAt = time;
                hasHidden = true;
                shown = false;
            }
        }
        public void dismiss() { dismiss(lastUpdate); }
        public void dismiss(long time) {
            dismissed = true;
            hide(time);
        }
        private static long nanos(Duration duration) {
            try {
                return duration.toNanos();
            } catch (ArithmeticException overflow) {
                return Long.MAX_VALUE;
            }
        }
        private long delay(Node hit, long time) {
            var theme = hit.theme();
            Duration delay = theme.tooltipDelay();
            if (delay.isNegative()) return 0;
            long ns = delay.isZero() ? 600_000_000L : nanos(delay);
            Duration warm = theme.tooltipWarm();
            if (hasHidden && !warm.isNegative()) {
                // Calculate floor(2 * ns / 3) without overflowing long.
                long window = warm.isZero() ? ns / 3 * 2 + ns % 3 * 2 / 3 : nanos(warm);
                if (time - hiddenAt <= window) return 0;
            }
            return ns;
        }
        private static Component text(Node node) {
            if (node == null) return null;
            Tooltip tip = node.tooltipOptions();
            if (tip == null || !node.valid() || tip.onlyTruncated && !node.textCut()) return null;
            Component value = tip.text != null ? tip.text : tip.onlyTruncated ? node.semantics().label() : null;
            return value == null || value.getString().isEmpty() ? null : value;
        }
        public void scrolled(Node container, long time) {
            hasHidden = false;
            if (target == null || !target.attachedTo(container)) return;
            away |= shown;
            shown = false;
            since = time;
        }
        public void pointerMoved(long time) {
            if (away) {
                away = false;
                since = time;
            }
        }
        public void removed(Node subtree, long time) {
            if (target != null && target.attachedTo(subtree)) {
                hide(time);
                target = null;
            }
        }
        public void update(Node hit, boolean keys, double px, double py, long time) {
            lastUpdate = time;
            while (hit != null && text(hit) == null) hit = hit.parent();
            if (target != hit) {
                hide(time);
                target = hit;
                since = time;
                dismissed = away = false;
            }
            keyboard = keys;
            if (hit == null || dismissed || away) return;
            // Recheck reactive settings while waiting, with warmth measured at entry.
            if (!shown && (keys || time - since >= delay(hit, since))) {
                shown = true;
                x = (float)px;
                y = (float)py;
            }
            if (hit.tooltipOptions().anchor == Anchor.FOLLOW) {
                x = (float)px;
                y = (float)py;
            }
        }
        public Component content(long time) {
            return shown ? text(target) : null;
        }
        private Rect anchor(Tooltip tip) {
            Rect r=target.screenBounds();
            if (keyboard || tip.anchor==Anchor.BOX) return r;
            return switch (tip.axes) {
                case BOTH -> new Rect(x,y,0,0);
                case HORIZONTAL -> new Rect(x,r.y(),0,r.height());
                case VERTICAL -> new Rect(r.x(),y,r.width(),0);
            };
        }
        public void layout(top.wxwind.minego.runtime.UiRuntime runtime,Node root,int width,int height) {
            Component text=content(runtime.now());
            boolean custom=text!=null && (target.tooltipOptions().render!=null || runtime.tooltipStyle()!=null);
            if (panel!=null && (!custom || target!=mountedFor || !panel.valid())) {
                panel.close(); panel=null; mountedFor=null;
            }
            if (!custom) return;
            Tooltip tip=target.tooltipOptions();
            if (panel==null) {
                mountedFor=target;
                runtime.children(root,() -> {
                    panel=top.wxwind.minego.Ui.column();
                    panel.windowLayer().ignoreInput(true).themeScope(target::observeTheme);
                    if (tip.render==null) {
                        panel.themedStyle(t -> top.wxwind.minego.style.S.of(
                                top.wxwind.minego.style.S.background(t.inverse()),top.wxwind.minego.style.S.textColor(t.inverseText()),
                                top.wxwind.minego.style.S.padding(4,5),top.wxwind.minego.style.S.radius(t.radius())));
                        panel.children(() -> top.wxwind.minego.Ui.text(() -> tip.text==null?mountedFor.semantics().label():tip.text));
                    } else panel.children(() -> tip.render.accept(panel));
                    if (runtime.tooltipStyle()!=null) panel.style(runtime.tooltipStyle());
                });
            }
            var size=panel.measureWithin(width,height);
            panel.arrange(place(tip,width,height,Math.round(size.width()),Math.round(size.height())));
        }
        private Rect place(Tooltip tip,int width,int height,int w,int h) {
            Rect r=anchor(tip);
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
            return new Rect(tx,ty,w,h);
        }
        public void paint(PaintContext c,long time,int width,int height) {
            Component text=content(time);
            if (panel!=null || text==null || width<=10 || height<=8) return;
            var palette=target.theme();
            var lines=c.font().split(palette.applyFont(text),width-10);
            int w=Math.min(width,10+lines.stream().mapToInt(line -> c.font().width(line)).max().orElse(0));
            int h=8+lines.size()*c.font().lineHeight;
            Rect r=place(target.tooltipOptions(),width,height,w,h);
            int tx=(int)r.x(),ty=(int)r.y();
            c.fill(new Rect(tx, ty, w, h), palette.inverse(), palette.radius());
            for (var line : lines) {
                if (ty + 4 + c.font().lineHeight > height) break;
                c.graphics().drawString(c.font(), line, tx + 5, ty + 4, palette.inverseText(), false);
                ty += c.font().lineHeight;
            }
        }
    }
}
