package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6j7: the step fill out of a pit toward the portal, counted on its outcome and bounded, its block and its cell. */
class ClimbOutTest {
    private static final long PORTAL = ClimbOut.pack(10, 64, 10);
    private static final long FEET = ClimbOut.pack(10, 61, 14);

    @Test
    void threePlacedFillsAtTheSameFeetThenOneGiveUpThenNothing() {
        var out = new ClimbOut();
        for (int i = 1; i <= ClimbOut.MAX_TRIES; i++) {
            assertEquals(ClimbOut.Turn.WAY_OUT, out.next(FEET, PORTAL));
            out.given();
            out.placed(false);
            assertEquals(i, out.tries());
        }
        assertEquals(ClimbOut.Turn.GIVE_UP, out.next(FEET, PORTAL));
        assertEquals(ClimbOut.Turn.NOTHING, out.next(FEET, PORTAL));
    }

    @Test
    void threeRefusedFillsAtTheSameFeetGiveUpWithTheirReasonsAndSpendNoReserve() {
        var out = new ClimbOut();
        for (int i = 1; i <= ClimbOut.MAX_TRIES; i++) {
            assertEquals(ClimbOut.Turn.WAY_OUT, out.next(FEET, PORTAL));
            out.given();
            out.refused("refused " + i);
        }
        assertEquals(0, out.tries(), "a refusal is not a try");
        assertEquals(0, out.fromReserve(), "nor a dip");
        assertEquals(ClimbOut.MAX_TRIES, out.refusedCount());
        assertEquals(List.of("refused 1", "refused 2", "refused 3"), out.refusals());
        assertEquals(ClimbOut.Turn.GIVE_UP, out.next(FEET, PORTAL));
        assertEquals(ClimbOut.Turn.NOTHING, out.next(FEET, PORTAL));
    }

    @Test
    void fillsHandedOutAndNeverBegunAreBoundedToo() {
        var out = new ClimbOut();
        for (int i = 0; i < ClimbOut.MAX_GIVEN; i++) {
            assertEquals(ClimbOut.Turn.WAY_OUT, out.next(FEET, PORTAL));
            out.given();
        }
        assertEquals(ClimbOut.Turn.GIVE_UP, out.next(FEET, PORTAL), "no outcome ever came: still bounded");
    }

