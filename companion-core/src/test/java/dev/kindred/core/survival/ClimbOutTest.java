package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6j7: the step fill out of a pit toward the portal, bounded, its block and its cell. */
class ClimbOutTest {
    private static final long PORTAL = ClimbOut.pack(10, 64, 10);

    @Test
    void threeFillsForTheSameFeetThenOneGiveUpThenNothing() {
        var out = new ClimbOut();
        long feet = ClimbOut.pack(10, 61, 14);
        for (int i = 1; i <= ClimbOut.MAX_TRIES; i++) {
            assertEquals(ClimbOut.Turn.WAY_OUT, out.next(feet, PORTAL));
            assertEquals(i, out.tries());
        }
        assertEquals(ClimbOut.Turn.GIVE_UP, out.next(feet, PORTAL));
        assertEquals(ClimbOut.Turn.NOTHING, out.next(feet, PORTAL));
        assertEquals(ClimbOut.Turn.NOTHING, out.next(feet, PORTAL));
    }

    @Test
    void newFeetOrANewPortalCountAgain() {
        var out = new ClimbOut();
        long feet = ClimbOut.pack(10, 61, 14);
        for (int i = 0; i < 4; i++) out.next(feet, PORTAL);
        assertEquals(ClimbOut.Turn.WAY_OUT, out.next(ClimbOut.pack(10, 62, 14), PORTAL), "a step up: new feet");
        assertEquals(1, out.tries());
        for (int i = 0; i < 4; i++) out.next(feet, PORTAL);
        assertEquals(ClimbOut.Turn.WAY_OUT, out.next(feet, ClimbOut.pack(40, 64, 10)), "a new portal");
    }

    @Test
    void aBlockNotTheTripsAndTheTripsAboveItsNeedAlwaysFill() {
        var out = new ClimbOut();
        assertTrue(out.mayFillWith(false, 0, 48));
        assertTrue(out.mayFillWith(true, 49, 48));
        assertFalse(ClimbOut.dipsIntoReserve(true, 49, 48));
        assertFalse(ClimbOut.dipsIntoReserve(false, 4, 48));
    }

    @Test
    void belowTheReserveAtMostThreeBlocksAPortal() {
        // Bladeless held 4 cobblestone of the trip's 48: every fill dips into the reserve, and the fill still acts.
        var out = new ClimbOut();
        out.next(ClimbOut.pack(10, 61, 14), PORTAL);
        for (int i = 0; i < ClimbOut.MAX_TRIES; i++) {
            assertTrue(ClimbOut.dipsIntoReserve(true, 4 - i, 48));
            assertTrue(out.mayFillWith(true, 4 - i, 48), "fill " + (i + 1) + " from the reserve");
            out.filled(true);
            assertEquals(i + 1, out.fromReserve());
        }
        assertFalse(out.mayFillWith(true, 1, 48), "a fourth from the reserve: no");
        assertTrue(out.mayFillWith(false, 1, 48), "a block not the trip's: still");
        // New feet for the same portal keep the reserve's count; a new portal starts it again.
        out.next(ClimbOut.pack(10, 62, 14), PORTAL);
        assertFalse(out.mayFillWith(true, 1, 48));
        out.next(ClimbOut.pack(10, 62, 14), ClimbOut.pack(40, 64, 10));
        assertTrue(out.mayFillWith(true, 1, 48));
        // A fill from above the reserve is not counted against it.
        out.filled(false);
        assertEquals(0, out.fromReserve());
    }

    @Test
    void neverInThePortalsSurround() {
        var surround = new ClimbOut.Box(8, 62, 8, 13, 70, 12);
        assertFalse(ClimbOut.mayFill(10, 63, 12, surround, Set.of(), Set.of()));
        assertFalse(ClimbOut.mayFill(8, 62, 8, surround, Set.of(), Set.of()), "its corner, inclusive");
        assertTrue(ClimbOut.mayFill(10, 61, 14, surround, Set.of(), Set.of()), "outside it");
    }

    @Test
    void neverOneOfThePortalsCells() {
        assertFalse(ClimbOut.mayFill(10, 64, 10, null, Set.of(ClimbOut.pack(10, 64, 10)), Set.of()));
        assertTrue(ClimbOut.mayFill(11, 64, 10, null, Set.of(ClimbOut.pack(10, 64, 10)), Set.of()));
    }

    @Test
    void neverOneTheWalkInCrosses() {
        assertFalse(ClimbOut.mayFill(10, 64, 11, null, Set.of(), Set.of(ClimbOut.pack(10, 64, 11))));
        assertTrue(ClimbOut.mayFill(10, 63, 11, null, Set.of(), Set.of(ClimbOut.pack(10, 64, 11))));
    }

    @Test
    void packIsBlockPosLayout() {
        assertEquals(0L, ClimbOut.pack(0, 0, 0));
        assertEquals(1L << 38, ClimbOut.pack(1, 0, 0));
        assertEquals(1L << 12, ClimbOut.pack(0, 0, 1));
        assertEquals(1L, ClimbOut.pack(0, 1, 0));
        assertEquals(0xFFFL, ClimbOut.pack(0, -1, 0));
    }
}
