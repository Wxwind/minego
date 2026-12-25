package top.wxwind.minego.motion;
public record Keyframe(long atNanos, float value, Easing easing) {
    public static Keyframe atMillis(long millis, float value, Easing easing) {
        return new Keyframe(millis * 1_000_000L, value, easing);
    }
    public static Keyframe atMillis(long millis, float value) {
        return atMillis(millis, value, Easings.LINEAR);
    }
}
