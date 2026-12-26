package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Aside from the places where mobs beat it (F-25c6k20). */
class DangerAsideTest {
    private static final Cell FEET = new Cell(0, 28, 0);

    @Test
    void straightAwayFromOneMark() {
        assertEquals(new DangerAside.Way(Side.WEST, 22), DangerAside.soonest(FEET, List.of(new Cell(3, 28, 0)), List.of()).orElseThrow());
        assertEquals(new DangerAside.Way(Side.NORTH, 15), DangerAside.soonest(FEET, List.of(new Cell(0, -35, 10)), List.of()).orElseThrow());
    }

    @Test
    void awayFromOneIsNotInToAnother() {
        // West leads clear of the first in 5, and into the second.
        var two = List.of(new Cell(20, 28, 0), new Cell(-22, 28, 0));
        var way = DangerAside.soonest(FEET, two, List.of()).orElseThrow();
        assertTrue(way.side() == Side.NORTH || way.side() == Side.SOUTH, way.toString());
        assertEquals(15, way.cells());
    }

    @Test
    void aWayRefusedIsNotTakenAgain() {
        assertTrue(DangerAside.soonest(FEET, List.of(new Cell(3, 28, 0)), List.of(Side.WEST)).orElseThrow().side() != Side.WEST);
        assertTrue(DangerAside.soonest(FEET, List.of(new Cell(3, 28, 0)), List.of(Side.values())).isEmpty());
    }

    @Test
    void ringedByMarksThereIsNone() {
        var ring = List.of(new Cell(20, 0, 0), new Cell(-20, 0, 0), new Cell(0, 0, 20), new Cell(0, 0, -20));
        assertTrue(DangerAside.soonest(FEET, ring, List.of()).isEmpty());
    }
}
