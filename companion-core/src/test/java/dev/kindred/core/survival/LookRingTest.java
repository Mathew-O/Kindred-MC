package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ej, slice E: where a player's looks for animals keep to. */
class LookRingTest {
    /** As far east as it goes, 28 at a time, while the ring allows it. */
    private static int eastFrom(LookRing ring, int x) {
        while (LookRing.allows(ring.x(), ring.z(), LookRing.REACH, x, 0, x + 28, 0)) x += 28;
        return x;
    }

    @Test
    void threeLooksInARowNeverGoMoreThanOneReachFromTheFirstOnesStart() {
        var ring = new LookRing();
        int x = 0;
        long tick = 0;
        for (int look = 0; look < 3; look++, tick += 11_000) {
            assertEquals(look == 0, ring.looks(x, 0, tick));
            x = eastFrom(ring, x);
            assertTrue(x <= 160, "look " + look + " at " + x);
        }
    }

    @Test
    void aLookLongAfterOrAfterWorkElsewhereHasItsOwnCentre() {
        var ring = new LookRing();
        ring.looks(0, 0, 0);
        assertTrue(ring.looks(150, 0, 12_001), "long after");
        ring.worked(150 + 96, 0);
        assertFalse(ring.looks(200, 0, 12_100), "work close by is not elsewhere");
        ring.worked(400, 0);
        assertTrue(ring.looks(400, 0, 12_200), "work elsewhere");
        ring.forget();
        assertTrue(ring.looks(0, 0, 12_300), "a new life");
    }

    @Test
    void pastTheRingOnlyTheWayBackIsOpen() {
        assertTrue(LookRing.allows(0, 0, 192, 230, 0, 202, 0));
        assertFalse(LookRing.allows(0, 0, 192, 230, 0, 258, 0));
        assertFalse(LookRing.allows(0, 0, 192, 230, 0, 230, 28));
        assertTrue(LookRing.allows(0, 0, 192, 0, 0, 28, 0));
    }
}
