package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * F-25c6l5: "on lava" before (the cell under its feet's cell) and after (its supporting block), for each case: whether its
 * feet's cell is lava, the cell under its centre is lava, and the block holding it up is lava. Only the cases where it is
 * held up by something other than lava over a lava cell change: soul sand, a bottom slab, a block's edge.
 */
class SupportLevelTest {
    private static boolean[] verdicts(boolean feetLava, boolean underCentreLava, boolean supportLava) {
        return new boolean[] {SupportLevel.onLavaBefore(feetLava, underCentreLava), SupportLevel.onLava(feetLava, supportLava)};
    }

    @Test
    void lavaAtSupportLevelIsLavaBeforeAndAfter() {
        // Nothing holds it up but the lava's surface (in the air over it, landing): the support read falls back to under its centre.
        var v = verdicts(false, true, true);
        assertTrue(v[0]);
        assertTrue(v[1]);
    }

    @Test
    void airOverLavaIsLavaBeforeAndAfter() {
        var v = verdicts(false, true, true);
        assertTrue(v[0] && v[1]);
    }

    @Test
    void soulSandOverLavaWasLavaAndIsNot() {
        // Its supporting block is the soul sand, its feet's own cell (top 14/16); under that, lava.
        var v = verdicts(false, true, false);
        assertTrue(v[0], "before: lava under the soul sand read as its floor");
        assertFalse(v[1], "after: it stands on the soul sand");
        assertTrue(SupportLevel.partialStand(0.875));
    }

    @Test
    void bottomSlabOverLavaWasLavaAndIsNot() {
        var v = verdicts(false, true, false);
        assertTrue(v[0]);
        assertFalse(v[1]);
        assertTrue(SupportLevel.partialStand(0.5));
    }

    @Test
    void aBlocksEdgeWithItsCentreOverLavaWasLavaAndIsNot() {
        // Held up by the block whose edge its box is on; lava under its centre.
        var v = verdicts(false, true, false);
        assertTrue(v[0]);
        assertFalse(v[1]);
    }

    @Test
    void aFullBlockIsNoLavaBeforeOrAfter() {
        var v = verdicts(false, false, false);
        assertFalse(v[0]);
        assertFalse(v[1]);
        assertFalse(SupportLevel.partialStand(1.0));
        assertFalse(SupportLevel.partialStand(0.0));
    }

    @Test
    void swimmingInLavaIsLavaBeforeAndAfter() {
        var v = verdicts(true, true, true);
        assertTrue(v[0]);
        assertTrue(v[1]);
    }

    @Test
    void onlyTheHeldUpOverLavaCasesChange() {
        assertEquals(1, java.util.stream.Stream.of(verdicts(false, true, true), verdicts(false, true, false), verdicts(false, false, false),
                verdicts(true, true, true)).filter(v -> v[0] != v[1]).count());
    }

    @Test
    void magmaOrCactusHeldUpOnIsAHazard() {
        assertTrue(SupportLevel.onHazard(true, false));
        assertTrue(SupportLevel.onHazard(false, true));
        assertFalse(SupportLevel.onHazard(false, false));
    }

    /** F-25c6n11a: on soul sand (0.875), mud and a path the cell it stands in is the one over the block; on a slab it is the slab's own. */
    @Test
    void theCellItStandsInIsOverSoulSandAndInASlabs() {
        org.junit.jupiter.api.Assertions.assertEquals(34, (int) Math.floor(SupportLevel.standsAt(33.875, true)));
        org.junit.jupiter.api.Assertions.assertEquals(34, (int) Math.floor(SupportLevel.standsAt(33.9375, true)));
        org.junit.jupiter.api.Assertions.assertEquals(34, (int) Math.floor(SupportLevel.standsAt(34.0, true)));
        org.junit.jupiter.api.Assertions.assertEquals(33, (int) Math.floor(SupportLevel.standsAt(33.5, true)));
        // Afloat or in the air, the player's own block, as before.
        org.junit.jupiter.api.Assertions.assertEquals(62, (int) Math.floor(SupportLevel.standsAt(62.85, false)));
        org.junit.jupiter.api.Assertions.assertEquals(34, (int) Math.floor(SupportLevel.standsAt(34.95, false)));
    }
}
