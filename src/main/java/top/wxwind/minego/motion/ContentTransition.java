package top.wxwind.minego.motion;
public record ContentTransition(Animation animation) {
    public static ContentTransition crossfade(Animation animation) {
        return new ContentTransition(animation);
    }
}
