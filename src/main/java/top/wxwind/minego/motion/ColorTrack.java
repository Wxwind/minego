package top.wxwind.minego.motion;

final class ColorTrack {
    final FloatTrack a, r, g, b;
    ColorTrack(int color) {
        a = new FloatTrack((color >>> 24) & 255);
        r = new FloatTrack((color >>> 16) & 255);
        g = new FloatTrack((color >>> 8) & 255);
        b = new FloatTrack(color & 255);
    }
    void retarget(int color, Animation animation, long now) {
        a.retarget((color >>> 24) & 255, animation, now);
        r.retarget((color >>> 16) & 255, animation, now);
        g.retarget((color >>> 8) & 255, animation, now);
        b.retarget(color & 255, animation, now);
    }
    void snap(int color) {
        a.snap((color >>> 24) & 255);
        r.snap((color >>> 16) & 255);
        g.snap((color >>> 8) & 255);
        b.snap(color & 255);
    }
    boolean step(long now, float dt) {
        return a.step(now, dt) | r.step(now, dt) | g.step(now, dt) | b.step(now, dt);
    }
    int value() {
        return clamp(a.value) << 24 | clamp(r.value) << 16 | clamp(g.value) << 8 | clamp(b.value);
    }
    private static int clamp(float value) {
        return Math.max(0, Math.min(255, Math.round(value)));
    }
}
