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
            assertFalse(feet.digs(t, true), "the swim's turn at " + t);
        }
        long from = 100 + FeetHeld.SWIM_TICKS;
        for (long t = from; t < from + FeetHeld.DIG_TICKS; t++) {
            feet.held(t, HERE);
            assertTrue(feet.digs(t, true), "the dig's turn at " + t);
        }
        for (long t = from + FeetHeld.DIG_TICKS; t < from + 600; t++) {
            feet.held(t, HERE);
            assertFalse(feet.digs(t, true), "once, then the swim again");
        }
    }

    @Test
    void aBodyThatMovesIsNotDugOut() {
        var feet = new FeetHeld();
        for (long t = 0; t < 200; t++) {
            feet.held(t, t / 15 % 2 == 0 ? HERE : UP);
            assertFalse(feet.digs(t, true));
        }
    }

    @Test
    void freeForAWhileTheNextSpellHasADigOfItsOwn() {
        var feet = new FeetHeld();
        for (long t = 0; t < 300; t++) {
            feet.held(t, HERE);
            feet.digs(t, true);
        }
        assertFalse(feet.digs(299, true));
        long again = 300 + FeetHeld.OVER_TICKS;
        assertFalse(feet.digs(again, true), "its feet not held");
        for (long t = again; t < again + FeetHeld.SWIM_TICKS; t++) feet.held(t, HERE);
        feet.held(again + FeetHeld.SWIM_TICKS, HERE);
        assertTrue(feet.digs(again + FeetHeld.SWIM_TICKS, true));
    }

    @Test
    void aDigItCannotBeGivenNeverHasTheTurn() {
        var feet = new FeetHeld();
        for (long t = 0; t < 400; t++) {
            feet.held(t, HERE);
            assertFalse(feet.digs(t, false), "the swim goes on at " + t);
            assertFalse(feet.turn(t));
        }
        feet.held(400, HERE);
        assertTrue(feet.digs(400, true), "and once it can be given, its turn is whole");
        for (long t = 401; t < 400 + FeetHeld.DIG_TICKS; t++) {
            feet.held(t, HERE);
            assertFalse(feet.digs(t, false), "out of its line a moment: no dig to give at " + t);
            assertTrue(feet.turn(t), "but the turn runs on");
        }
    }
}
