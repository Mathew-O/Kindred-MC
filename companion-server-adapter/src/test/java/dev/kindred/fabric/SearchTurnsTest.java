package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a way the fortress search has just given up is not turned to again until the player has moved well
 * away, and turning alone never restarts its patience; only moving along the new way does.
 *
 * Technical: F-25c6v. {@link SearchTurns}, no world.
 */
class SearchTurnsTest {
    private static final int EAST = 3, NORTH = 2;

    @Test
    void aWayGivenUpIsBarredNearHereAndForgottenFartherOff() {
        var turns = new SearchTurns();
        turns.giveUp(EAST, 0, 0);
        assertTrue(turns.barred(EAST, 0, 0));
        assertTrue(turns.barred(EAST, 0, 24), "24 off is still near");
        assertFalse(turns.barred(NORTH, 0, 0), "only the way given up");
        assertFalse(turns.barred(EAST, 0, 25), "25 off: moved on");
        assertFalse(turns.barred(EAST, 0, 0), "forgotten, not only out of reach");
    }

    @Test
    void aTurnAloneNeverStartsTheClocksOver() {
        var turns = new SearchTurns();
        for (int i = 0; i < 100; i++) {
            turns.turned();
            assertFalse(turns.headway(0));
            assertFalse(turns.headway(3.9), "short of moving along it");
        }
        assertTrue(turns.headway(4), "moved along the new way");
    }

    @Test
    void withNoTurnPendingAnyHeadwayCounts() {
        var turns = new SearchTurns();
        assertTrue(turns.headway(1.1));
        turns.turned();
        turns.settled();
        assertTrue(turns.headway(1.1));
    }

    @Test
    void aNewCrossingForgetsBoth() {
        var turns = new SearchTurns();
        turns.giveUp(EAST, 0, 0);
        turns.turned();
        turns.clear();
        assertFalse(turns.barred(EAST, 0, 0));
        assertTrue(turns.headway(1.1));
    }
}
