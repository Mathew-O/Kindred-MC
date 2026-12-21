package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.SetAside;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a refused walk to a tree from under the player's own roof, or from its own stair or shaft, keeps the
 * tree for when it is up; up on the surface a refused walk gives the tree up for a while, as before.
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
        boolean covered = hold.covered(true, false, FEET.x(), FEET.y(), FEET.z());
        assertTrue(covered, "below ground");
        assertEquals(CoveredWalkHold.Outcome.HELD, hold.refused(LOG, covered, aside, 1000, FEET));
        assertFalse(aside.blocked(LOG.asLong(), 1001), "no set-aside of the log");
        assertFalse(aside.unreachable(LOG, 1001, FEET), "nor of its column");
        assertTrue(hold.held(-20, 0), "the trunk's column held");
        assertFalse(hold.held(-19, 0), "not its neighbour's");
        assertEquals(CoveredWalkHold.Outcome.HELD_AGAIN, hold.refused(new Cell(-20, 64, 0), covered, aside, 1001, FEET), "said once a column");
    }

    @Test
    void inAOneWideStairWithTheSkyOverItItIsCoveredAndAtTheTopItIsUp() {
        var hold = new CoveredWalkHold();
        // In its own one-wide stair, two below the top, the sky open over it: not below ground, but in a pit of its own.
        assertTrue(hold.covered(false, true, 0, 62, 0), "in its stair with the sky over it: covered");
        assertEquals(CoveredWalkHold.Outcome.HELD, hold.refused(LOG, true, new SetAside(), 1000, new Cell(0, 62, 0)));
        assertEquals(0, hold.pass(hold.covered(false, true, -1, 63, 0)), "still in its stair: held");
        assertTrue(hold.held(LOG.x(), LOG.z()));
        // At the top: neither below ground nor in a pit.
        boolean atTop = hold.covered(false, false, -2, 64, 0);
        assertFalse(atTop, "at the top: up");
        assertEquals(1, hold.pass(atTop), "let go on the pass up");
        assertFalse(hold.held(LOG.x(), LOG.z()));
    }

    @Test
    void theHoldClearsOnSurfacingAndTheBandCountsAsUp() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        boolean covered = hold.covered(true, false, 0, 61, 0);
        hold.refused(LOG, covered, aside, 1000, FEET);
        hold.refused(new Cell(-24, 66, 7), covered, aside, 1000, FEET);
        assertEquals(0, hold.pass(hold.covered(true, false, -1, 62, 0)), "still under its roof: held");
        assertEquals(2, hold.pass(hold.covered(false, false, -2, 64, 0)), "up: both let go");
        assertEquals(0, hold.size());
        // Just below where it last stood up (F-25c4ag's band): up, not under cover, below ground or in a pit.
        assertFalse(hold.covered(true, false, -3, 62, 0));
        assertFalse(hold.covered(false, true, -3, 61, 0));
        // Further down, or far off: under cover again.
        assertTrue(hold.covered(true, false, -3, 60, 0));
        assertTrue(hold.covered(false, true, 40, 63, 0));
    }

    @Test
    void aSurfaceRefusalStillSetsAsideAsBefore() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        var before = new SetAside();
        Cell up = new Cell(-2, 64, 0);
        boolean covered = hold.covered(false, false, up.x(), up.y(), up.z());
        assertFalse(covered);
        assertEquals(CoveredWalkHold.Outcome.SET_ASIDE, hold.refused(LOG, covered, aside, 1000, up));
        // As the campaign's avoid(pos, walk, not a pool) always did.
        before.avoid(LOG, true, false, 1000, up);
        for (long t : new long[] {1001, 3399, 3401}) {
            assertEquals(before.blocked(LOG.asLong(), t), aside.blocked(LOG.asLong(), t), "the log at " + t);
            assertEquals(before.unreachable(new Cell(-19, 70, 1), t, up), aside.unreachable(new Cell(-19, 70, 1), t, up), "its column at " + t);
        }
        assertTrue(aside.blocked(LOG.asLong(), 1001));
        assertFalse(hold.held(LOG.x(), LOG.z()));
        // The same log refused again at the surface: set aside again, longer, as before; nothing replays.
        assertEquals(CoveredWalkHold.Outcome.SET_ASIDE, hold.refused(LOG, false, aside, 5000, up));
        before.avoid(LOG, true, false, 5000, up);
        assertEquals(before.blocked(LOG.asLong(), 9000), aside.blocked(LOG.asLong(), 9000));
    }

    @Test
    void aNewSpellOrADeathLetsGoAndTheHoldIsBounded() {
        var hold = new CoveredWalkHold();
        var aside = new SetAside();
        for (int i = 0; i < CoveredWalkHold.MAX + 10; i++) hold.refused(new Cell(i, 5, 0), true, aside, 1, FEET);
        assertEquals(CoveredWalkHold.MAX, hold.size(), "bounded");
        assertFalse(hold.held(0, 0), "the oldest dropped");
        assertTrue(hold.held(CoveredWalkHold.MAX + 9, 0), "the newest kept");
        hold.clear();
        assertEquals(0, hold.size());
    }
}
