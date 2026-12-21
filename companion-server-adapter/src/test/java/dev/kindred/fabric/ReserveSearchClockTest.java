package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player going up for wood is counted as looking for it only where it can look. Its climb up from deep
 * down is not counted while it gains height; its time under the sky is; a climb that has stopped gaining height is.
 *
 * Technical: F-25c4cr2. {@link ReserveSearchClock} on scripted traces, one pass every {@value #STEP} ticks, against the
 * bound {@link PortalRunCampaign#RESERVE_SEARCH_TICKS} (2,400, unchanged).
 */
class ReserveSearchClockTest {
    private static final int STEP = 20;
    private static final long BOUND = PortalRunCampaign.RESERVE_SEARCH_TICKS;

    @Test
    void aClimbGainingHeightIsNotCountedHoweverLongItTakes() {
        var clock = new ReserveSearchClock();
        // 53 deep, a step up every 60 ticks: 3,180 ticks of climb, more than the bound.
        long climbed = 0;
        for (int y = -14; y < 39; y++) {
            for (int t = 0; t < 60; t += STEP) {
                assertNull(clock.credit(STEP, true, true, 0, y, 0));
                climbed += STEP;
            }
        }
        assertTrue(climbed > BOUND, "the climb outlasts the bound: " + climbed);
        assertEquals(0, clock.counted(), "none of the climb counted");
    }

    @Test
    void underTheSkyEveryDaylightTickCountsAndTheStartIsSaidOnce() {
        var clock = new ReserveSearchClock();
        clock.credit(STEP, true, true, 0, 30, 0);
        assertEquals("under the sky", clock.credit(STEP, true, false, 0, 64, 0), "counting starts as it comes out");
        for (int i = 0; i < 200; i++) assertNull(clock.credit(STEP, true, false, i, 64, 0), "said once");
        assertEquals(201L * STEP, clock.counted());
        assertTrue(clock.counted() >= BOUND, "a search under the sky reaches the bound as before");
    }

    @Test
    void theNightIsNotCountedAnywhere() {
        var clock = new ReserveSearchClock();
        for (int i = 0; i < 500; i++) clock.credit(STEP, false, false, 0, 64, 0);
        for (int i = 0; i < 500; i++) clock.credit(STEP, false, true, 0, 10, 0);
        assertEquals(0, clock.counted());
    }

    @Test
    void aClimbThatStopsGainingHeightIsCountedAfterItsStall() {
        var clock = new ReserveSearchClock();
        for (int y = 0; y < 10; y++) clock.credit(STEP, true, true, 0, y, 0);
        assertEquals(0, clock.counted());
        // Stuck at 9: the first CLIMB_STALL ticks are not counted; after them, every tick is.
        String began = null;
        long stuck = 0;
        while (clock.counted() < BOUND) {
            String why = clock.credit(STEP, true, true, 0, 9, 0);
            if (why != null) began = why;
            stuck += STEP;
            assertTrue(stuck < 10_000, "bounded");
        }
        assertNotNull(began);
        assertTrue(began.startsWith("its climb made no height"), began);
        assertEquals(BOUND + ReserveSearchClock.CLIMB_STALL, stuck, "a stopped climb set aside a stall after the bound");
    }

    @Test
    void aNewBestHeightEndsTheStallAndStopsTheCount() {
        var clock = new ReserveSearchClock();
        clock.credit(STEP, true, true, 0, 0, 0);
        for (int i = 0; i < 40; i++) clock.credit(STEP, true, true, 0, 0, 0);
        long before = clock.counted();
        assertTrue(before > 0, "the stall counted");
        clock.credit(STEP, true, true, 0, 1, 0);
        for (int i = 0; i < 10; i++) clock.credit(STEP, true, true, 0, 1, 0);
        assertEquals(before, clock.counted(), "a step up starts the stall over, not counted for its first ticks");
    }

    @Test
    void justBelowWhereItLastHadTheSkyStillCountsAsUp() {
        var clock = new ReserveSearchClock();
        clock.credit(STEP, true, false, 0, 64, 0);
        long up = clock.counted();
        // A hillside: the sky closes over its head two below, ten along.
        clock.credit(STEP, true, true, 10, 62, 0);
        assertEquals(up + STEP, clock.counted(), "within the band: counted");
        // Back down its stair, eight below: not up, and lower than its best, so a stall begins, uncounted at first.
        clock.credit(STEP, true, true, 10, 56, 0);
        assertEquals(up + STEP, clock.counted(), "below the band: not counted at first");
    }

    @Test
    void aGapCountsNothingAndAResetStartsAfresh() {
        var clock = new ReserveSearchClock();
        assertNull(clock.credit(0, true, false, 0, 64, 0));
        assertEquals(0, clock.counted());
        clock.credit(STEP, true, false, 0, 64, 0);
        clock.reset();
        assertEquals(0, clock.counted());
        assertEquals("under the sky", clock.credit(STEP, true, false, 0, 64, 0), "said again in the next spell");
    }
}
