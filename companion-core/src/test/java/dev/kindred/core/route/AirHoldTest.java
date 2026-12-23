package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirHoldTest {
    @Test void aJumpIsPassedOverUntilItLands() {
        var hold = new AirHold();
        assertFalse(hold.holds(100, false));
        assertTrue(hold.holds(101, true));
        assertTrue(hold.holds(112, true));
        assertFalse(hold.holds(113, false));
        assertTrue(hold.holds(114, true), "the next jump is its own");
    }

    @Test void onALadderOrInABoatItEndsAfterTwoSeconds() {
        var hold = new AirHold();
        for (int t = 0; t <= AirHold.LANDS_WITHIN; t++) assertTrue(hold.holds(200 + t, true));
        for (int t = 1; t < 2000; t++) assertFalse(hold.holds(200 + AirHold.LANDS_WITHIN + t, true), "tick " + t);
        assertFalse(hold.holds(3000 - 700, false));
        assertTrue(hold.holds(3000, true), "landed since: held again");
    }

    @Test void inWaterItIsNotInTheAir() {
        // The caller's own test is the planner's: touching water is planned from, so it comes here as "not in the air".
        var hold = new AirHold();
        for (int t = 0; t < 200; t++) assertFalse(hold.holds(t, false));
    }

    @Test void aJumpLongAfterTheLastLookIsNew() {
        var hold = new AirHold();
        assertTrue(hold.holds(10, true));
        assertTrue(hold.holds(500, true), "not looked at in between");
    }
}
