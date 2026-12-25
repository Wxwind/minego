package top.wxwind.minego.motion;
public record Tween(float from, float to, long durationNanos, Easing easing) {
    public static Tween of(float from, float to, long millis, Easing easing) {
        return new Tween(from, to, millis * 1_000_000L, easing);
    }
    public static Tween of(float from, float to, long millis) {
        return of(from, to, millis, Easings.EASE_OUT);
    }
}
