package dev.kindred.core.route;

import dev.kindred.core.route.FrameWater.Step;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** F-22c128's wait and fill, F-22c221's bound. */
class FrameWaterTest {
    private final FrameWater water = new FrameWater();

    /** Wet from {@code tick} on until it is to be filled; returns that tick. */
    private long told(long site, long cell, long tick) {
        for (; water.wet(site, cell, tick) == Step.WAIT; tick += 5) { }
        return tick;
    }

    @Test void waitsThenFills() {
        assertEquals(Step.WAIT, water.wet(1, 7, 0));
        for (long t = 20; t < 200; t += 20) assertEquals(Step.WAIT, water.wet(1, 7, t));
        assertEquals(Step.FIRST_FILL, water.wet(1, 7, 200));
        assertEquals(Step.FILL, water.wet(1, 7, 205));
    }

    @Test void aLongGapStartsTheWaitOver() {
        water.wet(1, 7, 0);
        assertEquals(Step.WAIT, water.wet(1, 7, 250));
        for (long t = 300; t < 450; t += 50) assertEquals(Step.WAIT, water.wet(1, 7, t));
        assertEquals(Step.FIRST_FILL, water.wet(1, 7, 450));
    }

    @Test void theThirdTimeItIsBackTheSiteGoes() {
        long t = told(1, 7, 0);
        for (int n = 1; n <= 2; n++) {
            water.filled(7);
            assertEquals(Step.FILL, water.wet(1, 7, t += 40));
        }
        water.filled(7);
        assertEquals(Step.GIVE_UP, water.wet(1, 7, t + 40));
        assertEquals(3, water.back(7));
    }

    /** Both fed from beside the frame: neither starts the other's count over. */
    @Test void twoWetCellsTakingTurnsEndItToo() {
        long t = told(1, 7, 0);
        water.filled(7);
        t = told(1, 8, t + 40);
        water.filled(8);
        Step step = Step.FILL;
        int turns = 0;
        for (; step != Step.GIVE_UP && turns < 20; turns++) {
            long cell = turns % 2 == 0 ? 7 : 8;
            step = water.wet(1, cell, t += 40);
            water.filled(cell);
        }
        assertEquals(Step.GIVE_UP, step);
        assertEquals(5, turns);
    }

    @Test void washedOffItsStandItDoesNotTryForEver() {
        long t = told(1, 7, 0);
        water.filled(7);
        assertEquals(Step.FILL, water.wet(1, 7, t += 40));
        for (int n = 0; n < 3; n++) assertEquals(Step.FILL, water.wet(1, 7, t += 300));
        assertEquals(Step.GIVE_UP, water.wet(1, 7, t + 300));
    }

    @Test void noCountFromATimeAwayBeforeAnyFillFailed() {
        long t = told(1, 7, 0);
        for (int n = 0; n < 20; n++) assertEquals(Step.FILL, water.wet(1, 7, t += 300));
    }

    /** Dry for ten seconds it had drained: the water of a cast that runs through it later is waited on as any. */
    @Test void drainedItsNextWaterIsNew() {
        long t = told(1, 7, 0);
        water.filled(7);
        water.dry(1, 7, t += 40);
        water.dry(1, 7, t += 201);
        assertEquals(Step.WAIT, water.wet(1, 7, t));
        assertEquals(0, water.back(7));
    }

    @Test void dryForAMomentOnlyItCounts() {
        long t = told(1, 7, 0);
        water.filled(7);
        water.dry(1, 7, t += 40);
        assertEquals(Step.FILL, water.wet(1, 7, t + 10));
        assertEquals(1, water.back(7));
    }

    @Test void anotherSiteBeginsWithNone() {
        long t = told(1, 7, 0);
        water.filled(7);
        water.wet(1, 7, t += 40);
        assertEquals(Step.WAIT, water.wet(2, 7, t + 1));
        assertEquals(0, water.back(7));
    }
}
