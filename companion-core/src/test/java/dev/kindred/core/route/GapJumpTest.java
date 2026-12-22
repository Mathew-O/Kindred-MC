package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6n9: the jump reckoned against the bodies traced on e40c12r's ground, each into the lava. */
class GapJumpTest {
    private static final GapJump.Cells NONE = (x, y, z) -> false;
    /** 303's gap: lava falling at x 96, z -82 and -81, and at x 95, z -83. */
    private static final GapJump.Cells FALL = (x, y, z) -> y >= 68 && (x == 96 && (z == -82 || z == -81) || x == 95 && z == -83);

    @Test void theSprintOver606sHoleFollowsItsTraceAndGoesPastItsBlock() {
        // Lavarimb, t 5: x 44.79, z 39.70, 0.115 a tick. Down at 47.5, the block's middle at 46.5.
        var flight = GapJump.fly(44.79, 89, 39.70, 0.115, 0, -90, 46.5, 39.5, true, GapJump.HELD, 0.1, NONE, NONE);
        assertEquals(GapJump.Answer.PAST, flight.answer(), flight.toString());
    }

    @Test void overThatHoleItFindsAJumpThatLands() {
        var jump = GapJump.choose(44.79, 89, 39.70, 0.115, 0, -90, 46.5, 39.5, true, 0.1, NONE, NONE);
        assertNotNull(jump);
        assertFalse(jump.sprint(), "A run is enough for a hole one long: " + jump);
        assertTrue(GapJump.fly(44.79, 89, 39.70, 0.115, 0, -90, 46.5, 39.5, false, jump.letGo(), 0.1, NONE, NONE).lands());
    }

    @Test void offTheLineAndDriftingItTouches303sLavafallWhateverItDoes() {
        // Lavasidea, t 25: x 97.36, z -79.75, going -0.099, -0.077, just turning north.
        var flight = GapJump.fly(97.36, 68, -79.75, -0.099, -0.077, 140, 97.5, -82.5, true, GapJump.HELD, 0.1, FALL, NONE);
        assertEquals(GapJump.Answer.HARMED, flight.answer(), flight.toString());
        assertTrue(flight.ticks() <= 4, "Within its first ticks, as traced: " + flight);
        assertNull(GapJump.choose(97.36, 68, -79.75, -0.099, -0.077, 140, 97.5, -82.5, true, 0.1, FALL, NONE));
    }

    @Test void linedUpOnTheMiddleItClearsThatLavafall() {
        assertEquals(true, GapJump.choose(97.5, 68, -79.75, 0, -0.10, 180, 97.5, -82.5, true, 0.1, FALL, NONE).sprint());
    }

    @Test void aHoleTwoLongNeedsASprintAndTheFoodForIt() {
        assertTrue(GapJump.choose(0.65, 0, 0.5, 0.1, 0, -90, 3.5, 0.5, true, 0.1, NONE, NONE).sprint());
        assertNull(GapJump.choose(0.65, 0, 0.5, 0.1, 0, -90, 3.5, 0.5, false, 0.1, NONE, NONE));
    }

    @Test void fromAStandstillInTheMiddleOfItsBlockItCanMakeBoth() {
        assertNotNull(GapJump.choose(0.5, 0, 0.5, 0, 0, -90, 2.5, 0.5, true, 0.1, NONE, NONE));
        assertNotNull(GapJump.choose(0.5, 0, 0.5, 0, 0, -90, 3.5, 0.5, true, 0.1, NONE, NONE));
    }

    @Test void whatHarmsRoundItsLandingLeavesNoJump() {
        assertNull(GapJump.choose(0.5, 0, 0.5, 0, 0, -90, 3.5, 0.5, true, 0.1, (x, y, z) -> x == 3 && y == 0 && z == 0, NONE));
    }

    /** The lead's two readings of f1b489a5, both right by vanilla's order of a tick. */
    @Test void heldUpOnlyWhereItWasBeforeItsLastMove() {
        // At rest 0.2 behind the middle of its block, a run held: 0.83 off the landing's middle as it comes down.
        var flight = GapJump.fly(0.3, 0, 0.5, 0, 0, -90, 2.5, 0.5, false, GapJump.HELD, 0.1, NONE, NONE);
        assertEquals(GapJump.Answer.SHORT, flight.answer(), flight.toString());
        assertTrue(GapJump.choose(0.3, 0, 0.5, 0, 0, -90, 2.5, 0.5, true, 0.1, NONE, NONE).sprint());
        assertNull(GapJump.choose(0.3, 0, 0.5, 0, 0, -90, 2.5, 0.5, false, 0.1, NONE, NONE));
    }

    @Test void underACeilingThreeUpItComesDownSooner() {
        GapJump.Cells ceiling = (x, y, z) -> y == 3;
        assertTrue(GapJump.fly(0.6, 0, 0.5, 0, 0, -90, 2.5, 0.5, false, GapJump.HELD, 0.1, NONE, NONE).lands());
        assertEquals(GapJump.Answer.SHORT, GapJump.fly(0.5, 0, 0.5, 0, 0, -90, 2.5, 0.5, false, GapJump.HELD, 0.1, NONE, ceiling).answer());
        int held = GapJump.fly(0.5, 0, 0.5, 0, 0, -90, 2.5, 0.5, true, GapJump.HELD, 0.1, NONE, NONE).ticks();
        assertNotNull(GapJump.choose(0.5, 0, 0.5, 0, 0, -90, 2.5, 0.5, true, 0.1, NONE, ceiling), "Open it takes " + held);
    }

    /** lq1's Lavarim on 2fc4f7e2: still turning, it drifted 0.3 off its line and came down on a block beside its landing. */
    @Test void aBlockBesideItsLandingIsNotFlownOver() {
        GapJump.Cells beside = (x, y, z) -> x == 2 && y == 0 && z == 2;
        var open = GapJump.fly(0.44, 0, 1.53, 0, 0.022, -78, 2.5, 1.5, true, 5, 0.1, NONE, NONE);
        assertTrue(open.lands(), "With nothing beside, as it reckoned: " + open);
        var flight = GapJump.fly(0.44, 0, 1.53, 0, 0.022, -78, 2.5, 1.5, true, 5, 0.1, NONE, beside);
        assertEquals(GapJump.Answer.BLOCKED, flight.answer(), flight.toString());
        assertNotNull(GapJump.choose(0.5, 0, 1.5, 0, 0, -90, 2.5, 1.5, true, 0.1, NONE, beside), "From the middle, facing it, it clears that block");
    }

    @Test void betweenWallsOnBothSidesItStillJumps() {
        GapJump.Cells walls = (x, y, z) -> z != 0 && y >= 0;
        assertNotNull(GapJump.choose(0.5, 0, 0.5, 0, 0, -90, 2.5, 0.5, true, 0.1, NONE, walls));
        assertNotNull(GapJump.choose(0.5, 0, 0.5, 0, 0, -90, 3.5, 0.5, true, 0.1, NONE, walls));
    }
}
