package top.wxwind.minego.motion;
interface AnimationTask {
    boolean step(long now, float delta);
    boolean closed();
}
