package top.wxwind.minego.motion;

import org.junit.jupiter.api.Test;
import top.wxwind.minego.Ui;
import top.wxwind.minego.testing.UiTester;
import static org.junit.jupiter.api.Assertions.*;

// MyGo ui/timeline{,_more}_test.go and animated_more_test.go, using a manual window clock.
class MyGoMotionTest {
    private final AnimationEngine engine = new AnimationEngine();
    private final Timeline tl;
    MyGoMotionTest() {
        engine.useManualClock(0);
        tl = AnimationEngine.with(engine, Timeline::new);
    }
    private static Tween linear(long millis) {
        return Tween.of(0, 100, millis, Easings.LINEAR);
    }
    private void advance(long millis) {
        engine.advance(millis * 1_000_000L);
        engine.step();
    }
    @Test
    void timelineSeekHoldsThePlayhead() {
        var x = tl.tween(linear(400));
        tl.seekProgress(.75f);
        assertFalse(engine.active());
        advance(200);
        assertEquals(75, x.peek(), .001);
        tl.play();
        advance(50);
        assertEquals(87.5, x.peek(), .001);
    }
    @Test
    void timelineReverseThenPlayIsForward() {
        var x = tl.tween(linear(400));
        advance(50);
        tl.reverse();
        advance(50);
        assertFalse(engine.active());
        tl.play();
        advance(50);
        assertEquals(12.5, x.peek(), .001);
    }
    @Test
    void timelineReverseAtStartRests() {
        tl.tween(linear(100));
        tl.reverse();
        assertFalse(engine.active());
    }
    @Test
    void timelineRestartAfterReverse() {
        var x = tl.tween(linear(100));
        tl.seekProgress(1);
        tl.reverse();
        tl.restart();
        assertEquals(0f, x.peek());
        advance(25);
        assertEquals(25f, x.peek());
    }
    @Test
    void timelineSequentialAndAbsolutePlacement() {
        var x = tl.tween(linear(100));
        var y = tl.tween(linear(100));
        var z = tl.tween(linear(100), 50_000_000);
        assertEquals(200_000_000, tl.durationNanos());
        advance(125);
        assertEquals(100f, x.peek());
        assertEquals(25f, y.peek());
        assertEquals(75f, z.peek());
    }
    @Test
    void timelineInstantTweenWaitsForItsStart() {
        tl.tween(linear(80));
        var last = tl.tween(linear(0));
        advance(40);
        assertEquals(0f, last.peek());
        advance(40);
        assertEquals(100f, last.peek());
        assertFalse(engine.active());
    }
    @Test
    void timelinePlaysOnceAtOnce() {
        var x = tl.tween(linear(0));
        assertEquals(100f, x.peek());
        advance(16);
        assertFalse(engine.active());
    }
    @Test
    void timelinePausedTimeIsNotPlayedTime() {
        var x = tl.tween(linear(100));
        advance(25);
        tl.pause();
        engine.advance(5_000_000_000L);
        tl.play();
        advance(10);
        assertEquals(35f, x.peek(), .001);
    }
    @Test
    void timelineGoesOnAfterFramesAtRest() {
        tl.tween(linear(40));
        advance(40);
        advance(1000);
        var x = tl.tween(linear(80), 0);
        assertEquals(50f, x.peek());
        advance(20);
        assertEquals(75f, x.peek());
    }
    @Test
    void timelineLessMotionKeepsDirectManipulation() {
        engine.preference(MotionPreference.REDUCED);
        var x = tl.tween(linear(400));
        assertEquals(100f, x.peek());
        tl.seekProgress(.25f);
        assertEquals(25f, x.peek());
        tl.reverse();
        assertEquals(0f, x.peek());
        tl.restart();
        assertEquals(100f, x.peek());
        assertFalse(engine.active());
    }
    @Test
    void timelineNegativePlacementClampsToStart() {
        tl.tween(linear(100), -50_000_000);
        assertEquals(100_000_000, tl.durationNanos());
    }
    @Test
    void timelineRejectsInvalidDefinitions() {
        assertThrows(IllegalArgumentException.class, () -> tl.tween(linear(-1)));
        assertThrows(IllegalArgumentException.class, () -> tl.tween(Tween.of(0, Float.NaN, 20)));
        assertEquals(0, tl.durationNanos());
    }
    @Test
    void timelineGoesWithItsComponent() {
        var visible = Ui.newSignal(true);
        Timeline[] view = {null};
        try (var tester = new UiTester(() -> Ui.show(visible::get, () -> {
            view[0] = Ui.newTimeline();
            view[0].tween(linear(200));
        }), 100, 40)) {
            visible.set(false);
            view[0].play();
            assertFalse(tester.animating());
        }
    }
    @Test
    void cubicBezier() {
        var ease = Easings.cubicBezier(.25f, .1f, .25f, 1);
        float[] want = {0, .4085f, .8024f, .9604f, 1};
        for (int i = 0; i < want.length; i++) assertEquals(want[i], ease.apply(i * .25f), .001);
        var linear = Easings.cubicBezier(0, 0, 1, 1);
        for (int i = 0; i <= 10; i++) assertEquals(i * .1f, linear.apply(i * .1f), .0001);
    }
    @Test
    void cubicBezierRejectsInvalidControls() {
        assertThrows(IllegalArgumentException.class, () -> Easings.cubicBezier(0, 0, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> Easings.cubicBezier(0, Float.NaN, 1, 1));
    }
    @Test
    void springRetargetKeepsVelocityBetweenFrames() {
        var x = AnimationEngine.with(engine, () -> new AnimatedFloat(0, Animations.SMOOTH));
        var reference = AnimationEngine.with(engine, () -> new AnimatedFloat(0, Animations.SMOOTH));
        x.set(100);
        reference.set(100);
        advance(16);
        advance(40);
        engine.advance(30_000_000);
        x.set(-50);
        engine.step();
        assertEquals(reference.peek(), x.peek(), .001);
        assertEquals(reference.velocity(), x.velocity(), .001);
        advance(5000);
        assertEquals(-50f, x.peek());
        assertTrue(x.settled().peek());
    }

    private AnimatedFloat animated(Animation a) {
        tl.pause();
        return AnimationEngine.with(engine, () -> new AnimatedFloat(0, a));
    }
    @Test
    void animatedDelaySettledAndArrived() {
        var x = animated(Animation.curve(100, Easings.LINEAR).delay(50));
        x.set(10);
        assertFalse(x.settled().peek());
        advance(40);
        assertEquals(0f, x.peek());
        advance(60);
        assertEquals(5f, x.peek(), .001);
        advance(60);
        assertEquals(10f, x.peek());
        assertTrue(x.settled().peek());
        assertFalse(engine.active());
    }
    @Test
    void animatedSpringTakesOverACurve() {
        var x = animated(Animation.curve(1000, Easings.LINEAR));
        x.set(100);
        for (int i = 0; i < 50; i++) advance(10);
        assertEquals(50f, x.peek(), .001);
        assertEquals(100f, x.velocity(), .5);
        x.animate(0, Animations.SNAPPY);
        advance(5);
        assertTrue(x.peek() > 50);
    }
    @Test
    void animatedJumpHandsItsVelocityOn() {
        var x = animated(Animations.SMOOTH);
        for (int i = 1; i <= 5; i++) {
            advance(16);
            x.jump(i * 10);
        }
        assertEquals(625, x.velocity(), .001);
        assertFalse(engine.active());
        x.set(0);
        advance(16);
        assertTrue(x.peek() > 50);
        advance(5000);
        x.jump(10);
        advance(16);
        x.jump(0);
        x.set(0);
        advance(16);
        assertTrue(x.peek() < 0);
        advance(5000);
        x.jump(10);
        advance(1000);
        x.set(0);
        advance(16);
        assertTrue(x.peek() < 10);
    }
    @Test
    void animatedNonMotionAnimatesWithLessMotion() {
        engine.preference(MotionPreference.REDUCED);
        var move = animated(Animations.SMOOTH);
        var fade = animated(new Animation(100_000_000, 0, Easings.LINEAR, null, true));
        move.set(1);
        fade.set(1);
        advance(50);
        assertEquals(1f, move.peek());
        assertEquals(.5f, fade.peek(), .001);
        advance(100);
        assertFalse(engine.active());
    }
    @Test
    void animatedRejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> new SpringOptions(-1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new AnimatedFloat(Float.NaN, Animations.SMOOTH));
        assertThrows(IllegalArgumentException.class, () -> animated(Animation.curve(-1, Easings.LINEAR)));
        var x = animated(Animations.SMOOTH);
        assertThrows(IllegalArgumentException.class, () -> x.set(Float.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> x.jump(Float.NaN));
        assertFalse(engine.active());
    }
    @Test
    void frameLoopRestartDeltaAndComponentDisposal() {
        var shown = Ui.newSignal(true);
        var deltas = new java.util.ArrayList<Float>();
        FrameLoop[] loop = {null};
        try (var t = new UiTester(() -> Ui.show(shown::get, () -> {
            loop[0] = Ui.onFrame(frame -> {
                deltas.add(frame.deltaSeconds());
                return true;
            });
        }), 100, 40)) {
            assertEquals(.016f, deltas.getFirst(), .0001);
            loop[0].stop();
            t.view().advanceHeadless(5_000_000_000L);
            loop[0].start();
            t.frame();
            assertEquals(.016f, deltas.getLast(), .0001);
            shown.set(false);
            loop[0].start();
            t.frame();
            assertEquals(2, deltas.size());
            assertFalse(t.animating());
        }
    }
}
