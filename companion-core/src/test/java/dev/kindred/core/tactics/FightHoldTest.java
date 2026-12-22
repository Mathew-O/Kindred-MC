package dev.kindred.core.tactics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4dh12: a refused back-off with a mob on foot in reach holds the player to the fight, on F-25c4dh7's terms. */
class FightHoldTest {
    private static final long NONE = Long.MIN_VALUE;
    /** The refused back-off's own window (PortalRunCampaign's backOffFailedUntil, tick + 100). */
    private static final long REFUSAL_WINDOW = 100;

    @Test
    void aRefusalWithNothingOnFootInReachSetsNoHold() {
        long t = 1_000;
        assertEquals(NONE, FightHold.afterRefusal(NONE, t, false));
        assertFalse(FightHold.holdsOnRefusal(NONE, t, false));
        // With no hold, nothing is held: cover and the pinched hold are reached as before, however close a hunter is.
        long until = FightHold.afterRefusal(NONE, t, false);
        assertFalse(FightHold.held(t, until, false, true));
        assertFalse(FightHold.held(t + 1, until, true, true));
    }

    @Test
    void aRefusalWithAMobInReachHoldsTheFightForItsWholeLength() {
        long t = 1_000;
        long until = FightHold.afterRefusal(NONE, t, true);
        assertEquals(t + FightHold.HOLD, until);
        assertTrue(FightHold.holdsOnRefusal(NONE, t, true));
        for (long now = t; now < t + FightHold.HOLD; now++) {
            // In reach (under 3.0), and knocked or jumped to 3.0 to 4.0 (out of reach, within four): held either way.
            assertTrue(FightHold.held(now, until, true, true), "in reach at " + now);
            assertTrue(FightHold.held(now, until, false, true), "3.0 to 4.0 off at " + now);
        }
        // Past the refusal's own window, when a back-off reads as available again: still held.
        assertTrue(FightHold.held(t + REFUSAL_WINDOW, until, false, true));
        assertTrue(FightHold.held(t + REFUSAL_WINDOW + 50, until, true, true));
    }

    @Test
    void theGiveAndTheBreakOffReadTheSamePredicate() {
        // defend() fights when held; stopFor breaks a fight off only when not held: for every case they agree.
        long t = 500, until = FightHold.afterRefusal(NONE, t, true);
        for (long now = t - 10; now < t + FightHold.HOLD + 10; now += 7) {
            for (boolean inReach : new boolean[] {false, true}) {
                for (boolean within : new boolean[] {false, true}) {
                    boolean given = FightHold.held(now, until, inReach, within);
                    boolean keptOn = FightHold.held(now, until, inReach, within);
                    assertEquals(given, keptOn);
                }
            }
        }
    }

    @Test
    void theHoldEndsOnTheGainlessBackOffsTerms() {
        long t = 2_000, until = FightHold.afterRefusal(NONE, t, true);
        // At its end.
        assertFalse(FightHold.held(t + FightHold.HOLD, until, true, true));
        // Or with no mob on foot in reach or within four.
        assertFalse(FightHold.held(t + 10, until, false, false));
        // A later refusal with one in reach extends it; one with none leaves it.
        assertEquals(t + 150 + FightHold.HOLD, FightHold.afterRefusal(until, t + 150, true));
        assertEquals(until, FightHold.afterRefusal(until, t + 150, false));
        // An earlier, longer hold is not shortened.
        assertEquals(until, FightHold.afterRefusal(until, t - 100, true));
    }

    @Test
    void heldTheUnarmedBranchGivesNoBackOffAndUnheldItDoesAsBefore() {
        long t = 3_000, until = FightHold.afterRefusal(NONE, t, true);
        // Within the hold, past the refusal's own window (Sealed's run 3 on bffecd82): no back-off from the mob it is held to.
        boolean held = FightHold.held(t + REFUSAL_WINDOW + 5, until, false, true);
        assertTrue(held);
        assertFalse(FightHold.unarmedBacksOff(held, false));
        // No hold: as today, a back-off unless something has closed right in.
        assertTrue(FightHold.unarmedBacksOff(false, false));
        assertFalse(FightHold.unarmedBacksOff(false, true));
        // The hold over: as today again.
        assertTrue(FightHold.unarmedBacksOff(FightHold.held(until, until, false, true), false));
    }
}
