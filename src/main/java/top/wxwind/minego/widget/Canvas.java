package top.wxwind.minego.widget;
import top.wxwind.minego.node.Node;
import top.wxwind.minego.render.PaintContext;
public class Canvas extends Node {
    @FunctionalInterface
    public interface Painter {
        void paint(Canvas node, PaintContext context);
    }
    private final Painter painter;
    public Canvas(Painter painter) {
        this.painter = painter;
    }
    @Override
    protected void paintSelf(PaintContext c) {
        super.paintSelf(c);
        if (painter != null)
            painter.paint(this, c);
    }
}
