package top.wxwind.minego.widget;

import top.wxwind.minego.reactive.Signal;

/** Retains the vertical position between mounts. Publish only completed layouts. */
public final class ScrollState {
    private record Position(float y, float maxY, float target, boolean scrolling) {}
    private final Signal<Position> position = new Signal<>(new Position(0, 0, 0, false));
    private ScrollView view;
    public float y() { return position.get().y(); }
    public float maxY() { return position.get().maxY(); }
    public boolean scrolling() { return position.get().scrolling(); }
    public float target() { return position.get().target(); }
    public void scrollTo(float y) {
        scrollTo(y, null);
    }
    public void scrollTo(float y, top.wxwind.minego.motion.Animation animation) {
        if (!Float.isFinite(y)) return;
        if (view != null) view.scrollTo(y, animation);
        else position.set(new Position(Math.max(0, y), position.peek().maxY(), Math.max(0, y), false));
    }
    float savedOffset() { return position.peek().y(); }
    void bind(ScrollView next) {
        if (view != null && view != next && view.valid())
            throw new IllegalStateException("ScrollState already attached");
        view = next;
    }
    void publish(ScrollView source) {
        if (view == source) position.set(new Position(source.offset(), source.maxOffset(), source.target(), source.scrolling()));
    }
    void unbind(ScrollView prior) {
        if (view == prior) {
            view = null;
            Position last = position.peek();
            position.set(new Position(last.y(), last.maxY(), last.y(), false));
        }
    }
}
