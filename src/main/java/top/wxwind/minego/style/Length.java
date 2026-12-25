package top.wxwind.minego.style;
public record Length(Unit unit, float value) {
    public enum Unit { AUTO, FILL, PX, PERCENT, FR }
    public static final Length AUTO = new Length(Unit.AUTO, 0), FILL = new Length(Unit.FILL, 1);
    public static Length px(float value) {
        return new Length(Unit.PX, value);
    }
    public static Length percent(float value) {
        return new Length(Unit.PERCENT, value);
    }
    public static Length fr(float value) {
        return new Length(Unit.FR, value);
    }
}
