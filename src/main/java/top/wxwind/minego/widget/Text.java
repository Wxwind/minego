package top.wxwind.minego.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.node.Semantics;
import top.wxwind.minego.reactive.Binding;
import top.wxwind.minego.render.PaintContext;
import top.wxwind.minego.motion.*;

import java.util.function.Supplier;

public final class Text extends Node {
    private Component text = Component.empty(), previous = Component.empty();
    private ContentTransition contentTransition;
    private final AnimatedFloat progress;
    private boolean start, middle;
    private boolean preserve;
    public Text preserveSpaces() { preserve = true; relayout(); return this; }
    private Component measuredText() {
        String s = text.getString();
        if (preserve || !s.endsWith(" ")) return text;
        return Component.literal(s.stripTrailing()).withStyle(text.getStyle());
    }
    public int indexAt(float x) {
        String s = text.getString();
        float prev = 0;
        for (int i = 0; i < s.length();) {
            int next = s.offsetByCodePoints(i, 1);
            float right = naturalWidth(Component.literal(s.substring(0, next)).withStyle(text.getStyle()));
            if (x < (prev + right) / 2) return i;
            prev = right;
            i = next;
        }
        return s.length();
    }
    public record Mark(int start, int end) {}
    public java.util.List<Mark> matches() {
        var terms = highlightTerms();
        if (terms.isEmpty()) return java.util.List.of();
        var marks = new java.util.ArrayList<Mark>();
        String s = text.getString();
        for (int i = 0; i < s.length();) {
            int end = i;
            for (String term : terms)
                if (!term.isEmpty() && s.regionMatches(true, i, term, 0, term.length())) {
                    end = i + term.length();
                    break;
                }
            if (end > i) { marks.add(new Mark(i, end)); i = end; }
            else i = s.offsetByCodePoints(i, 1);
        }
        return marks;
    }
    private void markRange(PaintContext c, int from, int to, int color) {
        String s = text.getString();
        if (to > s.length()) return;
        int left = c.font().width(s.substring(0, from)), right = c.font().width(s.substring(0, to));
        c.fill(new Rect(left, 0, right - left, c.font().lineHeight), color, 0);
    }
    public Text truncateStart() { start = true; repaint(); return this; }
    public Text truncateMiddle() { middle = true; repaint(); return this; }
    private float naturalWidth(Component value) {
        var mc = Minecraft.getInstance();
        var font = mc == null ? null : mc.font;
        float line = font == null ? 9 : font.lineHeight;
        float scale = inheritedFontSize() / line;
        String s = value.getString();
        return scale * (font == null ? s.codePointCount(0, s.length()) * 6 : font.width(value));
    }
    @Override protected boolean textCut() {
        return bounds().width() > 0 && naturalWidth(measuredText()) > bounds().width();
    }
    public Component displayedText() {
        if ((!start && !middle) || !textCut()) return text;
        String s = text.getString();
        int count = s.codePointCount(0, s.length()), lo = 0, hi = count - 1;
        Component best = Component.empty();
        while (lo <= hi) {
            int n = (lo + hi) >>> 1;
            int prefix = start ? 0 : n / 2;
            String cut = s.substring(0, s.offsetByCodePoints(0, prefix)) + "…"
                    + s.substring(s.offsetByCodePoints(0, count - n + prefix));
            Component candidate = Component.literal(cut).withStyle(text.getStyle());
            if (naturalWidth(candidate) <= bounds().width()) {
                best = candidate;
                lo = n + 1;
            } else hi = n - 1;
        }
        return best;
    }
    public Text(Component value) {
        progress = new AnimatedFloat(1, Animations.SMOOTH);
        owner().own(progress);
        text = value;
        semantics(new Semantics(Semantics.Role.TEXT, value, null, false, false));
    }
    public Text(Supplier<Component> value) {
        progress = new AnimatedFloat(1, Animations.SMOOTH);
        owner().own(progress);
        new Binding<>(owner(), value, v -> {
            if (contentTransition != null && !text.equals(v)) {
                previous = text;
                progress.jump(0);
                progress.animate(1, contentTransition.animation());
            }
            text = v;
            semantics(new Semantics(Semantics.Role.TEXT, v, null, false, false));
            mark(7);
        });
    }
    public Text contentTransition(ContentTransition value) {
        contentTransition = value;
        return this;
    }
    public Component value() {
        return text;
    }
    @Override
    protected Size measureContent(Constraints c) {
        var mc = Minecraft.getInstance();
        var f = mc == null ? null : mc.font;
        float line = f == null ? 9 : f.lineHeight,
              scale = inheritedFontSize() / line;
        return new Size(c.width(naturalWidth(measuredText())), c.height(line * scale));
    }
    @Override
    protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        int color = inheritedTextColor();
        float p = progress.peek(),
              scale = inheritedFontSize() / c.font().lineHeight;
        c.pose().pushPose();
        try {
            c.pose().translate(bounds().x(), bounds().y(), 0);
            c.pose().scale(scale, scale, 1);
            if (!(start || middle) || !textCut()) {
                for (Mark m : matches()) markRange(c, m.start(), m.end(), 0x99efb641);
                for (var part : selectedTexts())
                    if (part.id() == id()) markRange(c, part.start(), part.end(), 0x99558ddd);
            }
            if (contentTransition != null && p < 1)
                c.text(previous, 0, 0, alpha(color, 1 - p));
            c.text(displayedText(), 0, 0, alpha(color, p));
        } finally {
            c.pose().popPose();
        }
    }
    private static int alpha(int color, float opacity) {
        return (Math.round(((color >>> 24) & 255) * opacity) << 24) | (color & 0xFFFFFF);
    }
}
