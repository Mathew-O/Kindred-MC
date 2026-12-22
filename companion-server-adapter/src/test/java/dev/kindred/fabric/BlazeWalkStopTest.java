package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the stop for a blaze withdraw ends a walk under way, and nothing else: never a defence, never the
 * withdraw itself, and not outside a hurt spell or with no blaze in sight.
 *
 * Technical: F-25c6i3f3 (A), the lead's three unit cases, and the one it exists for.
 */
class BlazeWalkStopTest {
    static final String WITHDRAW = "Withdraw out of the blaze's sight", WALK = "Explore east for blazes";

    @Test
    void aWalkUnderWayStopsForTheWithdraw() {
        assertTrue(BlazeWalkStop.stops(true, true, WITHDRAW, WALK, false));
        assertTrue(BlazeWalkStop.stops(true, true, "Keep behind cover from blaze", "Walk along the fortress for blazes", false));
        assertTrue(BlazeWalkStop.stops(true, true, "Take cover from blaze", "Make a way east", false));
    }

    @Test
    void aDefenceStepIsNeverStopped() {
        for (String defence : new String[] {"Fight zombie", "Back off from blaze the way it came", "Take cover from skeleton", "Hole up: seal 1, 2, 3"}) {
            assertFalse(BlazeWalkStop.stops(true, true, WITHDRAW, defence, true), defence);
        }
    }

    @Test
    void outsideTheHurtSpellOrWithNoBlazeInSightNothingChanges() {
        assertFalse(BlazeWalkStop.stops(false, true, WITHDRAW, WALK, false));
        assertFalse(BlazeWalkStop.stops(true, false, WITHDRAW, WALK, false));
        assertFalse(BlazeWalkStop.stops(true, true, WALK, WALK, false));
        assertFalse(BlazeWalkStop.stops(true, true, null, WALK, false));
    }

    @Test
    void theRunningWithdrawIsNeverStoppedByItsOwnRule() {
        for (String step : BlazeWalkStop.WITHDRAW_STEPS) {
            assertFalse(BlazeWalkStop.stops(true, true, WITHDRAW, step, false), step);
            assertFalse(BlazeWalkStop.stops(true, true, step, step, false), step);
        }
        assertFalse(BlazeWalkStop.stops(true, true, WITHDRAW, "Take cover from blaze", false));
    }
}
