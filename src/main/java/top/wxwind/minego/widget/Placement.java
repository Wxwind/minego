package top.wxwind.minego.widget;

import top.wxwind.minego.layout.*;
import top.wxwind.minego.style.Align;

public record Placement(Side side, Align align, float offset, float edgeMargin, boolean matchWidth, boolean swallowOutside) {
    public enum Side { BOTTOM, TOP, RIGHT, LEFT }
    public static final Placement DEFAULT = new Placement(Side.BOTTOM,Align.START,4,4,false,false);
    public Placement(Side side, Align align) { this(side,align,4,4,false,false); }
    public float margin() { return edgeMargin==0 ? 4 : Math.max(0,edgeMargin); }
    public Rect fit(Rect a, Size size, float width, float height, boolean rtl) {
        float m = Math.min(margin(),Math.min(width,height)/2);
        float w = Math.min(matchWidth ? a.width() : size.width(),width-2*m);
        float h = Math.min(size.height(),height-2*m);
        float fraction = align==Align.END ? 1 : align==Align.CENTER ? .5f : 0;
        boolean vertical = side==Side.TOP || side==Side.BOTTOM;
        boolean before = side==Side.TOP || side==Side.LEFT;
        float prior = (vertical ? a.y() : a.x())-offset-m;
        float after = (vertical ? height-a.bottom() : width-a.right())-offset-m;
        if ((vertical ? h : w) > (before ? prior : after) && (before ? after>prior : prior>after)) before=!before;
        float x,y;
        if (vertical) {
            h = Math.min(h,Math.max(0,before ? prior : after));
            y = before ? a.y()-offset-h : a.bottom()+offset;
            x = a.x()+(a.width()-w)*(rtl ? 1-fraction : fraction);
        } else {
            x = before ? a.x()-offset-w : a.right()+offset;
            y = a.y()+(a.height()-h)*fraction;
        }
        return new Rect(Math.clamp(x,m,Math.max(m,width-m-w)),Math.clamp(y,m,Math.max(m,height-m-h)),w,h);
    }
}
