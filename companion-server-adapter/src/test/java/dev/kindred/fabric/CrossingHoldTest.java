package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a hungry player held at its portal for food gives up when its climbing gains no height, when it has no
 * step toward food, or when it has held too long; a climb that keeps gaining height, or a hunt, does not give up early,
 * and looks between climbs that gain nothing do not keep it holding.
 *
 * Technical: F-25c6j1. {@link CrossingHold} on scripted passes, one every {@code STEP} ticks, on FollowUps' clocks.
 */
class CrossingHoldTest {
    private static final long STALL = FollowUps.STALL_TICKS, IDLE = FollowUps.IDLE_TICKS, STEP = 20;

    /** Passes from tick 0 to {@code ticks}, its feet at {@code y.at(tick)}; the first reason it gave, with its tick. */
    private static String run(CrossingHold hold, long ticks, java.util.function.LongToIntFunction y, CrossingHold.Step step) {
        for (long t = 0; t <= ticks; t += STEP) {
            String why = hold.pass(t, y.applyAsInt(t), step);
            if (why != null) return t + ": " + why;
        }
        return null;
    }

    @Test
    void aClimbThatGainsNoHeightGivesUpAtTheIdleClock() {
        var hold = new CrossingHold(STALL, IDLE);
        String why = run(hold, STALL, t -> -57, CrossingHold.Step.CLIMB);
        assertEquals(IDLE + ": climb: " + IDLE + " climbing ticks without gain (highest Y -57)", why);
    }

    @Test
    void aClimbThatKeepsGainingHeightDoesNotGiveUpOnTheIdleClock() {
        var hold = new CrossingHold(STALL, IDLE);
        // One block up every 400 ticks: well inside the idle clock each time, for twice the idle clock and more.
        assertNull(run(hold, 4 * IDLE, t -> -57 + (int) (t / 400), CrossingHold.Step.CLIMB));
    }

    @Test
    void aClimbThatStopsGainingGivesUpTheIdleClockAfterItsLastGain() {
        var hold = new CrossingHold(STALL, IDLE);
        // Up to Y -50 by tick 1400, then no higher.
        String why = run(hold, STALL, t -> -57 + (int) Math.min(7, t / 200), CrossingHold.Step.CLIMB);
        assertEquals((1400 + IDLE) + ": climb: " + IDLE + " climbing ticks without gain (highest Y -50)", why);
    }

    @Test
    void aClimbAfterAHuntUpTopIsTimedFromThatClimbNotFromReachingTheTop() {
        var hold = new CrossingHold(STALL, IDLE);
        // Up to Y -47 by tick 200, then a hunt and a look at that height until tick 1100 (as in F-25c6j1's branch run 3).
        for (long t = 0; t <= 200; t += STEP) assertNull(hold.pass(t, -57 + (int) (t / 20), CrossingHold.Step.CLIMB));
        for (long t = 220; t <= 1100; t += STEP) assertNull(hold.pass(t, -47, CrossingHold.Step.OTHER));
        // A climb step again up top: the hunt's ticks were not climbing, so it holds on until its climbing ticks reach the
        // idle clock, then gives up if it gains nothing.
        long t = 1120;
        String why = null;
        for (; t <= 1120 + 2 * IDLE && why == null; t += STEP) why = hold.pass(t, -47, CrossingHold.Step.CLIMB);
        assertEquals("climb: " + IDLE + " climbing ticks without gain (highest Y -47)", why);
        assertEquals(1100 + IDLE + STEP, t);
    }

    @Test
    void climbsAndLooksTakingTurnsWithNoGainGiveUpOnceTheClimbingTicksReachTheIdleClock() {
        var hold = new CrossingHold(STALL, IDLE);
        String why = null;
        long t = 0;
        for (; t <= STALL && why == null; t += STEP) {
            why = hold.pass(t, -57, (t / STEP) % 2 == 0 ? CrossingHold.Step.CLIMB : CrossingHold.Step.OTHER);
        }
        // A climb pass every 40 ticks, each 20 of them climbing: 600 climbing ticks by tick 1200.
        assertEquals("climb: " + IDLE + " climbing ticks without gain (highest Y -57)", why);
        assertEquals(2 * IDLE + STEP, t);
    }

    @Test
    void noStepGivesUpAtTheIdleClockAndAHuntDoesNot() {
        assertEquals((IDLE + STEP) + ": no step toward food in " + IDLE + " ticks",
                run(new CrossingHold(STALL, IDLE), STALL, t -> 64, CrossingHold.Step.NONE));
        // A hunt or a look at one height counts as a step: only the stall clock bounds it.
        String why = run(new CrossingHold(STALL, IDLE), STALL + STEP, t -> 64, CrossingHold.Step.OTHER);
        assertEquals((STALL + STEP) + ": none got in " + STALL + " ticks", why);
    }

    @Test
    void aResetStartsTheHoldAfresh() {
        var hold = new CrossingHold(STALL, IDLE);
        assertNull(hold.pass(0, -57, CrossingHold.Step.CLIMB));
        assertTrue(hold.held());
        hold.reset();
        assertNull(hold.pass(IDLE * 2, -57, CrossingHold.Step.CLIMB));
        assertEquals(-57, hold.topY());
    }
}
