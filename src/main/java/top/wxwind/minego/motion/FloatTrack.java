package top.wxwind.minego.motion;

final class FloatTrack {
    // MyGo ui/motion.go: sample the previous path until the delayed target takes over.
    private Animation pending;
    private long pendingAt;
    private float pendingTarget;
    // active also keeps frames scheduled while the current path is at rest.
    private boolean movingBeforeDelay, latchDelay;
    private static final long MAX_FIRST_STEP = 16_666_667L;

    float goal() {
        return pending == null ? target : pendingTarget;
    }
    Animation goalAnimation() {
        return pending == null ? animation : pending;
    }

    float value, target, velocity, start;
    long started, last;
    Animation animation;
    boolean active, first;
    FloatTrack(float value) {
        this.value = this.target = this.start = value;
    }
    void snap(float next) {
        pending = null;
        start = target = value = next;
        velocity = 0;
        active = false;
    }
    void retarget(float next, Animation animation, long now) {
        retarget(next, animation, now, true);
    }
    void retarget(float next, Animation animation, long now, boolean latch) {
        if (active)
            step(now, 0);
        boolean momentum = !latch && !active && velocity != 0 && animation.spring() != null;
        if (Float.compare(goal(), next) == 0 && !momentum)
            return;
        if (pending != null) {
            active = movingBeforeDelay;
            pending = null;
        }
        if (animation.delayNanos() > 0) {
            pendingAt = now + animation.delayNanos();
            pendingTarget = next;
            pending = animation;
            latchDelay = latch;
            movingBeforeDelay = active;
            active = true;
            return;
        }
        startPath(next, animation, now, latch, momentum);
    }
    private void startPath(float next, Animation animation, long now, boolean latch, boolean momentum) {
        if (value == next && !momentum) {
            snap(next);
            return;
        }
        start = value;
        target = next;
        this.animation = animation;
        started = now; // A pending animation has already waited out its delay.
        active = true;
        first = latch;
        last = started;
    }
    boolean step(long now, float dt) {
        if (pending != null) {
            Animation delayed = pending;
            // ui/motion.go track.advance shifts the deadline with the first frame.
            // The wake-up cap only applies to style transitions, never AnimatedFloat.
            if (latchDelay) {
                latchDelay = false;
                long excess = now - (pendingAt - delayed.delayNanos()) - MAX_FIRST_STEP;
                if (excess > 0) {
                    pendingAt += excess;
                    if (movingBeforeDelay) {
                        started += excess;
                        last += excess;
                    }
                }
            }
            pending = null;
            active = movingBeforeDelay;
            advance(Math.min(now, pendingAt));
            if (now < pendingAt) {
                movingBeforeDelay = active;
                pending = delayed;
                active = true;
                return true;
            }
            startPath(pendingTarget, delayed, pendingAt, false, false);
        }
        return advance(now);
    }
    private boolean advance(long now) {
        if (!active)
            return false;
        if (now < started)
            return true;
        if (first) {
            first = false;
            // MyGo caps the wake-up interval of off-frame transitions to one refresh.
            started = Math.max(started, now - MAX_FIRST_STEP);
            last = started;
        }
        if (animation.spring() != null) {
            SpringOptions s = animation.spring();
            solveSpring(s, Math.max(0, now - last) * 1e-9);
            last = now;
            if (Math.abs(value - target) <= s.precision()
                    && Math.abs(velocity) <= s.precision() * Math.sqrt(s.stiffness() / s.mass())) {
                snap(target);
            }
        } else {
            float p = animation.durationNanos() <= 0
                    ? 1
                    : Math.min(1, (float) (now - started) / animation.durationNanos());
            if (p >= 1)
                snap(target);
            else {
                Easing ease = animation.easing();
                value = start + (target - start) * ease.apply(p);
                // Sample the easing slope for a spring taking over the curve.
                float lo = Math.max(0, p - .001f), hi = Math.min(1, p + .001f);
                velocity = (target - start) * (ease.apply(hi) - ease.apply(lo)) / (hi - lo)
                        / (animation.durationNanos() * 1e-9f);
            }
        }
        return active;
    }

    // MyGo ui/motion.go solveSpring, with critical, under- and over-damping.
    private void solveSpring(SpringOptions s, double dt) {
        double x = value - target, v = velocity;
        double w2 = (double) s.stiffness() / s.mass(), a = s.damping() / (2d * s.mass());
        double d = a * a - w2;
        if (Math.abs(d) < 1e-8 * w2) {
            double b = v + a * x, decay = Math.exp(-a * dt);
            x = (x + b * dt) * decay;
            v = (v - a * b * dt) * decay;
        } else if (d < 0) {
            double f = Math.sqrt(-d), sn = Math.sin(f * dt), cs = Math.cos(f * dt);
            double b = (v + a * x) / f, decay = Math.exp(-a * dt), y = x * cs + b * sn;
            v = (f * (-x * sn + b * cs) - a * y) * decay;
            x = y * decay;
        } else {
            double r1 = -w2 / (a + Math.sqrt(d)), r2 = -a - Math.sqrt(d);
            double c1 = (v - r2 * x) / (r1 - r2), u = c1 * Math.exp(r1 * dt), z = (x - c1) * Math.exp(r2 * dt);
            x = u + z;
            v = r1 * u + r2 * z;
        }
        value = (float) (target + x);
        velocity = (float) v;
    }
}
