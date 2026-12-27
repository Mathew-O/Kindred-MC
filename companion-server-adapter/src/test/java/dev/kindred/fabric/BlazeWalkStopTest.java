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

    /** The walk home for food, and the trip's own way back with its rods, whose tasks carry the portal walk's labels. */
    static final String[] HOME = {"Back through the portal for food", "Back through the portal with rods and pearls", StrongholdLeg.TO_PORTAL,
            "Make a way to the portal: advance", "Make a way into the portal: advance", StrongholdLeg.CLIMB_TO_PORTAL + ": step up", StrongholdLeg.STEP_UP_INTO,
            PortalRunCampaign.INTO_PORTAL, PortalRunCampaign.IN_PORTAL, "Step out of the portal to cross back"};

    @Test
    void aWayHomeThroughThePortalIsNeverStoppedForAWithdraw() {
        for (String home : HOME) for (String away : new String[] {WITHDRAW, "Out of the blaze's sight: a moment", "Keep behind cover from blaze", "Take cover from blaze"}) {
            assertFalse(BlazeWalkStop.stops(true, true, away, home, false), home + " for " + away);
        }
    }

    @Test
    void onceGoingHomeAWalkTowardTheBlazeStops() {
        for (String home : HOME) {
            assertTrue(BlazeWalkStop.stops(true, true, home, WALK, false), home);
            assertTrue(BlazeWalkStop.stops(true, true, home, "Walk along the fortress for blazes", false), home);
            assertFalse(BlazeWalkStop.stops(true, false, home, WALK, false), home);
        }
    }

    @Test
    void oneStepHomeNeverStopsAnother() {
        for (String latest : HOME) for (String running : HOME) assertFalse(BlazeWalkStop.stops(true, true, latest, running, false), latest + ", " + running);
    }

    @Test
    void aWaitBehindCoverEndsOnceTheBlazeSeesIt() {
        long justEnded = 0;
        for (String wait : new String[] {"Keep behind cover from blaze", "Out of the blaze's sight: a moment"}) {
            assertTrue(BlazeWalkStop.endsWait(true, true, WITHDRAW, wait, justEnded), "the withdraw is its latest step: " + wait);
            assertTrue(BlazeWalkStop.endsWait(true, true, wait, wait, BlazeWalkStop.ASK_AGAIN), "the goal is asked anew: " + wait);
            assertFalse(BlazeWalkStop.endsWait(true, true, wait, wait, BlazeWalkStop.ASK_AGAIN - 1), "no more often than a wait's own length: " + wait);
            assertFalse(BlazeWalkStop.endsWait(true, false, WITHDRAW, wait, 1000), "out of its sight: " + wait);
            assertFalse(BlazeWalkStop.endsWait(false, true, WITHDRAW, wait, 1000), "no hurt spell: " + wait);
        }
        assertFalse(BlazeWalkStop.endsWait(true, true, WITHDRAW, "Rest behind cover from blaze", 1000), "a fed player's rest is as before");
    }

    @Test
    void onlyABackOffFromABlazeEndsForTheWithdraw() {
        assertTrue(BlazeWalkStop.endsBackOff(true, true, WITHDRAW, "Back off from blaze the way it came"));
        assertFalse(BlazeWalkStop.endsBackOff(true, true, WITHDRAW, "Back off from zombie"));
        assertFalse(BlazeWalkStop.endsBackOff(true, true, "Keep behind cover from blaze", "Back off from blaze"), "no cell to go to");
        assertFalse(BlazeWalkStop.endsBackOff(false, true, WITHDRAW, "Back off from blaze"));
    }

    @Test
    void healedToSixInTheSpellItsStepAwayGoesOnPastABlazeOutOfReach() {
        var steps = new java.util.ArrayList<>(java.util.List.of(HOME));
        steps.addAll(BlazeWalkStop.WITHDRAW_STEPS);
        steps.add("Take cover from blaze");
        steps.add("Rest behind cover from blaze");
        for (String step : steps) {
            assertTrue(BlazeWalkStop.goesOn(true, step, true, false, false), step);
            assertFalse(BlazeWalkStop.goesOn(false, step, true, false, false), "no hurt spell: " + step);
            assertFalse(BlazeWalkStop.goesOn(true, step, false, false, false), "another mob after it: " + step);
            assertFalse(BlazeWalkStop.goesOn(true, step, true, true, false), "one in reach: " + step);
            assertFalse(BlazeWalkStop.goesOn(true, step, true, false, true), "a creeper after it: " + step);
        }
        assertFalse(BlazeWalkStop.goesOn(true, WALK, true, false, false), "a walk on toward it");
        assertFalse(BlazeWalkStop.goesOn(true, null, true, false, false));
    }
}
