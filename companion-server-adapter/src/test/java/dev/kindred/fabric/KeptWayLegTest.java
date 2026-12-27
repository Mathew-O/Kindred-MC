package dev.kindred.fabric;

import dev.kindred.core.route.KeptWay;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The leg tells its kept way what became of each step, and a death makes it forget (F-35c2). */
class KeptWayLegTest {
    private final StrongholdLeg leg = new StrongholdLeg(null);

    private static PortalRunCampaign.Task task(String label) { return new PortalRunCampaign.Task("native_goto", Map.of(), label); }

    @Test
    void aRefusedWalkIsFollowedByAMadeWayAndADeathForgetsIt() {
        var kept = leg.keptWayForTest();
        assertEquals(KeptWay.Way.WALK, kept.ask(0, 90));
        leg.taskEnded(task("Walk to the portal"), false);
        assertEquals(KeptWay.Way.MAKE, kept.ask(1, 90));
        leg.taskStarted(task("Make a way to the portal: walk on"));
        leg.taskEnded(task("Make a way to the portal: walk on"), true);
        assertEquals(KeptWay.Way.MAKE, kept.ask(20, 90));
        leg.died();
        assertEquals(KeptWay.Way.WALK, kept.ask(40, 90));
    }

    /** F-25c6n24: the same walk, given out under its name for going home for food. */
    @Test
    void theWalkHomeForFoodRefusedIsFollowedByAMadeWayToo() {
        var kept = leg.keptWayForTest();
        assertEquals(KeptWay.Way.WALK, kept.ask(0, 12));
        leg.taskStarted(task(PortalRunCampaign.HOME_FOR_FOOD));
        leg.taskEnded(task(PortalRunCampaign.HOME_FOR_FOOD), false);
        assertEquals(KeptWay.Way.MAKE, kept.ask(1, 12));
    }

    @Test
    void aPlantBrushedOffBeforeADigOfTheWayIsNoStepOfIt() {
        var kept = leg.keptWayForTest();
        kept.ask(0, 90);
        leg.taskEnded(task("Walk to the portal"), false);
        assertEquals(KeptWay.Way.MAKE, kept.ask(1, 90));
        var brush = task("Make a way to the portal: dig 1, 2, 3: brush off the tall grass at 0, 3, 3");
        for (boolean off : new boolean[] {true, false}) {
            leg.taskStarted(brush);
            assertEquals(false, kept.running());
            leg.taskEnded(brush, off);
            assertEquals(false, kept.stepDone());
            assertEquals(KeptWay.Way.MAKE, kept.ask(off ? 5 : 10, 90));
        }
    }

    @Test
    void anotherTaskSaysNothingOfIt() {
        var kept = leg.keptWayForTest();
        kept.ask(0, 90);
        leg.taskStarted(task("Walk to the portal"));
        leg.taskStarted(task("Get out of the water: to dry ground"));
        leg.taskEnded(task("Get out of the water: to dry ground"), false);
        assertEquals(KeptWay.Way.WALK, kept.ask(30, 90));
    }
}
