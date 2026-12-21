package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.SetAside;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a refused walk to a tree from under the player's own roof keeps the tree for when it is up; up on the
 * surface a refused walk gives the tree up for a while, as before.
 *
 * Technical: F-25c4cr3. {@link CoveredWalkHold} against the core's {@link SetAside}, as the campaign's refusal uses it.
 */
class CoveredWalkHoldTest {
    private static final Cell LOG = new Cell(-20, 66, 0);
    private static final Cell FEET = new Cell(0, 61, 0);

    @Test
    void aRefusalUnderCoverSetsNothingAsideAndHoldsTheTreesColumn() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        hold.pass(true, FEET.x(), FEET.y(), FEET.z());
        assertTrue(hold.covered());
        assertEquals(CoveredWalkHold.Outcome.HELD, hold.refused(LOG, aside, 1000, FEET));
        assertFalse(aside.blocked(LOG.asLong(), 1001), "no set-aside of the log");
        assertFalse(aside.unreachable(LOG, 1001, FEET), "nor of its column");
        assertTrue(hold.held(LOG.x(), LOG.z()), "held");
        assertTrue(hold.held(LOG.x(), LOG.z()) && hold.held(-20, 0), "the whole trunk's column");
        assertFalse(hold.held(-19, 0), "not its neighbour's");
        assertEquals(CoveredWalkHold.Outcome.HELD_AGAIN, hold.refused(new Cell(-20, 64, 0), aside, 1001, FEET), "said once a column");
    }

    @Test
    void theHoldClearsOnSurfacingAndTheTreeIsAskedForAgain() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        hold.pass(true, 0, 61, 0);
        hold.refused(LOG, aside, 1000, FEET);
        hold.refused(new Cell(-24, 66, 7), aside, 1000, FEET);
        // Still climbing, still under cover: held.
        assertEquals(0, hold.pass(true, -1, 62, 0));
        assertTrue(hold.held(LOG.x(), LOG.z()));
        // Up: both let go.
        assertEquals(2, hold.pass(false, -2, 64, 0));
        assertFalse(hold.held(LOG.x(), LOG.z()));
        assertEquals(0, hold.size());
        // Just below where it had the sky (F-25c4ag's band): up, not under cover.
        hold.pass(true, -3, 62, 0);
        assertFalse(hold.covered());
    }

    @Test
    void aSurfaceRefusalStillSetsAsideAsBefore() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        var before = new SetAside();
        Cell up = new Cell(-2, 64, 0);
        hold.pass(false, up.x(), up.y(), up.z());
        assertEquals(CoveredWalkHold.Outcome.SET_ASIDE, hold.refused(LOG, aside, 1000, up));
        // As the campaign's avoid(pos, walk, not a pool) always did.
        before.avoid(LOG, true, false, 1000, up);
        for (long t : new long[] {1001, 3399, 3401}) {
            assertEquals(before.blocked(LOG.asLong(), t), aside.blocked(LOG.asLong(), t), "the log at " + t);
            assertEquals(before.unreachable(new Cell(-19, 70, 1), t, up), aside.unreachable(new Cell(-19, 70, 1), t, up), "its column at " + t);
        }
        assertTrue(aside.blocked(LOG.asLong(), 1001));
        assertFalse(hold.held(LOG.x(), LOG.z()));
        // The same log refused again at the surface: set aside again, longer, as before; nothing replays.
        assertEquals(CoveredWalkHold.Outcome.SET_ASIDE, hold.refused(LOG, aside, 5000, up));
        before.avoid(LOG, true, false, 5000, up);
        assertEquals(before.blocked(LOG.asLong(), 9000), aside.blocked(LOG.asLong(), 9000));
    }

    @Test
    void aNewSpellOrADeathLetsGoAndTheHoldIsBounded() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        hold.pass(true, 0, 0, 0);
        for (int i = 0; i < CoveredWalkHold.MAX + 10; i++) hold.refused(new Cell(i, 5, 0), aside, 1, FEET);
        assertEquals(CoveredWalkHold.MAX, hold.size(), "bounded");
        assertFalse(hold.held(0, 0), "the oldest dropped");
        assertTrue(hold.held(CoveredWalkHold.MAX + 9, 0), "the newest kept");
        hold.clear();
        assertEquals(0, hold.size());
    }
}
