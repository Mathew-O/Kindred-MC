package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** E-07e2: the step off an edge against a hoglin, its toss counted in full ({@link NativeFightAction#pickStep}). */
class NativeFightStepTest {
    private static final double TOSS = NativeFightAction.HOGLIN_TOSS;

    @Test
    void aStanceWithRoomForTheWholeTossIsTakenFirstInOrder() {
        assertEquals(1, NativeFightAction.pickStep(new double[]{3.0, TOSS, TOSS, 2.0}, 1.0, TOSS));
    }

    @Test
    void withNoStanceClearOfTheWholeTossItTakesTheOneWithTheMostRoomNotNone() {
        // No stall: the edge-fight fixture's trench is in reach of a full toss from every stance near it.
        assertEquals(2, NativeFightAction.pickStep(new double[]{3.0, 4.5, 5.5, 2.0}, 1.0, TOSS));
    }

    @Test
    void withNoStanceBetterThanWhereItStandsItStaysAndFights() {
        assertEquals(-1, NativeFightAction.pickStep(new double[]{3.0, 4.5, -1, 2.0}, 4.5, TOSS));
        assertEquals(-1, NativeFightAction.pickStep(new double[]{-1, -1, -1, -1}, 0.5, TOSS), "no step it can walk");
    }

    @Test
    void aHoglinsTossIsCountedAtItsMeasuredTop() {
        // F-25c6i1 measured 5.4 typically and 6.8 at most; the heavy hitters' 3.6 took a stance 3.9 off the lava for safe.
        assertEquals(7.0, TOSS);
    }
}
