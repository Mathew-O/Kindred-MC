package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6n19: how long a blaze's shot is on its way, and by when its last has landed. Measured beside a traced run of 1530142077. */
class KnockBraceTest {
    @Test
    void aShotIsSlowAtFirst() {
        assertEquals(0, KnockBrace.flight(0));
        assertEquals(16, KnockBrace.flight(10)); // As F-25c6i3k measured it.
        // Traced: a blaze 38.6 off went alight, and its first shot landed 101 ticks on, 41 after it was shot at the most.
        assertTrue(KnockBrace.flight(38.6) >= 34 && KnockBrace.flight(38.6) <= 41, "over 38.6 blocks: " + KnockBrace.flight(38.6));
        for (int off = 1; off < 48; off++) assertTrue(KnockBrace.flight(off + 1) >= KnockBrace.flight(off));
    }

    @Test
    void seenToGoDarkItsLastShotLandsAFlightLater() {
        assertEquals(1078 + KnockBrace.flight(24) + KnockBrace.SPARE, KnockBrace.landed(1000, 1077, 1078, 24));
    }

    @Test
    void lostFromSightAlightItCountsAsShootingToTheEndOfItsBurst() {
        assertEquals(1000 + KnockBrace.LIT + KnockBrace.flight(24) + KnockBrace.SPARE, KnockBrace.landed(1000, 1020, -1, 24));
    }
}
