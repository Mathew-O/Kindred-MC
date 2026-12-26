package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where a dig down to a portal deep under water begins (F-25c6k4), its cells from e40c12's seed 101. */
class DryStartTest {
    private static final int RING = 12;
    private static final Cell PORTAL = new Cell(-404, -50, -24);
    /** Swimming over the portal's column, where 101's dig was refused. */
    private static final Cell AFLOAT = new Cell(-408, 62, -35);
    /** Its way overland, 34.2 across and 114 below, and the ground before it. */
    private static final Cell SHORE = new Cell(-408, 64, -58), INLAND = new Cell(-380, 66, -80);
    private static final Cell SWUM = new Cell(-408, 61, -49);
    /** The sea there: every column north of the shore's. */
    private static final Predicate<Cell> SEA = c -> c.z() > -55;

    private static Optional<Cell> choose(Cell... stood) {
        return DryStart.choose(List.of(stood), SEA, AFLOAT, PORTAL, RING, Set.of(), c -> true);
    }

    @Test
    void theShoreItCameFromIsChosen() {
        assertEquals(Optional.of(SHORE), choose(INLAND, SHORE, SWUM, AFLOAT));
    }

    @Test
    void aDryCellWithinTheRingLeavesTheDigAsItWas() {
        Predicate<Cell> sea = c -> SEA.test(c) && c.z() != -30;
        assertTrue(DryStart.choose(List.of(SHORE, new Cell(-404, 63, -30)), sea, AFLOAT, PORTAL, RING, Set.of(), c -> true).isEmpty());
    }

    @Test
    void offSeenWaterTheDigIsAsItWas() {
        assertTrue(DryStart.choose(List.of(SHORE), c -> false, AFLOAT, PORTAL, RING, Set.of(), c -> true).isEmpty(), "no water seen");
        assertTrue(DryStart.choose(List.of(INLAND, SHORE), SEA, SHORE, PORTAL, RING, Set.of(), c -> true).isEmpty(), "its feet dry");
    }

    @Test
    void furtherAcrossThanThePortalIsBelowIsNeverChosen() {
        assertTrue(choose(new Cell(-404, 64, -139)).isEmpty(), "115 across, 114 below");
        assertEquals(Optional.of(new Cell(-404, 64, -138)), choose(new Cell(-404, 64, -138)), "114 across, 114 below");
    }

    /** The nearest dry cell is too low to reach from; the next, higher and further out, is not. */
    @Test
    void theNearestPastTheBoundIsPassedOverForTheNextInsideIt() {
        Cell low = new Cell(-404, -20, -56);
        assertFalse(DryStart.reaches(low, PORTAL), "32 across, 30 below");
        assertEquals(Optional.of(SHORE), choose(low, SHORE, INLAND));
    }

    @Test
    void equallyFarAcrossTheNearerToItsFeetIsChosen() {
        Cell west = new Cell(-414, 64, -58), east = new Cell(-394, 64, -58);
        assertEquals(Optional.of(west), choose(east, west));
        assertEquals(Optional.of(west), choose(west, east));
    }

    /** e40c13's 606: at the waterline every step down was refused for the sea; four back, none of it is within three (F-25c6k4b). */
    @Test
    void aCellBackFromTheWaterGoesBeforeANearerOneByIt() {
        Cell four = new Cell(-408, 64, -59), three = new Cell(-408, 64, -57), further = new Cell(-408, 64, -62), line = new Cell(-408, 63, -55);
        assertTrue(DryStart.backFromWater(SHORE, SEA) && !DryStart.backFromWater(three, SEA));
        assertEquals(Optional.of(SHORE), choose(line, three, SHORE, four, further), "the nearest of those back from it");
        assertEquals(Optional.of(SHORE), choose(further, four, SHORE, three, line), "in either order");
        assertEquals(Optional.of(line), choose(three, line), "with none back from it, the nearest as before");
    }

    @Test
    void nothingStoodInDryIsNone() {
        assertTrue(choose(SWUM, AFLOAT).isEmpty());
        assertTrue(choose().isEmpty());
    }

    @Test
    void aStartSpentIsNotChosenAgain() {
        assertEquals(Optional.of(INLAND), DryStart.choose(List.of(INLAND, SHORE), SEA, AFLOAT, PORTAL, RING, Set.of(SHORE), c -> true));
        assertTrue(DryStart.choose(List.of(INLAND, SHORE), SEA, AFLOAT, PORTAL, RING, Set.of(SHORE, INLAND), c -> true).isEmpty());
    }

    /** From the shoreline only the step inland is allowed at first: further across than the start, and it goes on. */
    @Test
    void theDescentGoesOnWhileThePortalIsStillInReachByStairs() {
        assertTrue(DryStart.goesOn(35.2, 113, RING), "101, one step inland of its shore");
        assertTrue(DryStart.goesOn(20, 20, RING));
        assertFalse(DryStart.goesOn(20, 19, RING), "20 across, 19 below");
        assertTrue(DryStart.goesOn(12, 3, RING), "within the ring, as every descent");
        assertFalse(DryStart.goesOn(12.1, 3, RING));
    }

    /** A cell it jumped through on the shore is no start: the ground under it is (F-25c6k24). */
    @Test
    void theGroundIsChosenAndNotTheJumpOverIt() {
        Cell portal = new Cell(0, -15, 0), afloat = new Cell(12, 45, 0), jump = new Cell(44, 47, 0), ground = new Cell(44, 46, 0);
        for (var stood : java.util.List.of(java.util.List.of(jump, ground, afloat), java.util.List.of(ground, jump, afloat))) {
            org.junit.jupiter.api.Assertions.assertEquals(java.util.Optional.of(ground),
                    DryStart.choose(stood, c -> c.x() < 40, afloat, portal, 12, java.util.Set.of(), c -> true));
        }
    }
}
