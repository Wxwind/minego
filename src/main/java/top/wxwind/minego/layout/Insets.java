package top.wxwind.minego.layout;
public record Insets(float top, float right, float bottom, float left) {
    public static final Insets ZERO = new Insets(0, 0, 0, 0);
    public static Insets all(float value) {
        return new Insets(value, value, value, value);
    }
    public static Insets symmetric(float vertical, float horizontal) {
        return new Insets(vertical, horizontal, vertical, horizontal);
    }
    public float horizontal() {
        return left + right;
    }
    public float vertical() {
        return top + bottom;
    }
}
