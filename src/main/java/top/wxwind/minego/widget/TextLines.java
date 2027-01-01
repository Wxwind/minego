package top.wxwind.minego.widget;

import java.util.List;
import top.wxwind.minego.layout.Point;

/** Geometry of logical lines, with soft row starts relative to each line in code points. */
public record TextLines(Point origin, float scrollX, float scrollY, List<Float> tops, List<List<Integer>> starts) {
    public int count() { return starts.size(); }
    public float top(int i) { return tops.get(Math.clamp(i,0,count())); }
    public float height() { return top(count()); }
    public int at(float y) {
        int i = java.util.Collections.binarySearch(tops,y);
        return Math.clamp(i < 0 ? -i-2 : i,0,count()-1);
    }
    public List<Integer> rows(int i) { return starts.get(i); }
}
