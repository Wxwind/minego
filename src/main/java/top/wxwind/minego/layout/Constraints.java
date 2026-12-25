package top.wxwind.minego.layout;
public record Constraints(float minWidth, float maxWidth, float minHeight, float maxHeight) {
    public static Constraints tight(float width, float height) {
        return new Constraints(width, width, height, height);
    }
    public static Constraints loose(float width, float height) {
        return new Constraints(0, Math.max(0, width), 0, Math.max(0, height));
    }
    public float width(float value) {
        return Math.max(minWidth, Math.min(maxWidth, value));
    }
    public float height(float value) {
        return Math.max(minHeight, Math.min(maxHeight, value));
    }
}
