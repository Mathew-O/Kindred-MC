package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

/** F-25c4gw: refused for sixty ticks running, that side of its hole is no room for its bed tonight. */
class BedSidesTest {
    private static final Cell EAST = new Cell(1, 20, 0), WEST = new Cell(-1, 20, 0);

    private static boolean refused(BedSides sides, Cell foot, long from, long to) {
        for (long tick = from; tick < to; tick++) if (sides.ended(foot, false, tick)) return true;
        return false;
    }

    @Test
    void refusedForSixtyTicksRunningTheSideIsSetAside() {
        var sides = new BedSides();
        assertFalse(refused(sides, EAST, 100, 160));
        assertFalse(sides.aside(EAST));
        assertTrue(sides.ended(EAST, false, 160));
        assertTrue(sides.aside(EAST));
        assertFalse(sides.aside(WEST));
        assertFalse(refused(sides, WEST, 161, 221), "each side has its own sixty");
    }

    @Test
    void aBreakThatWentOrAWhileWithNoneBeginsItAgain() {
        var sides = new BedSides();
        refused(sides, EAST, 100, 150);
        assertFalse(sides.ended(EAST, true, 150));
        assertFalse(refused(sides, EAST, 151, 211));
        assertFalse(sides.ended(EAST, false, 211 + BedSides.APART), "a while since the last");
        assertFalse(refused(sides, EAST, 232, 291));
        assertTrue(sides.ended(EAST, false, 291));
    }

    @Test
    void foundNoRoomItIsAsideAtOnceAndTheMorningForgetsIt() {
        var sides = new BedSides();
        sides.setAside(EAST);
        sides.setAside(WEST);
        assertEquals(2, sides.count());
        sides.morning();
        assertFalse(sides.aside(EAST) || sides.aside(WEST));
    }
}
