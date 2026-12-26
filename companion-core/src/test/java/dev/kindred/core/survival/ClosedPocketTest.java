package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClosedPocketTest {
    private static final Cell FEET = new Cell(0, -22, 0);

    /** Its own cell and its bed's two, each two high. */
    private static Set<Cell> pocket() {
        var open = new HashSet<Cell>();
        for (int x = 0; x <= 2; x++) for (int y = 0; y <= 1; y++) open.add(FEET.add(x, y, 0));
        return open;
    }

    @Test void theRoomItSleptInIsClosedAndAllOfItIsFound() {
        var open = pocket();
        assertEquals(open, ClosedPocket.cells(FEET, open::contains, ClosedPocket.LIMIT));
    }

    @Test void aWayOutMakesItNoPocket() {
        var open = pocket();
        for (int x = 3; x < 20; x++) open.add(FEET.add(x, 0, 0));
        assertTrue(ClosedPocket.cells(FEET, open::contains, ClosedPocket.LIMIT).isEmpty());
    }

    @Test void exactlyTheLimitIsStillClosedAndOneMoreIsNot() {
        var open = new HashSet<Cell>();
        for (int x = 0; x < ClosedPocket.LIMIT; x++) open.add(FEET.add(x, 0, 0));
        assertEquals(ClosedPocket.LIMIT, ClosedPocket.cells(FEET, open::contains, ClosedPocket.LIMIT).size());
        open.add(FEET.add(ClosedPocket.LIMIT, 0, 0));
        assertTrue(ClosedPocket.cells(FEET, open::contains, ClosedPocket.LIMIT).isEmpty());
    }

    @Test void aRoomBehindTheRockIsNoPartOfIt() {
        var open = pocket();
        Cell behind = FEET.add(-8, 0, 0);
        open.add(behind);
        assertTrue(!ClosedPocket.cells(FEET, open::contains, ClosedPocket.LIMIT).contains(behind));
    }
}
