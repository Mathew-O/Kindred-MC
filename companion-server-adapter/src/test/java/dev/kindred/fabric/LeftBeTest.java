package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6p25: a hoglin given up on, left be while neither can reach the other, for a player fit to meet it. */
class LeftBeTest {
    private static final double UNDER = 3.2 * 3.2, BEYOND = 4.5 * 4.5;

    @Test
    void notGivenUpIsNeverLeftBe() {
        assertFalse(LeftBe.leftBe(false, BEYOND, true, false, () -> true));
        assertFalse(LeftBe.leftBe(false, UNDER, true, false, () -> true));
    }

    @Test
    void beyondFourItIsLeftBeAsOnMainFitOrNot() {
        assertTrue(LeftBe.leftBe(true, BEYOND, false, false, () -> false));
    }

    @Test
    void underThePillarAFitPlayerLeavesItBe() {
        assertTrue(LeftBe.leftBe(true, UNDER, true, false, () -> true));
    }

    @Test
    void underThePillarAnUnfitPlayerTakesItUpAgainAsOnMain() {
        assertFalse(LeftBe.leftBe(true, UNDER, true, false, () -> false));
    }

    @Test
    void withinItsReachOrTheArmsItIsTakenUpAgain() {
        assertFalse(LeftBe.leftBe(true, UNDER, false, false, () -> true));
        assertFalse(LeftBe.leftBe(true, UNDER, true, true, () -> true));
    }

    @Test
    void fitIsAskedLastAndOnlyWhenItDecides() {
        assertFalse(LeftBe.leftBe(true, UNDER, false, false, () -> { throw new AssertionError("asked"); }));
        assertTrue(LeftBe.leftBe(true, BEYOND, true, false, () -> { throw new AssertionError("asked"); }));
    }

    @Test
    void fitIs14HealthArmour7IronAndNoSecondHoglin() {
        assertTrue(LeftBe.fitToMeet(14f, 7, true, 0));
        assertFalse(LeftBe.fitToMeet(13.9f, 9, true, 0));
        assertFalse(LeftBe.fitToMeet(20f, 6, true, 0));
        assertFalse(LeftBe.fitToMeet(20f, 9, false, 0));
        assertFalse(LeftBe.fitToMeet(20f, 9, true, 1));
    }
}
