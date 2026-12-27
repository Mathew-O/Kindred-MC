package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: on the fortress search the player turns back on its clock only after the watchdog has had its own
 * three tries; then, if two more spells pass in a row with nothing new seen, it turns back. Something new seen, or the
 * watchdog's count starting over on progress, puts that off.
 *
 * Technical: F-25c6v, ruling (e). {@link ClockTurn#pass} with the watchdog's attempt number and the chunks seen.
 */
class ClockTurnTest {
    /** Passes for the attempt numbers in {@code spells}, seen {@code seen[i]} at each; the attempt it turned at, or -1. */
    private static int run(ClockTurn clock, int[] spells, int[] seen) {
        for (int i = 0; i < spells.length; i++) {
            if (clock.pass(spells[i], seen[i]) != null) return spells[i];
        }
        return -1;
    }

    @Test
    void neverBeforeTheWatchdogsThirdMove() {
        var clock = new ClockTurn();
        // Nothing ever newly seen, spells 0 to 3: the watchdog's own moves, no turn.
        assertNull(clock.pass(0, 5));
        for (int spell = 1; spell <= ClockTurn.AFTER_SPELL; spell++) {
            assertNull(clock.pass(spell, 5), "spell " + spell);
            assertNull(clock.pass(spell, 5), "spell " + spell + ", a pass within it");
        }
    }

    @Test
    void turnsTwoQuietSpellsAfterTheThird() {
        var clock = new ClockTurn();
        int at = run(clock, new int[] {0, 1, 2, 3, 3, 4, 4, 5}, new int[] {5, 5, 5, 5, 5, 5, 5, 5});
        assertTrue(at == ClockTurn.AFTER_SPELL + ClockTurn.QUIET_SPELLS, "turned at spell " + at);
    }

    @Test
    void somethingNewlySeenPutsItOff() {
        var clock = new ClockTurn();
        // Spell 4 brought new chunks: spells 5 and 6 are the two quiet ones.
        int at = run(clock, new int[] {0, 1, 2, 3, 4, 5, 6}, new int[] {5, 5, 5, 5, 9, 9, 9});
        assertTrue(at == 6, "turned at spell " + at);
    }

    @Test
    void progressStartsTheCountOver() {
        var clock = new ClockTurn();
        // Progress after spell 4: the watchdog's count back to 0, and three more of its own moves before any turn.
        int at = run(clock, new int[] {0, 1, 2, 3, 4, 0, 1, 2, 3, 4, 5}, new int[] {5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5});
        assertTrue(at == 5, "turned at spell " + at + " of the second run");
    }

    @Test
    void aCountAlreadyUnderWayIsWhereItStarts() {
        var clock = new ClockTurn();
        // Its first pass finds the count at 4: that is not a spell of its own; 5 and 6 (and 7) still count from there.
        assertNull(clock.pass(4, 5));
        assertNull(clock.pass(5, 5));
        assertNull(clock.pass(6, 5));
        assertNotNull(clock.pass(7, 5));
    }

    @Test
    void resetForANewCrossing() {
        var clock = new ClockTurn();
        run(clock, new int[] {0, 1, 2, 3, 4}, new int[] {5, 5, 5, 5, 5});
        clock.reset();
        assertNull(clock.pass(0, 0));
        assertNull(clock.pass(5, 0), "a new crossing's first spell");
    }
}
