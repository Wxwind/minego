package top.wxwind.minego.widget;

import top.wxwind.minego.node.*;
import top.wxwind.minego.layout.*;
import top.wxwind.minego.style.*;

public final class ZStack extends Container {
    public ZStack() {
        super(Flow.BOX);
        baseStyle(S.justify(Justify.CENTER), S.align(Align.CENTER));
    }
    private static float shift(Align align, float spare) {
        return align == Align.CENTER ? spare / 2 : align == Align.END ? spare : 0;
    }
    @Override protected void arrangeChildren(Rect box) {
        Insets p = style().padding() == null ? Insets.ZERO : style().padding();
        float w = Math.max(0, box.width() - p.horizontal()), h = Math.max(0, box.height() - p.vertical());
        for (Node child : children()) {
            if (!child.visible()) continue;
            Size size = child.measureOuter(Constraints.loose(w, h));
            Align x = child.justifySelf(), y = child.alignSelf();
            if (x == null) x = style().justify() == Justify.END ? Align.END
                    : style().justify() == Justify.START ? Align.START : Align.CENTER;
            if (y == null) y = style().align();
            float cw = x == Align.STRETCH ? w : size.width(), ch = y == Align.STRETCH ? h : size.height();
            float dx = shift(x, w - cw);
            child.arrangeOuter(new Rect(box.x() + p.left() + (rtl() ? w - cw - dx : dx),
                    box.y() + p.top() + shift(y, h - ch), cw, ch));
        }
    }
}
