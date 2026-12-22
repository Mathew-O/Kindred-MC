package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * F-25c6l5: the floor a standing player is judged on, before and after. Only a partial block over lava changes verdict;
 * a real lava floor, lava at its feet and a full block are as before.
 */
class SupportLevelTest {
    /** Old and new "on lava" for a player standing at {@code y} (its feet's cell at floor(y)). */
    private static boolean[] verdicts(double y, boolean feetLava, boolean underFeetCellLava) {
        return new boolean[] {SupportLevel.onLavaBefore(feetLava, underFeetCellLava),
                SupportLevel.onLava(feetLava, SupportLevel.supportIsFeetCell(y), underFeetCellLava)};
    }

    @Test
    void lavaAtSupportLevelIsLavaBeforeAndAfter() {
        // Feet in air at a block's top (y = 32.0), lava in the cell under: its floor is lava.
        var v = verdicts(32.0, false, true);
        assertTrue(v[0]);
        assertTrue(v[1]);
    }

    @Test
    void airOverLavaIsLavaBeforeAndAfter() {
        // Hanging over a lava cell at the edge (y = 32.0001, still a block's top): its floor is lava.
        var v = verdicts(32.0001, false, true);
        assertTrue(v[0]);
        assertTrue(v[1]);
    }

    @Test
    void soulSandOverLavaWasLavaAndIsNot() {
        // Soul sand's top is 14/16: standing on it, y = 32.875, its feet's cell is the soul sand.
        var v = verdicts(32.875, false, true);
        assertTrue(v[0], "before: lava under the soul sand read as its floor");
        assertFalse(v[1], "after: it stands on the soul sand");
        assertTrue(SupportLevel.partialStand(0.875));
    }

    @Test
    void bottomSlabOverLavaWasLavaAndIsNot() {
        var v = verdicts(32.5, false, true);
        assertTrue(v[0]);
        assertFalse(v[1]);
        assertTrue(SupportLevel.partialStand(0.5));
    }

    @Test
    void aFullBlockIsNoLavaBeforeOrAfter() {
        // On a full block (y = 33.0, its feet's cell air at 33, the block at 32): no lava under its feet's cell.
        var v = verdicts(33.0, false, false);
        assertFalse(v[0]);
        assertFalse(v[1]);
        assertFalse(SupportLevel.partialStand(1.0));
        assertFalse(SupportLevel.partialStand(0.0));
    }

    @Test
    void swimmingInLavaIsLavaBeforeAndAfter() {
        var v = verdicts(31.4, true, true);
        assertTrue(v[0]);
        assertTrue(v[1]);
    }

    @Test
    void onlyThePartialBlockCasesChange() {
        assertEquals(2, java.util.stream.Stream.of(verdicts(32.875, false, true), verdicts(32.5, false, true), verdicts(32.0, false, true),
                verdicts(33.0, false, false), verdicts(31.4, true, true)).filter(v -> v[0] != v[1]).count());
    }
}
