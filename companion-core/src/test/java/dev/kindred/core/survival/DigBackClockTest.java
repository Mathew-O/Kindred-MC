package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4hz: when a dig back to the frame, up or along, has failed. Both ask this one clock. */
class DigBackClockTest {
    private static DigBackClock at(long tick) {
        var clock = new DigBackClock();
        clock.begin(tick);
        return clock;
    }

    /** Asked every {@code step} ticks from {@code from} to {@code to}: how many of them were failures. */
    private static int ask(DigBackClock clock, long from, long to, int step, boolean held, int under) {
        int n = 0;
        for (long t = from; t <= to; t += step) if (clock.asked(t, held, under)) n++;
        return n;
    }

    @Test void askedAndGainingNothingItFailsTwiceAndIsOver() {
        var clock = at(1000);
        assertEquals(1, ask(clock, 1005, 1605, 5, false, 3));
        assertTrue(clock.open());
        assertEquals(1, ask(clock, 1610, 2210, 5, false, 3));
        assertFalse(clock.open());
        assertFalse(clock.spared());
    }

    @Test void aNightSatOutIsNotHeldAgainstIt() {
        var clock = at(1000);
        assertEquals(0, ask(clock, 1005, 11000, 5, true, 4));
        assertTrue(clock.spared());
        assertFalse(clock.spared(), "Said once a site");
        assertTrue(clock.open());
        assertEquals(1, ask(clock, 11005, 11605, 5, false, 4), "In the morning it has its whole time");
    }

    @Test void aTripForLavaIsNotHeldAgainstIt() {
        var clock = at(1000);
        assertFalse(clock.asked(1300, false, 3));
        assertFalse(clock.asked(3000, false, 3));
        assertTrue(clock.spared());
        assertEquals(0, ask(clock, 3005, 3600, 5, false, 3));
        assertTrue(clock.asked(3605, false, 3));
    }

    @Test void whatWasSpentBeforeANightStillCounts() {
        var clock = at(0);
        assertEquals(0, ask(clock, 5, 400, 5, false, 3));
        assertEquals(0, ask(clock, 405, 5000, 5, true, 3));
        assertEquals(0, ask(clock, 5005, 5200, 5, false, 3));
        assertTrue(clock.asked(5205, false, 3));
    }

    @Test void aGainStartsItAnew() {
        var clock = at(0);
        ask(clock, 5, 595, 5, false, 3);
        clock.gained(600);
        assertEquals(0, ask(clock, 605, 1200, 5, false, 3));
        assertTrue(clock.asked(1205, false, 3));
        assertFalse(clock.spared());
    }

    @Test void theGapIsTwentyTicks() {
        var clock = at(0);
        assertEquals(1, ask(clock, 20, 620, 20, false, 3));
        clock = at(0);
        assertEquals(0, ask(clock, 21, 6300, 21, false, 3));
    }

    @Test void fartherUnderThanSixteenItIsAsItWas() {
        for (boolean held : new boolean[]{true, false}) {
            var clock = at(1000);
            assertFalse(clock.asked(1600, held, 17));
            assertTrue(clock.asked(1601, held, 17));
            assertTrue(clock.asked(9000, held, 118));
            assertFalse(clock.open());
            assertFalse(clock.spared());
        }
        assertFalse(at(1000).asked(9000, false, 16));
    }

    @Test void noCellToDigIsAFailureOnceInALimit() {
        var clock = at(0);
        assertFalse(clock.empty(10));
        assertEquals(1, clock.failures());
        assertFalse(clock.empty(610));
        assertEquals(1, clock.failures());
        assertTrue(clock.empty(611));
        assertFalse(clock.open());
    }

    @Test void oneOfEachIsTwo() {
        var clock = at(0);
        assertEquals(1, ask(clock, 5, 605, 5, false, 3));
        assertTrue(clock.empty(610));
    }

    @Test void anotherSiteBeginsWithNothing() {
        var clock = at(0);
        ask(clock, 5, 1300, 5, false, 3);
        clock.begin(2000);
        assertTrue(clock.open());
        assertEquals(0, clock.failures());
        assertFalse(clock.asked(2600, false, 3));
    }
}
