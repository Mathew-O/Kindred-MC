package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4ed: the step to the middle of its cell only for a wall beside it in deep water. */
class WallEscapeTest {
    @Test
    void aWallBesideItInDeepWaterIsSteppedOutOf() {
        assertTrue(WallEscape.stepToMiddle(true, false, false));
    }

    @Test
    void aWallInItsOwnCellStillTakesTheBreak() {
        assertFalse(WallEscape.stepToMiddle(true, true, false), "in deep water");
        assertFalse(WallEscape.stepToMiddle(false, true, false), "out of the water");
    }

    @Test
    void outOfTheWaterOrUnderAFallingColumnNothingChanges() {
        assertFalse(WallEscape.stepToMiddle(false, false, false), "out of the water: the break");
        assertFalse(WallEscape.stepToMiddle(true, false, true), "a falling column: its own way out");
    }
}
