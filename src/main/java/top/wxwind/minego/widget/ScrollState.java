package top.wxwind.minego.widget;

import top.wxwind.minego.reactive.Signal;
import top.wxwind.minego.node.Container;

/** Retains both offsets between mounts. Publish only completed layouts. */
public final class ScrollState {
    private record Position(float x, float maxX, float targetX, float y, float maxY, float target, boolean scrolling) {}
    private final Signal<Position> position = new Signal<>(new Position(0, 0, 0, 0, 0, 0, false));
    public record Target(float x,float y) {}
    private final Signal<Target> requested=new Signal<>(null);
    private top.wxwind.minego.motion.Animation motion;
    private Container view;
    public Target pendingTarget() { return requested.get(); }
    public boolean hasTarget() { return requested.get()!=null; }
    public void request(float x,float y,top.wxwind.minego.motion.Animation animation) {
        motion=animation;
        requested.set(new Target(x,y));
    }
    public void restore(Container current) {
        Target target=requested.peek();
        if (target!=null) current.scrollTo(target.x,target.y,motion);
        else current.scrollTo(position.peek().x(),position.peek().y());
    }
    public float x() { return position.get().x(); }
    public float maxX() { return position.get().maxX(); }
    public float targetX() { Target t=requested.get(); return t==null?position.get().targetX():t.x; }
    public float targetY() { return target(); }
    public float y() { return position.get().y(); }
    public float maxY() { return position.get().maxY(); }
    public boolean scrolling() { return position.get().scrolling(); }
    public float target() { Target t=requested.get(); return t==null?position.get().target():t.y; }
    public void scrollTo(float y) {
        scrollTo(y, null);
    }
    public void scrollTo(float y, top.wxwind.minego.motion.Animation animation) {
        if (!Float.isFinite(y)) return;
        if (view != null) view.scrollTo(y, animation);
        else request(requested.peek()==null?position.peek().x():requested.peek().x,y,animation);
    }
    public void scrollTo(float x,float y) { scrollTo(x,y,null); }
    public void scrollTo(float x,float y,top.wxwind.minego.motion.Animation animation) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) return;
        if (view!=null) view.scrollTo(x,y,animation);
        else request(x,y,animation);
    }
    public void bind(Container next) {
        if (view != null && view != next && view.valid())
            throw new IllegalStateException("ScrollState already attached");
        view = next;
    }
    public void publish(Container source) {
        if (view!=source) return;
        if (!source.inTransit()) requested.set(null);
        position.set(new Position(source.offsetX(),source.maxOffsetX(),source.targetX(),source.offset(), source.maxOffset(), source.target(), source.scrolling()));
    }
    public void unbind(Container prior) {
        if (view == prior) {
            view = null;
            Position last = position.peek();
            position.set(new Position(last.x(),last.maxX(),last.x(),last.y(), last.maxY(), last.y(), false));
        }
    }
}
