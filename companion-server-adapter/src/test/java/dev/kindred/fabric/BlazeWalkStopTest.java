package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    static final String GOTO = "native_goto", LOOK = "Explore south for animals", COVER = "Take cover from skeleton";

    @Test
    void badlyHurtAWalkEndsForTheMobItsPlanGetsAwayFrom() {
        assertEquals("skeleton", BlazeWalkStop.stopsForMob(true, true, COVER, GOTO, LOOK, false));
        assertEquals("zombie_villager", BlazeWalkStop.stopsForMob(true, true, "Back off from zombie_villager the way it came", GOTO, LOOK, false));
        assertEquals("creeper", BlazeWalkStop.stopsForMob(true, true, "Run from creeper", GOTO, "Walk to gravel at 1, 2, 3", false));
    }

    @Test
    void notWhenLessHurtOrWithNoSuchDecisionOrForABlaze() {
        assertNull(BlazeWalkStop.stopsForMob(false, true, COVER, GOTO, LOOK, false));
        for (String latest : new String[] {null, LOOK, "Fight skeleton", "Hole up: seal 1, 2, 3", "Take cover from blaze"}) assertNull(BlazeWalkStop.stopsForMob(true, true, latest, GOTO, LOOK, false), latest);
    }

    @Test
    void neverAMealABlockADefenceAClimbsStepOrAStepHome() {
        for (String skill : new String[] {"native_eat", "native_break", "native_place", "native_stair", "native_pillar", "native_bridge", "native_wait"}) {
            assertNull(BlazeWalkStop.stopsForMob(true, true, COVER, skill, LOOK, false), skill);
        }
        assertNull(BlazeWalkStop.stopsForMob(true, true, COVER, GOTO, "Back off from skeleton", true));
        assertNull(BlazeWalkStop.stopsForMob(true, true, COVER, GOTO, "Climb toward the surface for food: step up", false));
        for (String home : HOME) assertNull(BlazeWalkStop.stopsForMob(true, true, COVER, GOTO, home, false), home);
    }

    @Test
    void theWalkToThePortalEndsInTheOverworldAloneAndNoOtherStepHome() {
        assertNull(BlazeWalkStop.stopsForMob(true, true, COVER, GOTO, StrongholdLeg.TO_PORTAL, false), "in the Nether it is the way home");
        assertEquals("skeleton", BlazeWalkStop.stopsForMob(true, false, COVER, GOTO, StrongholdLeg.TO_PORTAL, false), "in the Overworld it is work");
        for (String home : HOME) if (!home.equals(StrongholdLeg.TO_PORTAL)) assertNull(BlazeWalkStop.stopsForMob(true, false, COVER, GOTO, home, false), home);
    }

    @Test
    void oneStepHomeNeverStopsAnother() {
        for (String latest : HOME) for (String running : HOME) assertFalse(BlazeWalkStop.stops(true, true, latest, running, false), latest + ", " + running);
    }
}