    @Test
    void newFeetOrANewPortalCountAgain() {
        var out = new ClimbOut();
        for (int i = 0; i < 3; i++) { out.next(FEET, PORTAL); out.given(); out.refused("x"); }
        assertEquals(ClimbOut.Turn.GIVE_UP, out.next(FEET, PORTAL));
        assertEquals(ClimbOut.Turn.WAY_OUT, out.next(ClimbOut.pack(10, 62, 14), PORTAL), "a step up: new feet");
        assertEquals(0, out.refusedCount());
        assertEquals(ClimbOut.Turn.WAY_OUT, out.next(FEET, ClimbOut.pack(40, 64, 10)), "a new portal");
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
    void belowTheReserveAtMostThreePlacedBlocksAPortal() {
        // Bladeless held 4 cobblestone of the trip's 48: every fill dips into the reserve, and the fill still acts.
        var out = new ClimbOut();
        out.next(FEET, PORTAL);
        for (int i = 0; i < ClimbOut.MAX_TRIES; i++) {
            assertTrue(ClimbOut.dipsIntoReserve(true, 4 - i, 48));
            assertTrue(out.mayFillWith(true, 4 - i, 48), "fill " + (i + 1) + " from the reserve");
            out.placed(true);
            assertEquals(i + 1, out.fromReserve());
        }
        assertFalse(out.mayFillWith(true, 1, 48), "a fourth from the reserve: no");
        assertTrue(out.mayFillWith(false, 1, 48), "a block not the trip's: still");
        out.next(ClimbOut.pack(10, 62, 14), PORTAL);
        assertFalse(out.mayFillWith(true, 1, 48), "new feet, the same portal: the reserve's count kept");
        out.next(ClimbOut.pack(10, 62, 14), ClimbOut.pack(40, 64, 10));
        assertTrue(out.mayFillWith(true, 1, 48), "a new portal");
        out.placed(false);
        assertEquals(0, out.fromReserve(), "a fill from above the reserve is not counted against it");
    }

    @Test
    void aFillOverTheBreakInFlightIsRefusedAndTheNextCellChosen() {
        var overTheBreak = new ClimbOut.Candidate(true, true, true, true);
        var next = new ClimbOut.Candidate(true, true, true, false);
        assertFalse(overTheBreak.takes());
        assertEquals(1, ClimbOut.choose(List.of(overTheBreak, next)));
    }

    @Test
    void aFillNeedsASolidSupportAnOpenCellAndAnAllowedOne() {
        assertFalse(new ClimbOut.Candidate(true, true, false, false).takes(), "nothing under it");
        assertFalse(new ClimbOut.Candidate(false, true, true, false).takes(), "not open");
        assertFalse(new ClimbOut.Candidate(true, false, true, false).takes(), "not allowed");
        assertTrue(new ClimbOut.Candidate(true, true, true, false).takes());
        assertEquals(-1, ClimbOut.choose(List.of(new ClimbOut.Candidate(true, true, false, false))));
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

    @Test
    void aDecisionReturningTheFillWhileAnotherTaskRunsSpendsNothing() {
        var out = new ClimbOut();
        for (int i = 0; i < 20; i++) assertEquals(ClimbOut.Turn.WAY_OUT, out.next(FEET, PORTAL), "decision " + i + ": nothing begun, nothing spent");
        assertEquals(0, out.tries());
        assertEquals(0, out.refusedCount());
        out.given();
        out.placed(true);
        assertEquals(1, out.tries());
    }

    @Test
    void withNoSupportedSideTheCellUnderASideIsFilledFirst() {
        var side = new ClimbOut.Candidate(true, true, false, false);     // open, allowed, air under it
        var under = new ClimbOut.Candidate(true, true, true, false);     // the cell under it: open, allowed, solid under that
        var choice = ClimbOut.chooseWithSupport(List.of(side), List.of(under));
        assertEquals(new ClimbOut.Choice(0, true), choice);
    }

    @Test
    void withNoSupportTwoDeepNothingIsChosen() {
        var side = new ClimbOut.Candidate(true, true, false, false);
        var under = new ClimbOut.Candidate(true, true, false, false);    // air under that too: never a chain
        assertEquals(null, ClimbOut.chooseWithSupport(List.of(side), List.of(under)));
        var overTheBreak = new ClimbOut.Candidate(true, true, true, true);
        assertEquals(null, ClimbOut.chooseWithSupport(List.of(side), List.of(overTheBreak)), "its support the break in flight");
    }

    @Test
    void aDeeperFillIsNeverChosenOverASideCellWithSupport() {
        var unsupported = new ClimbOut.Candidate(true, true, false, false);
        var underIt = new ClimbOut.Candidate(true, true, true, false);
        var supported = new ClimbOut.Candidate(true, true, true, false);
        var choice = ClimbOut.chooseWithSupport(List.of(unsupported, supported), List.of(underIt, new ClimbOut.Candidate(false, true, true, false)));
        assertEquals(new ClimbOut.Choice(1, false), choice);
    }

    @Test
    void withOneCellSetAsideItPicksAnotherOpenSide() {
        var setAside = new ClimbOut.Candidate(true, true, true, false, true);
        var other = new ClimbOut.Candidate(true, true, true, false, false);
        assertEquals(new ClimbOut.Choice(1, false), ClimbOut.chooseWithSupport(List.of(setAside, other), List.of(setAside, other)));
    }

    @Test
    void withEverySideSetAsideItRefusesAtOnce() {
        var setAside = new ClimbOut.Candidate(true, true, true, false, true);
        var underSetAside = new ClimbOut.Candidate(true, true, true, false, true);
        assertEquals(null, ClimbOut.chooseWithSupport(List.of(setAside, setAside), List.of(underSetAside, underSetAside)));
        // Refused before it is handed out: a refusal toward the give-up, as before.
        var out = new ClimbOut();
        long feet = ClimbOut.pack(10, 61, 14), portal = ClimbOut.pack(10, 64, 10);
        for (int i = 0; i < ClimbOut.MAX_TRIES; i++) { out.next(feet, portal); out.refused("every side set aside"); }
        assertEquals(ClimbOut.Turn.GIVE_UP, out.next(feet, portal));
    }

    @Test
    void withNothingSetAsideTheChoiceIsAsBefore() {
        var a = new ClimbOut.Candidate(true, true, false, false);
        var b = new ClimbOut.Candidate(true, true, true, false);
        var underA = new ClimbOut.Candidate(true, true, true, false);
        var underB = new ClimbOut.Candidate(false, true, true, false);
        assertEquals(new ClimbOut.Candidate(true, true, true, false, false), b, "four arguments: not set aside");
        assertEquals(new ClimbOut.Choice(1, false), ClimbOut.chooseWithSupport(List.of(a, b), List.of(underA, underB)));
        assertEquals(new ClimbOut.Choice(0, true), ClimbOut.chooseWithSupport(List.of(a), List.of(underA)));
    }
}
