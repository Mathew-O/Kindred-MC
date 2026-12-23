package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Which steps go on while the player burns (F-25c6i3e), and what still stops them. */
class AlightStepTest {
    private static final String WALK = "Withdraw out of the blaze's sight";

    @Test
    void theStepsItKeepsAreCoverTheHoldsAndTheWalkOutOfSight() {
        for (String label : new String[]{"Take cover from blaze", "Take cover from skeleton", "Keep behind cover from blaze", "Rest behind cover from blaze",
                "Out of the blaze's sight: a moment", "Out of the blaze's sight: further round from it", WALK}) assertTrue(kept(label), label);
        for (String label : new String[]{"Take cover from creeper", "Fight blaze", "Rest to heal", "Explore east for blazes", "Back off from blaze", ""}) assertFalse(kept(label), label);
        assertFalse(kept(null));
    }

    private static boolean kept(String label) {
        var step = new AlightStep();
        step.saw(100);
        return step.keeps(label, true, true, 100);
    }

    @Test
    void anythingWorseThanBurningStopsThemAll() {
        var step = new AlightStep();
        step.saw(100);
        assertFalse(step.keeps("Rest behind cover from blaze", false, true, 100), "in fire, in lava, drowning");
        assertTrue(step.keeps("Rest behind cover from blaze", true, true, 101));
        assertFalse(step.keeps("Rest behind cover from blaze", false, true, 102), "kept before in this fire, it still stops");
        assertFalse(step.keeps(WALK, false, true, 103));
    }

    @Test
    void fireOrLavaAheadStopsAStepThatWalks() {
        var step = new AlightStep();
        step.saw(100);
        assertTrue(step.keeps(WALK, true, true, 100));
        assertFalse(step.keeps(WALK, true, false, 101));
        assertFalse(step.keeps("Out of the blaze's sight: further round from it", true, false, 102), "a walk by its skill, whatever its label");
        assertTrue(step.keeps(WALK, true, true, 103), "the fire passed, it goes on");
    }

    @Test
    void aShooterNotSeenLatelyIsNoReasonButAStepOnceKeptIsKeptTillTheFireIsOut() {
        var step = new AlightStep();
        assertFalse(step.keeps("Rest behind cover from blaze", true, true, 0), "none ever seen");
        step.saw(100);
        assertFalse(step.keeps("Rest behind cover from blaze", true, true, 141), "41 ticks ago");
        assertTrue(step.keeps("Take cover from blaze", true, true, 140), "40 ticks ago");
        assertTrue(step.keeps("Rest behind cover from blaze", true, true, 199), "behind its block for the rest of the same fire");
        step.fireOut();
        assertFalse(step.keeps("Rest behind cover from blaze", true, true, 200), "the next fire is asked afresh");
        step.saw(200);
        step.died();
        assertFalse(step.keeps("Rest behind cover from blaze", true, true, 201), "forgotten at its death");
    }

    @Test
    void theWayIsAskedWhereItMoves() {
        AlightStep.Burns east = (x, y, z) -> x == 1 && y == 64 && z == 0;
        assertFalse(AlightStep.wayClear(0.5, 64, 0.5, 0.2, 0, east), "into it");
        assertTrue(AlightStep.wayClear(0.5, 64, 0.5, -0.2, 0, east), "away from it");
        assertTrue(AlightStep.wayClear(0.5, 64, 0.5, 0, 0.2, east), "past it");
        assertTrue(AlightStep.wayClear(0.5, 64, 0.5, 0, 0, east), "standing");
        assertFalse(AlightStep.wayClear(0.5, 63, 0.5, 0.2, 0, east), "at its head");
        assertTrue(AlightStep.wayClear(0.5, 66, 0.5, 0.2, 0, east), "under it");
    }

    @Test
    void eachStepIsSaidOnceAFire() {
        var step = new AlightStep();
        assertTrue(step.tell(WALK));
        assertFalse(step.tell(WALK));
        assertTrue(step.tell("Rest behind cover from blaze"));
        step.fireOut();
        assertTrue(step.tell(WALK));
    }
}
