package dev.kindred.core.tactics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4dh12's exception: its own way out under way means no hold; nothing moving, the hold. */
class HeadwayTest {
    @Test
    void noneMeansTheHold() {
        var headway = new Headway();
        assertEquals(Long.MAX_VALUE, headway.age(1_000));
        assertFalse(headway.underWay(1_000), "Sealed and e40c11's shelter: nothing done, the hold");
        assertEquals("none", headway.what());
    }

    @Test
    void aClearOfItsClimbCounts() {
        var headway = new Headway();
        headway.made(100, "Climb toward the surface for food: clear 3, 4, 2");
        assertTrue(headway.underWay(104), "CoverClimb's 4 ticks");
        assertTrue(headway.underWay(119), "and 19");
        assertEquals("Climb toward the surface for food: clear 3, 4, 2", headway.what());
    }

    @Test
    void coverOrAHoleUpBlockCounts() {
        var headway = new Headway();
        headway.made(500, "Take cover from zombie");
        assertTrue(headway.underWay(510));
        headway.made(700, "Hole up: seal 1, 2, 3");
        assertEquals(0, headway.age(700));
    }

    @Test
    void itsFeetRisingOnTheGroundCountsAndFallingDoesNot() {
        var headway = new Headway();
        headway.onGround(10, 60);
        assertFalse(headway.underWay(10), "the first ground it stands on is no rise");
        headway.onGround(20, 59);
        assertFalse(headway.underWay(20), "down is not headway");
        headway.onGround(30, 60);
        assertTrue(headway.underWay(30));
        assertEquals("its feet rose to 60", headway.what());
    }

    @Test
    void theWindowsEdge() {
        var headway = new Headway();
        headway.made(1_000, "Climb up to the portal: step up");
        assertTrue(headway.underWay(1_000 + Headway.WINDOW), "at the edge: under way");
        assertFalse(headway.underWay(1_000 + Headway.WINDOW + 1), "past it: the hold");
    }

    @Test
    void aWayOutStillTriedIsUnderWayForLonger() {
        var climb = new Headway();
        climb.tried(1_000);
        assertFalse(climb.underWay(1_010), "tried and never got on: the sealed cell");
        climb.made(1_100, "a clear");
        assertFalse(climb.underWay(1_331), "231 ticks on and not tried since");
        climb.tried(1_330);
        assertTrue(climb.underWay(1_331), "Covered's: 231 ticks on, its climb cut off a tick ago");
        assertFalse(climb.underWay(1_391), "not tried for a window");
        climb.tried(1_701);
        assertFalse(climb.underWay(1_701), "no headway for ten windows, however tried");
    }
}
