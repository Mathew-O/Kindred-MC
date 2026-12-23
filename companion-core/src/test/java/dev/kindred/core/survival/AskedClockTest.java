package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AskedClockTest {
    private static final long LIMIT = 100;

    @Test void dugThenAwayAHundredAndFiftyTicksAndBackItIsStillWalkedInto() {
        var clock = new AskedClock();
        for (long t = 1000; t <= 1020; t += 4) clock.asked(t);
        assertEquals(20, clock.asked(1170));
        assertTrue(clock.asked(1174) <= LIMIT);
    }

    @Test void askedForAllAlongItRunsOut() {
        var clock = new AskedClock();
        long total = 0;
        for (long t = 0; t <= 104; t += 4) total = clock.asked(t);
        assertTrue(total > LIMIT);
    }

    @Test void timeAwayInManyPiecesStillAddsNothing() {
        var clock = new AskedClock();
        long total = 0;
        for (long t = 0; t < 2000; t += AskedClock.GAP + 1) total = clock.asked(t);
        assertEquals(0, total);
    }

    @Test void aNewStepStartsAfresh() {
        var clock = new AskedClock();
        clock.asked(0);
        clock.asked(40);
        clock.reset();
        assertEquals(0, clock.asked(60));
    }
}
