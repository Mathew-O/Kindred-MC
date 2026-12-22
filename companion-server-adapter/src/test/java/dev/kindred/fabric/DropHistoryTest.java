package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F-22c135i1, log only: a drop's cell history is kept quietly and given once, where the drop is set aside or left lying;
 * a second ask finds nothing, so the line is never said twice; other cells are untouched; it stays bounded.
 */
class DropHistoryTest {
    @Test
    void aCellsHistoryIsGivenOnceInOrderAndThenForgotten() {
        var history = new DropHistory();
        history.approach(7L, 100, "Walk to", 1);
        history.walkEnded(7L, 110, true, true, "1, 2, 3");
        history.approach(7L, 110, "Pick up", 2);
        history.walkEnded(7L, 120, false, false, "1, 3, 3");
        assertEquals("t100 approach 1 by Walk to; t110 pick-up walk ended, feet 1, 2, 3 in its cell; t110 approach 2 by Pick up; "
                + "t120 pick-up walk failed, feet 1, 3, 3 out of its cell", history.take(7L));
        assertFalse(history.has(7L), "forgotten once given");
        assertEquals("no history kept", history.take(7L), "never given twice");
    }

    @Test
    void takingOneCellLeavesTheOthersAndNothingIsGivenUnasked() {
        var history = new DropHistory();
        history.approach(1L, 5, "Pick up", 1);
        history.approach(2L, 6, "Pick up", 1);
        assertTrue(history.has(1L) && history.has(2L), "kept quietly until asked");
        history.take(1L);
        assertTrue(history.has(2L), "another cell's history is untouched");
    }

    @Test
    void itStaysBounded() {
        var history = new DropHistory();
        for (int i = 0; i < DropHistory.EVENTS + 5; i++) history.note(9L, i, "e" + i);
        String line = history.take(9L);
        assertEquals(DropHistory.EVENTS, line.split("; ").length, "the last events only");
        assertTrue(line.endsWith("e" + (DropHistory.EVENTS + 4)), "the newest kept");
        for (long key = 0; key < DropHistory.CELLS + 10; key++) history.note(key, 0, "x");
        assertFalse(history.has(0L), "the oldest cells let go past the bound");
        assertTrue(history.has(DropHistory.CELLS + 9L), "the newest cells kept");
    }
}
