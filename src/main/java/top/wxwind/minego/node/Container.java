package top.wxwind.minego.node;

import top.wxwind.minego.layout.*;
import top.wxwind.minego.style.*;

import java.util.ArrayList;
import java.util.List;

public class Container extends Node {
    private final Flow flow;
    private float dividerWidth;
    private int dividerColor;
    public Container dividers(float width, int color) {
        dividerWidth = width;
        dividerColor = color;
        repaint();
        return this;
    }
    @Override protected void paintSelf(top.wxwind.minego.render.PaintContext context) {
        super.paintSelf(context);
        if (dividerWidth <= 0 || flow != Flow.ROW && flow != Flow.COLUMN) return;
        Rect last = null;
        for (Node child : children()) {
            if (!child.visible()) continue;
            Rect r = child.bounds();
            if (last != null) {
                Rect line = flow == Flow.ROW
                        ? new Rect((last.right() + r.x() - dividerWidth) / 2, bounds().y(), dividerWidth, bounds().height())
                        : new Rect(bounds().x(), (last.bottom() + r.y() - dividerWidth) / 2, bounds().width(), dividerWidth);
                if (line.x() >= bounds().x() && line.y() >= bounds().y()
                        && line.right() <= bounds().right() && line.bottom() <= bounds().bottom())
                    context.fill(line, dividerColor, 0);
            }
            last = r;
        }
    }
    public Container(Flow flow) {
        this.flow = flow;
    }
    @Override
    protected Size measureContent(Constraints c) {
        var items = children().stream().filter(Node::visible).toList();
        if (flow == Flow.BOX)
            return super.measureContent(c);
        float gap = style().gap() == null ? 0 : style().gap();
        float w = 0, h = 0;
        if (flow == Flow.GRID) {
            int cols = style().columns() == null ? 1 : style().columns();
            float cell = Math.max(0, (c.maxWidth() - gap * (cols - 1)) / cols);
            float[] rows = new float[(items.size() + cols - 1) / cols];
            for (int i = 0; i < items.size(); i++) {
                Size s = items.get(i).measureOuter(Constraints.loose(cell, c.maxHeight()));
                rows[i / cols] = Math.max(rows[i / cols], s.height());
            }
            for (float row : rows) h += row;
            h += Math.max(0, rows.length - 1) * gap;
            return new Size(c.maxWidth(), h);
        }
        float ascent = 0, descent = 0;
        for (Node child : items) {
            Size s = child.measureOuter(c);
            if (flow == Flow.ROW) {
                w += s.width();
                h = Math.max(h, s.height());
                if (style().align() == Align.BASELINE) {
                    float y = child.outerBaseline(s.height());
                    ascent = Math.max(ascent, y);
                    descent = Math.max(descent, s.height() - y);
                    h = Math.max(h, ascent + descent);
                }
            } else {
                h += s.height();
                w = Math.max(w, s.width());
            }
        }
        if (items.size() > 1) {
            if (flow == Flow.ROW)
                w += gap * (items.size() - 1);
            else
                h += gap * (items.size() - 1);
        }
        return new Size(w, h);
    }
    @Override
    protected void arrangeChildren(Rect value) {
        var items = children().stream().filter(Node::visible).toList();
        Insets p = style().padding() == null ? Insets.ZERO : style().padding();
        Rect in = new Rect(value.x() + p.left(), value.y() + p.top(), Math.max(0, value.width() - p.horizontal()),
                Math.max(0, value.height() - p.vertical()));
        if (flow == Flow.BOX) {
            for (Node child : items) {
                Size s = child.measureOuter(Constraints.loose(in.width(), in.height()));
                child.arrangeOuter(aligned(child, in, s));
            }
            return;
        }
        float gap = style().gap() == null ? 0 : style().gap();
        if (flow == Flow.GRID) {
            int cols = style().columns() == null ? 1 : style().columns();
            float cellW = Math.max(0, (in.width() - gap * (cols - 1)) / cols);
            List<Float> heights = new ArrayList<>();
            List<Size> measured = new ArrayList<>(items.size());
            for (int i = 0; i < items.size(); i++) {
                int row = i / cols;
                while (heights.size() <= row) heights.add(0f);
                Size s = items.get(i).measureOuter(Constraints.loose(cellW, in.height()));
                measured.add(s);
                heights.set(row, Math.max(heights.get(row), s.height()));
            }
            float y = in.y();
            for (int i = 0; i < items.size(); i++) {
                int row = i / cols, col = i % cols;
                if (col == 0 && row > 0)
                    y += heights.get(row - 1) + gap;
                Node child = items.get(i);
                Rect cell = new Rect(in.x() + (rtl() ? cols - col - 1 : col) * (cellW + gap), y, cellW, heights.get(row));
                child.arrangeOuter(aligned(child, cell, measured.get(i)));
            }
            return;
        }
        boolean row = flow == Flow.ROW;
        float available = row ? in.width() : in.height(), cursor = row ? in.x() : in.y();
        float spare = available - Math.max(0, items.size() - 1) * gap;
        List<Size> sizes = new ArrayList<>(items.size());
        float[] mainSizes = new float[items.size()];
        float[] weights = null;
        for (int i = 0; i < items.size(); i++) {
            Node child = items.get(i);
            Size s = child.measureOuter(Constraints.loose(in.width(), in.height()));
            sizes.add(s);
            Length main = row ? child.style().width() : child.style().height();
            if (main == null && child.flexibleSpace()) main = Length.FILL;
            if (main != null && (main.unit() == Length.Unit.FILL || main.unit() == Length.Unit.FR)) {
                if (weights == null)
                    weights = new float[items.size()];
                weights[i] = main.unit() == Length.Unit.FR ? Math.max(0, main.value()) : 1;
                mainSizes[i] = weights[i] > 0 ? margin(child, row) : limit(child, row, 0);
            } else {
                mainSizes[i] = row ? s.width() : s.height();
            }
            spare -= mainSizes[i];
        }
        if (weights != null)
            spare = resolveFlexible(items, row, weights, mainSizes, spare);
        if (spare > 0) {
            Justify justify = style().justify() == null ? Justify.START : style().justify();
            if (justify == Justify.CENTER)
                cursor += spare / 2;
            else if (justify == Justify.END)
                cursor += spare;
            else if (justify == Justify.SPACE_BETWEEN && items.size() > 1)
                gap += spare / (items.size() - 1);
            else if (justify == Justify.SPACE_AROUND && !items.isEmpty()) {
                gap += spare / items.size();
                cursor += spare / items.size() / 2;
            } else if (justify == Justify.SPACE_EVENLY && !items.isEmpty()) {
                gap += spare / (items.size() + 1);
                cursor += spare / (items.size() + 1);
            }
        }
        float baseline = 0;
        if (row && style().align() == Align.BASELINE)
            for (int i = 0; i < items.size(); i++)
                baseline = Math.max(baseline, items.get(i).outerBaseline(sizes.get(i).height()));
        for (int i = 0; i < items.size(); i++) {
            Node child = items.get(i);
            Size s = sizes.get(i);
            float mainSize = mainSizes[i];
            Align align = child.alignSelf() == null ? style().align() : child.alignSelf();
            if (flow == Flow.ROW) {
                float h = align == Align.STRETCH ? limit(child, false, in.height()) : s.height();
                float y = align == Align.BASELINE
                        ? in.y() + baseline - child.outerBaseline(h) : cross(in.y(), in.height(), h, align);
                float x = rtl() ? in.right() - (cursor - in.x()) - mainSize : cursor;
                child.arrangeOuter(new Rect(x, y, mainSize, h));
            } else {
                float w = align == Align.STRETCH ? limit(child, true, in.width()) : s.width();
                float x = cross(in.x(), in.width(), w, align);
                if (rtl()) x = in.right() - w - (x - in.x());
                child.arrangeOuter(new Rect(x, cursor, w, mainSize));
            }
            cursor += mainSize + gap;
        }
    }
    private static float margin(Node child, boolean horizontal) {
        Insets m = child.style().margin();
        return m == null ? 0 : horizontal ? m.horizontal() : m.vertical();
    }
    private static float limit(Node child, boolean horizontal, float outer) {
        Style s = child.style();
        Float min = horizontal ? s.minWidth() : s.minHeight();
        Float max = horizontal ? s.maxWidth() : s.maxHeight();
        float margin = margin(child, horizontal);
        float value = Math.max(0, outer - margin);
        if (min != null)
            value = Math.max(value, min);
        if (max != null)
            value = Math.min(value, max);
        return value + margin;
    }
    // MyGo ui/layout_flex.go resolveFlexible, for the zero-basis FILL/FR subset.
    // Freeze only limits in the direction of the net violation, then redistribute.
    private static float resolveFlexible(
            List<Node> items, boolean row, float[] weights, float[] sizes, float space) {
        while (true) {
            double sum = 0;
            for (float weight : weights) sum += weight;
            if (sum <= 0)
                return space;
            double unit = Math.max(0, space) / sum;
            float violation = 0, used = 0;
            for (int i = 0; i < weights.length; i++) {
                if (weights[i] <= 0)
                    continue;
                Node child = items.get(i);
                float margin = margin(child, row);
                float proposed = margin + (float) (unit * weights[i]);
                sizes[i] = limit(child, row, proposed);
                violation += sizes[i] - proposed;
                used += sizes[i] - margin;
            }
            if (Math.abs(violation) < 0.0001f)
                return space - used;
            for (int i = 0; i < weights.length; i++) {
                if (weights[i] <= 0)
                    continue;
                float margin = margin(items.get(i), row);
                float proposed = margin + (float) (unit * weights[i]);
                if (violation > 0 ? sizes[i] > proposed : sizes[i] < proposed) {
                    weights[i] = 0;
                    space -= sizes[i] - margin;
                }
            }
        }
    }
    private Rect aligned(Node child, Rect in, Size s) {
        float w = style().align() == Align.STRETCH ? limit(child, true, in.width()) : s.width(),
              h = style().align() == Align.STRETCH ? limit(child, false, in.height()) : s.height();
        return new Rect(horizontal(in, w), cross(in.y(), in.height(), h), w, h);
    }
    private float horizontal(Rect in, float w) {
        float x = cross(in.x(), in.width(), w);
        return rtl() ? in.right() - w - (x - in.x()) : x;
    }
    private float cross(float start, float available, float size) {
        return cross(start, available, size, style().align());
    }
    private float cross(float start, float available, float size, Align align) {
        return switch (align == null ? Align.START : align) {
            case START, STRETCH, BASELINE -> start;
            case CENTER -> start + (available - size) / 2;
            case END -> start + available - size;
        };
    }
}
