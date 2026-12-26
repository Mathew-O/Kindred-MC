package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeetHeldTest {
    private static final Cell HERE = new Cell(48, 29, 38), UP = new Cell(48, 30, 38);

    @Test
    void theSwimGoesFirstAndTheDigOnceItGetsNowhere() {
        var feet = new FeetHeld();
        for (long t = 100; t < 100 + FeetHeld.SWIM_TICKS; t++) {
            feet.held(t, HERE);
            assertFalse(feet.digs(t), "the swim's turn at " + t);
        }
        long from = 100 + FeetHeld.SWIM_TICKS;
        for (long t = from; t < from + FeetHeld.DIG_TICKS; t++) {
            feet.held(t, HERE);
            assertTrue(feet.digs(t), "the dig's turn at " + t);
        }
        for (long t = from + FeetHeld.DIG_TICKS; t < from + 600; t++) {
            feet.held(t, HERE);
            assertFalse(feet.digs(t), "once, then the swim again");
        }
    }

    @Test
    void aBodyThatMovesIsNotDugOut() {
        var feet = new FeetHeld();
        for (long t = 0; t < 200; t++) {
            feet.held(t, t / 15 % 2 == 0 ? HERE : UP);
            assertFalse(feet.digs(t));
        }
    }

    @Test
    void freeForAWhileTheNextSpellHasADigOfItsOwn() {
        var feet = new FeetHeld();
        for (long t = 0; t < 300; t++) {
            feet.held(t, HERE);
            feet.digs(t);
        }
        assertFalse(feet.digs(299));
        long again = 300 + FeetHeld.OVER_TICKS;
        assertFalse(feet.digs(again), "its feet not held");
        for (long t = again; t < again + FeetHeld.SWIM_TICKS; t++) feet.held(t, HERE);
        feet.held(again + FeetHeld.SWIM_TICKS, HERE);
        assertTrue(feet.digs(again + FeetHeld.SWIM_TICKS));
    }
}
