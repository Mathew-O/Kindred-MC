package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6k35: how far a player goes from its own dig in a fight below ground, and when it goes back into it. */
class FightsFromDigTest {
    @Test
    void twoBlocksFromItsDigAndNoFurther() {
        assertFalse(FightsFromDig.keeps(1.2, 1.9, false));
        assertTrue(FightsFromDig.keeps(1.9, 2.1, false));
        assertFalse(FightsFromDig.keeps(3.4, 3.1, false), "further out already, and the step is a way back");
        assertTrue(FightsFromDig.keeps(3.1, 3.4, false));
        assertTrue(FightsFromDig.keeps(0, 0.5, true), "nor down a drop, however near");
    }

    @Test
    void twoInReachItStepsBackIntoItsOwnCellOnceABlow() {
        assertTrue(FightsFromDig.stepsIn(2, 1, false, true));
        assertFalse(FightsFromDig.stepsIn(1, 1, false, true), "one is fought at the mouth");
        assertFalse(FightsFromDig.stepsIn(4, 0.3, false, true), "in it already");
        assertFalse(FightsFromDig.stepsIn(4, 2.4, false, true), "farther out it goes back by its own way first");
        assertFalse(FightsFromDig.stepsIn(4, 1, true, true), "one of them in it, or behind it");
        assertFalse(FightsFromDig.stepsIn(4, 1, false, false), "not twice without a blow between");
    }

    @Test
    void looksAboutOnceASecondOnWhateverTickItIsAsked() {
        int looks = 0;
        long last = Long.MIN_VALUE / 2;
        for (long tick = 1005; tick < 1205; tick += 10) if (FightsFromDig.looksAgain(last, tick)) { last = tick; looks++; } // Asked at 5 and 15 past, never at a twentieth.
        assertEquals(10, looks);
    }

    @Test
    void backByAFewStepsOfItsOwnWithNothingInBetween() {
        assertTrue(FightsFromDig.goesBack(4, 3.8, 6, false));
        assertFalse(FightsFromDig.goesBack(6, 5.5, 6, false), "too far back");
        assertFalse(FightsFromDig.goesBack(1, 1, 6, false), "near enough as it is");
        assertFalse(FightsFromDig.goesBack(4, 3.8, 2.4, false), "one on it is fought where it stands");
        assertFalse(FightsFromDig.goesBack(4, 3.8, 6, true), "one of them nearer to the dig than it is");
        assertFalse(FightsFromDig.goesBack(0, 3, 6, false), "no way back that it knows");
    }

    @Test
    void oneWayBackInAtATime() {
        assertTrue(FightsFromDig.goesBackIn(1201, false, false), "none for long");
        assertTrue(FightsFromDig.goesBackIn(40, true, false), "still on its way");
        assertFalse(FightsFromDig.goesBackIn(40, true, true), "it has been there, and came out again");
        assertFalse(FightsFromDig.goesBackIn(40, false, false), "another cell");
        assertFalse(FightsFromDig.goesBackIn(201, true, false), "not got there in time");
        assertFalse(FightsFromDig.goesBackIn(1200, true, true));
    }
}
