package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DigOrRestTest {
    @Test void hurtHalfwayThroughItsHoleItFinishesTheHole() {
        assertTrue(DigOrRest.digsFirst(0, true, 100, 100));
        assertTrue(DigOrRest.digsFirst(0, true, 100, 100 + DigOrRest.STEP_LASTS));
    }

    @Test void withFoodItStopsToEatAsBefore() {
        assertFalse(DigOrRest.digsFirst(1, true, 100, 100));
    }

    @Test void closedInItRestsAsBefore() {
        assertFalse(DigOrRest.digsFirst(0, false, 100, 100));
    }

    @Test void aStepGivenUpOrRefusedBringsTheRestBackAtOnce() {
        assertFalse(DigOrRest.digsFirst(0, true, DigOrRest.NO_STEP, 101));
    }

    @Test void aStepNotAskedForAgainIsGivenUpSoItNeverDoesNeither() {
        assertFalse(DigOrRest.digsFirst(0, true, 100, 101 + DigOrRest.STEP_LASTS));
    }
}
