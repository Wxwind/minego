package top.wxwind.minego.motion;
public record SpringOptions(float mass, float stiffness, float damping, float precision) {
    public SpringOptions {
        if (!Float.isFinite(mass) || !Float.isFinite(stiffness) || !Float.isFinite(damping)
                || !Float.isFinite(precision) || mass < 0 || stiffness < 0 || damping < 0 || precision < 0)
            throw new IllegalArgumentException("Spring parameters must be finite and non-negative");
        if (mass <= 0)
            mass = 1;
        if (stiffness <= 0)
            stiffness = 170;
        if (damping <= 0)
            damping = 26;
        if (precision <= 0)
            precision = .001f;
    }
    public static SpringOptions smooth() {
        return new SpringOptions(1, 170, 26, .001f);
    }
    public static SpringOptions snappy() {
        return new SpringOptions(1, 260, 22, .001f);
    }
    public static SpringOptions bouncy() {
        return new SpringOptions(1, 210, 14, .001f);
    }
}
