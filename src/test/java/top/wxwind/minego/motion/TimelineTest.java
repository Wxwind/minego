package top.wxwind.minego.motion;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimelineTest {
    @Test
    void completedTimelineLeavesTheActiveFrameList() {
        AnimationEngine engine = new AnimationEngine();
        engine.useManualClock(1_000_000_000L);
        Timeline timeline = AnimationEngine.with(engine, Timeline::new);
        timeline.tween(new Tween(0, 1, 32_000_000L, Easings.LINEAR));
        engine.advance(16_000_000L);
        assertTrue(engine.step());
        engine.advance(32_000_000L);
        assertFalse(engine.step());
        assertFalse(timeline.playing());
        timeline.close();
    }

    @Test
    void pauseStopsRequestingFrames() {
        AnimationEngine engine = new AnimationEngine();
        Timeline timeline = AnimationEngine.with(engine, Timeline::new);
        timeline.tween(new Tween(0, 1, 1_000_000_000L, Easings.LINEAR));
        timeline.pause();
        assertFalse(engine.active());
        timeline.close();
    }
}
