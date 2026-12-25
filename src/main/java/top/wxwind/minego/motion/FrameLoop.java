package top.wxwind.minego.motion;
import top.wxwind.minego.runtime.Disposable;
import java.util.function.Predicate;
public final class FrameLoop implements AnimationTask, Disposable {
    private final Predicate<Frame> callback;
    private final AnimationEngine engine;
    private long last;
    private boolean running = true, closed;
    FrameLoop(Predicate<Frame> callback) {
        this.callback = callback;
        engine = AnimationEngine.current();
        last = engine.now();
        engine.activate(this);
    }
    @Override
    public boolean step(long now, float dt) {
        if (closed || !running)
            return false;
        try {
            float elapsed = Math.max(0, now - last) * 1e-9f;
            last = now;
            boolean keep = callback.test(new Frame(now, elapsed));
            running = running && keep && !closed;
        } catch (RuntimeException | Error failure) {
            stop();
            throw failure;
        }
        return running;
    }
    public void start() {
        if (!closed && !running) {
            last = engine.now();
            running = true;
            engine.activate(this);
        }
    }
    public void stop() {
        running = false;
        engine.deactivate(this);
    }
    public boolean running() {
        return running;
    }
    @Override
    public boolean closed() {
        return closed;
    }
    @Override
    public void close() {
        closed = true;
        running = false;
        engine.deactivate(this);
    }
}
