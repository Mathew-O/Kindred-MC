package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player with nothing to eat is held at its portal for a whole day's light, whenever the hold begins, and no longer; less, only
 * once it gets nowhere. A climb out for food that gains no height is let be for a while, and the time with nothing to do is counted.
 *
 * Technical: F-25c4ea1. {@link CrossingHold} on scripted passes, one every {@code STEP} ticks. F-25c6j1's cases asked that no step, or a climb without gain, end the
 * hold at the idle clock: by the lead's ruling they no longer do, only 1,800 ticks of daylight with nothing gained, and each is here as what it does instead.
 */
class CrossingHoldTest {
    private static final long LIGHT = CrossingHold.LIGHT, NOTHING = 1800, IDLE = FollowUps.IDLE_TICKS, REST = 1200, STEP = 20;

    private static CrossingHold hold() { return new CrossingHold(LIGHT, NOTHING, IDLE, REST); }

    /** Passes from tick 0 to {@code ticks}, the clock at {@code from} then; the first reason it gave, with its tick. */
    private static String run(CrossingHold hold, long ticks, long from, CrossingHold.Step step) {
        for (long t = 0; t <= ticks; t += STEP) {
            String why = hold.pass(t, from + t, 64, step, step == CrossingHold.Step.OTHER);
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
        assertNull(hold.pass(0, 12_500, 64, CrossingHold.Step.OTHER, false));
        assertNull(hold.pass(100, 24_000, 64, CrossingHold.Step.OTHER, false));
        assertEquals(0, hold.lit());
        // A clock set on by day counts no more than the ticks that passed; one set back, or held still, counts by whether it is light now.
        assertNull(hold.pass(120, 30_000, 64, CrossingHold.Step.OTHER, false));
        assertEquals(20, hold.lit());
        assertNull(hold.pass(140, 25_000, 64, CrossingHold.Step.OTHER, false));
        assertNull(hold.pass(160, 25_000, 64, CrossingHold.Step.OTHER, false));
        assertEquals(60, hold.lit());
        assertNull(hold.pass(180, 14_000, 64, CrossingHold.Step.OTHER, false));
        assertNull(hold.pass(200, 14_000, 64, CrossingHold.Step.OTHER, false));
        assertEquals(60, hold.lit());
    }

    @Test
    void nearFullAndUnhurtAMealInAHoldIsKept() {
        var hold = hold();
        assertFalse(hold.keepsMeal(18, false)); // No hold on.
        assertNull(hold.pass(0, 1_000, 64, CrossingHold.Step.OTHER, false));
        assertTrue(hold.keepsMeal(17, false));
        assertTrue(hold.keepsMeal(19, false));
        assertFalse(hold.keepsMeal(16, false));
        assertFalse(hold.keepsMeal(17, true));
        hold.reset();
        assertFalse(hold.keepsMeal(17, false));
    }

    @Test
    void nothingGainedGivesItUpAfterEighteenHundredTicksOfDaylight() {
        String why = "nothing gained in " + NOTHING + " ticks of daylight";
        assertEquals(NOTHING + ": " + why, run(hold(), LIGHT, 0, CrossingHold.Step.NONE));
        // The night does not count: from dusk, a night and then the 1,800.
        assertEquals(12_000 + NOTHING + ": " + why, run(hold(), 48_000, 12_000, CrossingHold.Step.NONE));
        // A climb that gains no height, tried or let be, is nothing gained.
        var hold = hold();
        String gave = null;
        long t = 0;
        for (; t <= LIGHT && gave == null; t += STEP) gave = hold.pass(t, t, -57, hold.looks(t) ? CrossingHold.Step.CLIMB : CrossingHold.Step.NONE, false);
        assertEquals(why, gave);
        assertEquals(NOTHING + STEP, t);
    }

    @Test
    void onlyAGainStartsThatClockAfresh() {
        var hold = hold();
        assertNull(run(hold, NOTHING - STEP, 0, CrossingHold.Step.NONE));
        assertEquals(NOTHING - STEP, hold.idled());
        assertNull(hold.pass(NOTHING, NOTHING, 64, CrossingHold.Step.WORK, true));
        // Work, or a look for food, that gains nothing is no better than none.
        for (long t = NOTHING + STEP; t < 2 * NOTHING; t += STEP)
            assertNull(hold.pass(t, t, 64, t % 40 == 0 ? CrossingHold.Step.WORK : CrossingHold.Step.OTHER, false));
        assertEquals("nothing gained in " + NOTHING + " ticks of daylight", hold.pass(2 * NOTHING, 2 * NOTHING, 64, CrossingHold.Step.OTHER, false));
    }

    @Test
    void itsOtherWorkWaitsForTheLookAndThenHasItsTurnThrough() {
        var hold = hold();
        assertFalse(hold.works(0, true));
        assertFalse(hold.works(20, false));
        assertFalse(hold.works(20 + CrossingHold.NO_LOOK - 1, false));
        assertTrue(hold.works(20 + CrossingHold.NO_LOOK, false));
        assertNull(hold.pass(120, 120, 64, CrossingHold.Step.WORK, false));
        assertFalse(hold.looks(120 + REST - 1));
        assertTrue(hold.works(121, false));
        assertTrue(hold.looks(120 + REST));
        assertFalse(hold.works(120 + REST, true), "a step toward food comes first again");
    }

    @Test
    void fedByAMealItIsOverOnceALookAfterItHasEndedOrItsBarHasBurntDown() {
        var hold = hold();
        assertNull(hold.pass(0, 0, 64, CrossingHold.Step.OTHER, false));
        hold.looked();
        assertFalse(hold.fedEnough(9), "a look with no meal");
        hold.ate(9);
        assertFalse(hold.fedEnough(9), "the look was before the meal");
        assertTrue(hold.fedEnough(8), "burnt down again");
        assertFalse(hold.fedEnough(6), "too hungry to go");
        hold.looked();
        assertTrue(hold.fedEnough(9));
        assertTrue(hold.fedEnough(20));
        assertFalse(hold.fedEnough(6), "too hungry to go");
        hold.ate(12);
        assertFalse(hold.fedEnough(12), "another meal, another look");
    }

    @Test
    void aMealThatLeavesItsBarLowOpensNoWay() {
        var hold = hold();
        assertNull(hold.pass(0, 0, 64, CrossingHold.Step.OTHER, false));
        hold.ate(7); // From 5 to 7.
        assertFalse(hold.fedEnough(7));
        hold.looked();
        assertFalse(hold.fedEnough(7), "as if it had not eaten");
        hold.ate(9); // From 6 to 9.
        assertFalse(hold.fedEnough(9), "not yet looked");
        assertTrue(hold.fedEnough(8), "down to 8 again");
    }

    @Test
    void aClimbThatGainsNoHeightRestsTheLookAndDoesNotEndTheHold() {
        var hold = hold();
        for (long t = 0; t < IDLE; t += STEP) assertNull(hold.pass(t, t, -57, CrossingHold.Step.CLIMB, false));
        assertTrue(hold.looks(IDLE - STEP));
        assertNull(hold.pass(IDLE, IDLE, -57, CrossingHold.Step.CLIMB, false));
        assertFalse(hold.looks(IDLE));
        assertFalse(hold.looks(IDLE + REST - 1));
        assertTrue(hold.looks(IDLE + REST));
    }

    @Test
    void aClimbThatKeepsGainingHeightIsNotRested() {
        var hold = hold();
        for (long t = 0; t <= 4 * IDLE; t += STEP) {
            assertNull(hold.pass(t, t, -57 + (int) (t / 400), CrossingHold.Step.CLIMB, t % 400 == 0));
            assertTrue(hold.looks(t));
        }
    }

    @Test
    void aHuntUpTopIsNotClimbing() {
        var hold = hold();
        for (long t = 0; t <= 200; t += STEP) assertNull(hold.pass(t, t, -57 + (int) (t / 20), CrossingHold.Step.CLIMB, false));
        for (long t = 220; t <= 1100; t += STEP) assertNull(hold.pass(t, t, -47, CrossingHold.Step.OTHER, false));
        assertNull(hold.pass(1120, 1120, -47, CrossingHold.Step.CLIMB, false));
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
