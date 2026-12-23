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
    private static PortalRunCampaign.Task task(String label) {
        return new PortalRunCampaign.Task("native_goto", Map.of("x", "1", "y", "2", "z", "3"), label);
    }

    @Test
    void theOnwardTaskItselfStopsWhenAPiglinIsSeenWithNoGold() {
        var walkOn = task("Make a way to the fortress: walk on");
        assertTrue(StrongholdLeg.stopsOnward(walkOn, walkOn, true));
        assertFalse(StrongholdLeg.stopsOnward(walkOn, walkOn, false), "no piglin seen, or gold worn: not stopped");
    }

    @Test
    void aRetreatHomeCoverEatingOrFightBackIsNeverStopped() {
        var walkOn = task("Make a way to the fortress: walk on");
        for (String label : List.of("Back off from piglin the way it came", "Back off from piglin", "Home: back to its portal",
                "Take cover from blaze", "Eat bread", "Fight piglin", "Get out of the water: up for air")) {
            assertFalse(StrongholdLeg.stopsOnward(task(label), walkOn, true), label);
        }
        // The same words given for another purpose are not the onward task either: it is picked by its step, not its words.
        assertFalse(StrongholdLeg.stopsOnward(task("Make a way to the fortress: walk on"), walkOn, true));
        assertFalse(StrongholdLeg.stopsOnward(walkOn, null, true), "no onward step given: nothing stopped");
        assertFalse(StrongholdLeg.stopsOnward(null, walkOn, true));
    }

    @Test
    void onlyTheOnwardTaskRunningIsKeptThroughManyReplansAndEndedTasks() {
        var leg = new StrongholdLeg(null);
        // Many plan passes while one runs: each gives a new object for the same onward step.
        var first = task("Make a way to the fortress: walk on");
        leg.givenForTest(first, true);
        leg.taskStarted(first);
        PortalRunCampaign.Task last = first;
        for (int i = 0; i < 1000; i++) {
            last = task("Make a way to the fortress: walk on");
            leg.givenForTest(last, true);
        }
        assertTrue(leg.onwardRunning(first), "the one dispatched is the one running");
        assertFalse(leg.onwardRunning(last), "a re-plan's object never dispatched is not running");
        var kept = leg.onwardKeptForTest();
        assertTrue(kept[0] == last && kept[1] == first, "two references at most: the last given and the one running");
        // It ends (finished, cancelled or stopped): nothing running onward is kept.
        leg.taskEnded(first);
        assertTrue(leg.onwardKeptForTest()[1] == null);
        assertFalse(leg.onwardRunning(first));
        // A task given for any other step, then dispatched: not onward.
        var backOff = task("Back off from piglin the way it came");
        leg.givenForTest(backOff, false);
        leg.taskStarted(backOff);
        assertTrue(leg.onwardKeptForTest()[0] == null && leg.onwardKeptForTest()[1] == null);
        assertFalse(leg.onwardRunning(backOff));
        // An onward task dispatched, then another task dispatched in its place: the first no longer running.
        var walk = task("Explore west for a fortress");
        leg.givenForTest(walk, true);
        leg.taskStarted(walk);
        assertTrue(leg.onwardRunning(walk));
        leg.taskStarted(task("Eat bread"));
        assertFalse(leg.onwardRunning(walk));
    }

    /** One method keeps both: F-25c6p1's onward task and F-25c6k5's last task, for its clock and its line. */
    @Test
    void oneTaskStartedKeepsTheOnwardTaskAndTheLegsLastTask() {
        var leg = new StrongholdLeg(null);
        var walk = task("Explore west for a fortress");
        leg.givenForTest(walk, true);
        leg.taskStarted(walk);
        assertTrue(leg.onwardRunning(walk) && leg.lastTaskForTest().equals("Explore west for a fortress"));
        var dig = new PortalRunCampaign.Task("native_break", Map.of("x", "1", "y", "2", "z", "3"), "Dig down to the portal");
        leg.taskStarted(dig);
        assertFalse(leg.onwardRunning(walk));
        assertTrue(leg.lastTaskForTest().equals("Dig down to the portal, breaking"));
        // None dispatched: nothing onward, and the last task as it was.
        leg.givenForTest(walk, true);
        leg.taskStarted(walk);
        leg.taskStarted(null);
        assertFalse(leg.onwardRunning(walk));
        assertTrue(leg.lastTaskForTest().equals("Explore west for a fortress"));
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
