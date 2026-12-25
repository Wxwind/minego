package top.wxwind.minego.motion;
public record Animation(
        long durationNanos, long delayNanos, Easing easing, SpringOptions spring, boolean nonMotion) {
    public Animation {
        if (durationNanos < 0 || delayNanos < 0)
            throw new IllegalArgumentException("Animation times must be non-negative");
        if (easing == null && spring == null)
            easing = Easings.EASE_OUT;
    }
    public static Animation curve(long millis, Easing easing) {
        return new Animation(millis * 1_000_000L, 0, easing, null, false);
    }
    public static Animation spring(SpringOptions options) {
        return new Animation(0, 0, null, options, false);
    }
    public Animation delay(long millis) {
        return new Animation(durationNanos, millis * 1_000_000L, easing, spring, nonMotion);
    }
}
