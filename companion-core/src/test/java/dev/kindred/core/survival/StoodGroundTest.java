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
    void groundBehindAWayItCouldNotWalkIsNotNewNorIsWhatLiesBesideIt() {
        var g = new StoodGround();
        g.barred(0, 0, 0, -1, 100);
        for (int across = -24; across <= 24; across += 8) assertFalse(g.isNew(across, -28, 100), "across " + across);
        assertFalse(g.isNew(0, -60, 100));
        assertTrue(g.isNew(0, 40, 100), "behind it");
        assertTrue(g.isNew(56, -28, 100), "well to the side");
        assertTrue(g.isNew(0, -28, 101 + StoodGround.KEPT));
    }

    @Test
    void onlyAWalkThatFoundNoWaySaysSoOfTheGroundAhead() {
        for (String why : List.of("No walkable route toward 757667, -46, 3752303", "Route to 58, 15, -22 is blocked", "Route to 58, 15, -22 is blocked ahead")) assertTrue(StoodGround.noWay(why), why);
        for (String why : List.of("A hostile mob is attacking; fight back first", "No weapon held; one first", "Falling: the fall to be broken with water", "The player died",
                "Hazard/threat detected: urgent retreat required", "A drop held for a mob close by is clear to take", "Route to 58, 15, -22 is under water, further than its breath",
                "Its head under and its breath too short for the way: the air it knows first")) assertFalse(StoodGround.noWay(why), why);
        assertFalse(StoodGround.noWay(null));
    }

    @Test
    void itKeepsNoMoreThanItNeeds() {
        var g = new StoodGround();
        for (int i = 0; i < 10_000; i++) g.stood(i * 8, 0, i * 10L);
        assertFalse(g.isNew(9_999 * 8, 0, 100_000));
        assertTrue(g.isNew(0, 0, 100_000));
    }
}
