package top.wxwind.minego.motion;
public final class Easings {
    private Easings() {}
    public static final Easing LINEAR = t -> t;
    public static final Easing EASE_IN = t -> t * t * t;
    public static final Easing EASE_OUT = t -> 1 - (float) Math.pow(1 - t, 3);
    public static final Easing EASE_IN_OUT = t -> t < .5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    public static Easing cubicBezier(float x1, float y1, float x2, float y2) {
        if (!(x1 >= 0 && x1 <= 1 && x2 >= 0 && x2 <= 1 && Float.isFinite(y1) && Float.isFinite(y2)))
            throw new IllegalArgumentException("Expected finite controls with x in [0, 1]");
        double cx = 3d * x1, bx = 3d * (x2 - x1) - cx, ax = 1 - cx - bx;
        double cy = 3d * y1, by = 3d * (y2 - y1) - cy, ay = 1 - cy - by;
        // MyGo ui/motion.go CubicBezier: invert x(t) before evaluating y(t).
        return x -> {
            if (x <= 0 || x >= 1)
                return x;
            double t = x;
            for (int i = 0; i < 8; i++) {
                double slope = (3 * ax * t + 2 * bx) * t + cx;
                if (Math.abs(slope) < 1e-6)
                    break;
                double error = ((ax * t + bx) * t + cx) * t - x;
                if (Math.abs(error) < 1e-7)
                    return (float) (((ay * t + by) * t + cy) * t);
                t -= error / slope;
            }
            double lo = 0, hi = 1;
            t = x;
            for (int i = 0; i < 40; i++) {
                double value = ((ax * t + bx) * t + cx) * t;
                if (Math.abs(value - x) < 1e-7)
                    break;
                if (value < x)
                    lo = t;
                else
                    hi = t;
                t = (lo + hi) / 2;
            }
            return (float) (((ay * t + by) * t + cy) * t);
        };
    }
}
