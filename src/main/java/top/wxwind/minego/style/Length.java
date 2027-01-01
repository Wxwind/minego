package top.wxwind.minego.style;
public record Length(Unit unit, float value,float minimum) {
    public Length(Unit unit,float value) { this(unit,value,0); }
    public Length min(float lower) { return new Length(unit,value,Math.max(0,lower)); }
    public static Length fitContent() { return AUTO; }
    public static Length minContent() { return new Length(Unit.MIN_CONTENT,0); }
    public enum Unit { AUTO, FILL, PX, PERCENT, FR, MIN_CONTENT }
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
