package top.wxwind.minego.layout;
public record Rect(float x, float y, float width, float height) {
    public static final Rect ZERO = new Rect(0, 0, 0, 0);
    public boolean contains(double px, double py) {
        return px >= x && py >= y && px < x + width && py < y + height;
    }
    public float right() {
        return x + width;
    }
    public float bottom() {
        return y + height;
    }
}
