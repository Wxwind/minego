package top.wxwind.minego.motion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** MyGo ui/motion.go track.to and track.advance, sampled across a delayed interruption. */
class DelayedHandoffTest {
    private final AnimationEngine engine = new AnimationEngine();
    private final Animation linear = Animation.curve(100, Easings.LINEAR);
    private final AnimatedFloat x;

    DelayedHandoffTest() {
        engine.useManualClock(0);
        x = AnimationEngine.with(engine, () -> new AnimatedFloat(0, linear));
    }
    private void advance(long ms) {
        engine.advance(ms * 1_000_000L);
        engine.step();
    }
    private void interrupt() {
        x.set(100);
        advance(20);
        x.animate(0, linear.delay(40));
        assertEquals(0f, x.target());
        assertFalse(x.settled().peek());
    }

    @Test void previousCurveKeepsMovingUntilHandoff() {
        interrupt();
        advance(20);
        assertEquals(40f, x.peek(), .001);
        advance(20);
        assertEquals(60f, x.peek(), .001);
        advance(50);
        assertEquals(30f, x.peek(), .001);
        advance(50);
        assertEquals(0f, x.peek());
        assertTrue(x.settled().peek());
        assertFalse(engine.active());
    }

    @Test void oneLongFrameSamplesBothSidesOfTheDeadline() {
        interrupt();
        advance(90);
        assertEquals(30f, x.peek(), .001);
        assertEquals(-600f, x.velocity(), .1);
    }

    @Test void pendingGoalSurvivesOldCurveFinishing() {
        x.set(100);
        advance(50);
        x.animate(0, linear.delay(100));
        advance(75);
        assertEquals(100f, x.peek());
        assertEquals(0f, x.target());
        assertFalse(x.settled().peek());
        assertTrue(engine.active());
        advance(75);
        assertEquals(50f, x.peek(), .001);
    }

    @Test void repeatedGoalDoesNotPostponeIt() {
        interrupt();
        advance(20);
        x.animate(0, linear.delay(40));
        advance(70);
        assertEquals(30f, x.peek(), .001);
    }

    @Test void newestPendingGoalWins() {
        interrupt();
        advance(10);
        x.animate(200, linear.delay(50));
        advance(40);
        assertEquals(70f, x.peek(), .001);
        advance(60);
        assertEquals(140f, x.peek(), .001);
        advance(50);
        assertEquals(200f, x.peek());
        assertFalse(engine.active());
    }

    @Test void jumpAndStopCancelPendingWork() {
        interrupt();
        x.jump(7);
        advance(200);
        assertEquals(7f, x.peek());
        assertFalse(engine.active());
        x.animate(60, linear.delay(40));
        x.stop();
        advance(200);
        assertEquals(7f, x.peek());
        assertEquals(7f, x.target());
        assertFalse(engine.active());
    }

    @Test void reducedMotionSettlesAtPendingGoalEvenBeforeFirstFrame() {
        x.animate(25, linear.delay(100));
        engine.preference(MotionPreference.REDUCED);
        advance(16);
        assertEquals(25f, x.peek());
        assertTrue(x.settled().peek());
        assertFalse(engine.active());
    }

    @Test void delayedStylePreservesDelayAfterAnIdleWake() {
        var style = new FloatTrack(0);
        style.retarget(100, linear.delay(40), 0);
        assertTrue(style.step(500_000_000L, .05f));
        assertEquals(0f, style.value);
        assertTrue(style.step(540_000_000L, .04f));
        assertEquals(16.666667f, style.value, .001f);
        assertFalse(style.step(640_000_000L, .05f));
        assertEquals(100f, style.value);
    }

    @Test void springTakesOverWithVelocityAtTheDeadline() {
        x.set(100);
        advance(20);
        x.animate(0, Animations.SMOOTH.delay(40));
        advance(40);
        assertEquals(60f, x.peek(), .001);
        assertEquals(1000f, x.velocity(), .1);
        advance(5);
        assertTrue(x.peek() > 60);
        advance(5000);
        assertEquals(0f, x.peek());
        assertFalse(engine.active());
    }
}
