package top.wxwind.minego.widget;

/** Half-open code point interval. Zero colors and null bold inherit preceding attributes. */
public record TextRange(int start, int end, int color, Boolean bold, int background,
                        float radius, float borderWidth, int borderColor, float paddingX) {
    public TextRange(int start, int end, int color) { this(start,end,color,null,0,0,0,0,0); }
    boolean boxed() { return background != 0 || borderWidth > 0 || paddingX > 0; }
}
