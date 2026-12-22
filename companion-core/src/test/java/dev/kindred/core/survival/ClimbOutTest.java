package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClimbOutTest {
    @Test
    void threeWaysOutThenOneGiveUpThenNothingAndNoFourthTry() {
        var climb = new ClimbOut();
        for (int i = 1; i <= ClimbOut.MAX_TRIES; i++) {
            assertEquals(ClimbOut.Turn.WAY_OUT, climb.next(10, 20), "try " + i);
            assertEquals(i, climb.tries());
        }
        assertEquals(ClimbOut.Turn.GIVE_UP, climb.next(10, 20), "one give-up line");
        for (int i = 0; i < 5; i++) assertEquals(ClimbOut.Turn.NOTHING, climb.next(10, 20), "no fourth try, no second line");
        assertEquals(ClimbOut.MAX_TRIES, climb.tries());
    }

    @Test
    void newFeetOrANewPortalStartTheCountAgain() {
        var climb = new ClimbOut();
        for (int i = 0; i < ClimbOut.MAX_TRIES + 2; i++) climb.next(10, 20);
        assertEquals(ClimbOut.Turn.WAY_OUT, climb.next(11, 20), "new feet");
        assertEquals(1, climb.tries());
        for (int i = 0; i < ClimbOut.MAX_TRIES + 2; i++) climb.next(11, 20);
        assertEquals(ClimbOut.Turn.WAY_OUT, climb.next(11, 21), "a new portal");
        assertEquals(1, climb.tries());
    }

    @Test
    void thePillarSpendsNoBlockTheTripHasReserved() {
        assertTrue(ClimbOut.mayPillarWith(false, 0, 48), "dirt or stone: not the trip's");
        assertFalse(ClimbOut.mayPillarWith(true, 48, 48), "cobblestone the trip still needs");
        assertFalse(ClimbOut.mayPillarWith(true, 10, 48));
        assertTrue(ClimbOut.mayPillarWith(true, 49, 48), "beyond what the trip needs");
    }

    @Test
    void theFillNeverTakesThePortalsSurroundItsCellsOrTheWalkIn() {
        var surround = new ClimbOut.Box(0, 0, 0, 5, 6, 3);
        java.util.Set<Long> portal = java.util.Set.of(ClimbOut.pack(2, 2, 1), ClimbOut.pack(2, 3, 1));
        java.util.Set<Long> approach = java.util.Set.of(ClimbOut.pack(7, 1, 5));
        assertFalse(ClimbOut.mayFill(3, 1, 2, surround, portal, approach), "the surround");
        assertFalse(ClimbOut.mayFill(2, 2, 1, null, portal, approach), "a portal cell");
        assertFalse(ClimbOut.mayFill(7, 1, 5, surround, portal, approach), "the walk in");
        assertTrue(ClimbOut.mayFill(7, 1, 6, surround, portal, approach), "the trench's open cell elsewhere");
        assertTrue(ClimbOut.mayFill(6, 0, 4, surround, portal, approach), "just outside the surround");
    }

    @Test
    void packHasBlockPosAsLongsLayout() {
        // x 26 bits at 38, z 26 bits at 12, y 12 bits at 0 (BlockPos.asLong in 1.21.1); negatives in two's complement.
        assertEquals((1L << 38) | (3L << 12) | 2L, ClimbOut.pack(1, 2, 3));
        assertEquals((0x3FFFFFFL << 38) | (0x3FFFFFFL << 12) | 0xFFFL, ClimbOut.pack(-1, -1, -1));
    }
}
