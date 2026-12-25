package top.wxwind.minego.motion;
public final class Animations {
    private Animations() {}
    public static final Animation SMOOTH = Animation.spring(SpringOptions.smooth());
    public static final Animation SNAPPY = Animation.spring(SpringOptions.snappy());
    public static final Animation BOUNCY = Animation.spring(SpringOptions.bouncy());
}
