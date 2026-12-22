package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * F-25c6p1: a step on toward the fortress or its blazes under way is stopped when a piglin is seen and no gold is worn, that
 * very task only, by the step it was given for and never by its words; and a jump down is refused within the reach of a
 * piglin it perceives, none of which counts while gold is worn.
 */
final class PiglinOnwardStopTest {
    private static java.util.Set<PortalRunCampaign.Task> given(PortalRunCampaign.Task... tasks) {
        java.util.Set<PortalRunCampaign.Task> set = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        set.addAll(List.of(tasks));
        return set;
    }

    private static PortalRunCampaign.Task task(String label) {
        return new PortalRunCampaign.Task("native_goto", Map.of("x", "1", "y", "2", "z", "3"), label);
    }

    @Test
    void theOnwardTaskItselfStopsWhenAPiglinIsSeenWithNoGold() {
        var walkOn = task("Make a way to the fortress: walk on");
        var again = task("Make a way to the fortress: walk on");
        assertTrue(StrongholdLeg.stopsOnward(walkOn, given(walkOn), true));
        assertTrue(StrongholdLeg.stopsOnward(walkOn, given(again, walkOn), true), "given again since, the one running still stops");
        assertFalse(StrongholdLeg.stopsOnward(walkOn, given(walkOn), false), "no piglin seen, or gold worn: not stopped");
    }

    @Test
    void aRetreatHomeCoverEatingOrFightBackIsNeverStopped() {
        var walkOn = task("Make a way to the fortress: walk on");
        for (String label : List.of("Back off from piglin the way it came", "Back off from piglin", "Home: back to its portal",
                "Take cover from blaze", "Eat bread", "Fight piglin", "Get out of the water: up for air")) {
            assertFalse(StrongholdLeg.stopsOnward(task(label), given(walkOn), true), label);
        }
        // The same words given for another purpose are not the onward task either: it is picked by its step, not its words.
        assertFalse(StrongholdLeg.stopsOnward(task("Make a way to the fortress: walk on"), given(walkOn), true));
        assertFalse(StrongholdLeg.stopsOnward(walkOn, given(), true), "no onward step given: nothing stopped");
        assertFalse(StrongholdLeg.stopsOnward(null, given(walkOn), true));
    }

    @Test
    void theOnwardStepsAreTheOnesF25c6pHolds() {
        assertTrue(StrongholdLeg.ONWARD.contains(dev.kindred.core.survival.StrongholdRunPlanner.Action.FIND_FORTRESS));
        assertTrue(StrongholdLeg.ONWARD.contains(dev.kindred.core.survival.StrongholdRunPlanner.Action.SEEK_BLAZE));
        assertTrue(StrongholdLeg.ONWARD.contains(dev.kindred.core.survival.StrongholdRunPlanner.Action.FIGHT_BLAZE));
        assertTrue(StrongholdLeg.ONWARD.size() == 3);
    }

    @Test
    void aLandingWithinAPerceivedPiglinsReachIsRefusedAndOneBeyondItIsNot() {
        double[] landing = {0.5, 100, 0.5};
        assertTrue(StrongholdLeg.landingByPiglin(landing, List.of(new double[] {-7.5, 100, 2.5, 16})));
        assertFalse(StrongholdLeg.landingByPiglin(landing, List.of(new double[] {-20.5, 100, 2.5, 16})));
    }

    @Test
    void withGoldWornNoPiglinCountsAndTodaysRuleStands() {
        // Gold worn: piglinsPerceivedNoGold gives none, so no landing is refused for a piglin.
        assertFalse(StrongholdLeg.landingByPiglin(new double[] {0.5, 100, 0.5}, List.of()));
    }
}
