package top.wxwind.minego.widget;

import top.wxwind.minego.node.*;
import top.wxwind.minego.layout.*;

/** Wrap actions as whole buttons, trailing aligned on each line. */
public final class AlertActions extends Container {
    public AlertActions() { super(Flow.ROW); }
    @Override protected Size measureContent(Constraints c) { return lines(c.maxWidth(),null); }
    @Override protected void arrangeChildren(Rect r) { lines(r.width(),r); }
    private Size lines(float available,Rect area) {
        float width=0,y=0;
        var nodes=children();
        for (int i=0;i<nodes.size();) {
            int start=i;
            float line=0,h=0;
            while (i<nodes.size()) {
                Size size=nodes.get(i).measureWithin(available,Float.POSITIVE_INFINITY);
                if (i>start && line+8+size.width()>available) break;
                line+=(i==start?0:8)+size.width();
                h=Math.max(h,size.height());
                i++;
            }
            if (area!=null) {
                float x=area.right()-line;
                for (int n=start;n<i;n++) {
                    Node node=nodes.get(n);
                    float w=node.measureWithin(available,h).width();
                    node.arrange(new Rect(x,area.y()+y,w,h));
                    x+=w+8;
                }
            }
            y+=h+(i<nodes.size()?8:0);
            width=Math.max(width,line);
        }
        return new Size(width,y);
    }
}
