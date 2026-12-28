package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Which ground is new to a player that looks for animals, and which way it takes (F-25c4hv). */
class StoodGroundTest {
    @Test
    void groundIsOldNearWhereItStoodAndNewFartherOffAndAfterItsTime() {
        var g = new StoodGround();
        assertTrue(g.isNew(0, 0, 100));
        g.stood(-3, 5, 100);
        assertFalse(g.isNew(-3, 5, 100));
        assertFalse(g.isNew(8, 5, 100), "within sixteen");
        assertTrue(g.isNew(25, 5, 100), "well off");
        assertTrue(g.isNew(-3, -28, 100));
        assertFalse(g.isNew(-3, 5, 100 + StoodGround.KEPT));
        assertTrue(g.isNew(-3, 5, 101 + StoodGround.KEPT));
        g.stood(-3, 5, 20_000);
        assertFalse(g.isNew(-3, 5, 20_001), "stood there again");
    }

    @Test
    void theWayItIsOnIsKeptWhileItLeadsToNewGroundElseTheNextThatDoesElseAsBefore() {
        var ways = List.of("south", "west", "north", "east");
        assertEquals(List.of("south", "north", "west", "east"), StoodGround.order(ways, Set.of("south", "north")::contains));
        assertEquals(List.of("west", "north", "south", "east"), StoodGround.order(ways, Set.of("west", "north")::contains));
        assertEquals(ways, StoodGround.order(ways, way -> false));
        assertEquals(ways, StoodGround.order(ways, way -> true));
    }

    @Test
    void itKeepsNoMoreThanItNeeds() {
        var g = new StoodGround();
        for (int i = 0; i < 10_000; i++) g.stood(i * 8, 0, i * 10L);
        assertFalse(g.isNew(9_999 * 8, 0, 100_000));
        assertTrue(g.isNew(0, 0, 100_000));
    }
}
