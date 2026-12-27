package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6n24: a refused walk holds near where it was refused, and for a while; elsewhere the walk is asked again. */
class RefusedWalkTest {
    private static final Cell HERE = new Cell(10, 70, -4);

    @Test
    void holdsSevenOffAndIsAskedAgainNineOff() {
        var walk = new RefusedWalk();
        walk.refused(HERE, 100);
        assertTrue(walk.holds(HERE, 101));
        assertTrue(walk.holds(new Cell(17, 70, -4), 101));
        assertFalse(walk.holds(new Cell(19, 70, -4), 101));
        assertTrue(walk.holds(new Cell(10, 77, -4), 101), "up counts as along");
        assertFalse(walk.holds(new Cell(10, 79, -4), 101));
        assertEquals(9, walk.off(new Cell(10, 70, 5)));
    }

    @Test
    void lapsesWithTimeAndNeverHeldBefore() {
        var walk = new RefusedWalk();
        assertFalse(walk.holds(HERE, 0));
        assertEquals(-1, walk.off(HERE));
        walk.refused(HERE, 100);
        assertTrue(walk.holds(HERE, 100 + RefusedWalk.HOLDS));
        assertFalse(walk.holds(HERE, 101 + RefusedWalk.HOLDS));
    }

    @Test
    void theLatestRefusalIsWhatCounts() {
        var walk = new RefusedWalk();
        walk.refused(HERE, 100);
        walk.refused(new Cell(30, 70, -4), 200);
        assertFalse(walk.holds(HERE, 201));
        assertTrue(walk.holds(new Cell(30, 72, -4), 201));
    }

    @Test
    void aWayMadeOnFromThereTakesItAlongForNoLonger() {
        var walk = new RefusedWalk();
        walk.goesOn(new Cell(0, 64, 0), 5);
        assertFalse(walk.holds(new Cell(0, 64, 0), 6), "never refused, nothing to take along");
        walk.refused(new Cell(0, 64, 0), 10);
        for (int up = 1; up <= 20; up++) walk.goesOn(new Cell(0, 64 + up, 0), 10 + up);
        assertTrue(walk.holds(new Cell(0, 84, 0), 31));
        assertFalse(walk.holds(new Cell(0, 64, 0), 31), "of where it is now, not of where it began");
        assertFalse(walk.holds(new Cell(0, 84, 0), 11 + RefusedWalk.HOLDS));
        walk.goesOn(new Cell(40, 84, 0), 32);
        assertFalse(walk.holds(new Cell(40, 84, 0), 33), "not carried over a jump");
    }
}
