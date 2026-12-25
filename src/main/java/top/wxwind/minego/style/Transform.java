package top.wxwind.minego.style;
public record Transform(float x, float y, float scaleX, float scaleY, float rotate, float originX, float originY) {
    public static final Transform IDENTITY = new Transform(0, 0, 1, 1, 0, .5f, .5f);
    public Transform withX(float value) {
        return new Transform(value, y, scaleX, scaleY, rotate, originX, originY);
    }
    public Transform withY(float value) {
        return new Transform(x, value, scaleX, scaleY, rotate, originX, originY);
    }
    public Transform withScale(float value) {
        return new Transform(x, y, value, value, rotate, originX, originY);
    }
    public Transform withRotate(float value) {
        return new Transform(x, y, scaleX, scaleY, value, originX, originY);
    }
}
