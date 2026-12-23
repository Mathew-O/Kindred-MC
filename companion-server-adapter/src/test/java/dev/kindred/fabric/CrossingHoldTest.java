package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player with nothing to eat is held at its portal for a whole day's light, whenever the hold begins, and no longer; less, only
 * with nothing at all to do. A climb out for food that gains no height is let be for a while, and the time with nothing to do is counted.
 *
 * Technical: F-25c4ea1. {@link CrossingHold} on scripted passes, one every {@code STEP} ticks. F-25c6j1's cases asked that no step, or a climb without gain, end the
 * hold at the idle clock: by the lead's ruling they no longer do, only 1,800 ticks of daylight with no task of any kind, and each is here as what it does instead.
 */
class CrossingHoldTest {
    private static final long LIGHT = CrossingHold.LIGHT, NOTHING = 1800, IDLE = FollowUps.IDLE_TICKS, REST = 1200, STEP = 20;

    private static CrossingHold hold() { return new CrossingHold(LIGHT, NOTHING, IDLE, REST); }

    /** Passes from tick 0 to {@code ticks}, the clock at {@code from} then; the first reason it gave, with its tick. */
    private static String run(CrossingHold hold, long ticks, long from, CrossingHold.Step step) {
        for (long t = 0; t <= ticks; t += STEP) {
            String why = hold.pass(t, from + t, 64, step);
            if (why != null) return t + ": " + why;
        }
        return null;
    }

    @Test
    void itGivesUpAfterAWholeDaysLightWheneverItBegins() {
        String why = ": " + LIGHT + " ticks of daylight held";
        assertEquals(LIGHT + why, run(hold(), 48_000, 0, CrossingHold.Step.OTHER)); // At dawn.
        assertEquals(24_000 + why, run(hold(), 48_000, 6_000, CrossingHold.Step.OTHER)); // At noon: the night between counts nothing.
        assertEquals(24_000 + why, run(hold(), 48_000, 12_000, CrossingHold.Step.OTHER)); // At dusk.
        assertEquals(18_000 + why, run(hold(), 48_000, 18_000, CrossingHold.Step.OTHER)); // At midnight.
    }

    @Test
    void aNightSleptThroughCountsNoLight() {
        var hold = hold();
        assertNull(hold.pass(0, 12_500, 64, CrossingHold.Step.OTHER));
        assertNull(hold.pass(100, 24_000, 64, CrossingHold.Step.OTHER));
        assertEquals(0, hold.lit());
        // A clock set on by day counts no more than the ticks that passed; one set back counts nothing.
        assertNull(hold.pass(120, 30_000, 64, CrossingHold.Step.OTHER));
        assertEquals(20, hold.lit());
        assertNull(hold.pass(140, 25_000, 64, CrossingHold.Step.OTHER));
        assertEquals(20, hold.lit());
    }

    @Test
    void nothingAtAllToDoGivesItUpAfterEighteenHundredTicksOfDaylight() {
        String why = "nothing to do in " + NOTHING + " ticks of daylight";
        assertEquals(NOTHING + ": " + why, run(hold(), LIGHT, 0, CrossingHold.Step.NONE));
        // The night does not count: from dusk, a night and then the 1,800.
        assertEquals(12_000 + NOTHING + ": " + why, run(hold(), 48_000, 12_000, CrossingHold.Step.NONE));
        // A climb that gains no height is nothing to do, whether tried or let be.
        var hold = hold();
        String gave = null;
        long t = 0;
        for (; t <= LIGHT && gave == null; t += STEP) gave = hold.pass(t, t, -57, hold.looks(t) ? CrossingHold.Step.CLIMB : CrossingHold.Step.NONE);
        assertEquals(why, gave);
        assertEquals(NOTHING + STEP, t);
    }

    @Test
    void anythingToDoStartsThatClockAfreshAndTheIdleTimeIsCounted() {
        var hold = hold();
        assertNull(run(hold, NOTHING - STEP, 0, CrossingHold.Step.NONE));
        assertEquals(NOTHING - STEP, hold.idled());
        assertNull(hold.pass(NOTHING - STEP + 1, NOTHING - STEP + 1, 64, CrossingHold.Step.WORK));
        for (long t = NOTHING; t < 2 * NOTHING - STEP; t += STEP) assertNull(hold.pass(t, t, 64, CrossingHold.Step.NONE));
    }

    @Test
    void fedByAMealItIsOverOnlyOnceALookAfterItHasEnded() {
        var hold = hold();
        assertNull(hold.pass(0, 0, 64, CrossingHold.Step.OTHER));
        hold.looked();
        assertFalse(hold.fedAndLooked(), "a look with no meal");
        hold.ate();
        assertFalse(hold.fedAndLooked(), "the look was before the meal");
        hold.looked();
        assertTrue(hold.fedAndLooked());
        hold.ate();
        assertFalse(hold.fedAndLooked(), "another meal, another look");
    }

    @Test
    void aClimbThatGainsNoHeightRestsTheLookAndDoesNotEndTheHold() {
        var hold = hold();
        for (long t = 0; t < IDLE; t += STEP) assertNull(hold.pass(t, t, -57, CrossingHold.Step.CLIMB));
        assertTrue(hold.looks(IDLE - STEP));
        assertNull(hold.pass(IDLE, IDLE, -57, CrossingHold.Step.CLIMB));
        assertFalse(hold.looks(IDLE));
        assertFalse(hold.looks(IDLE + REST - 1));
        assertTrue(hold.looks(IDLE + REST));
    }

    @Test
    void aClimbThatKeepsGainingHeightIsNotRested() {
        var hold = hold();
        for (long t = 0; t <= 4 * IDLE; t += STEP) {
            assertNull(hold.pass(t, t, -57 + (int) (t / 400), CrossingHold.Step.CLIMB));
            assertTrue(hold.looks(t));
        }
    }

    @Test
    void aHuntUpTopIsNotClimbing() {
        var hold = hold();
        for (long t = 0; t <= 200; t += STEP) assertNull(hold.pass(t, t, -57 + (int) (t / 20), CrossingHold.Step.CLIMB));
        for (long t = 220; t <= 1100; t += STEP) assertNull(hold.pass(t, t, -47, CrossingHold.Step.OTHER));
        assertNull(hold.pass(1120, 1120, -47, CrossingHold.Step.CLIMB));
        assertTrue(hold.looks(1120));
    }

    @Test
    void aResetStartsTheHoldAfresh() {
        var hold = hold();
        run(hold, 5_000, 0, CrossingHold.Step.NONE);
        assertTrue(hold.held());
        hold.reset();
        assertFalse(hold.held());
        assertEquals(LIGHT + ": " + LIGHT + " ticks of daylight held", run(hold, 48_000, 0, CrossingHold.Step.OTHER));
        assertEquals(0, hold.idled());
    }
}
