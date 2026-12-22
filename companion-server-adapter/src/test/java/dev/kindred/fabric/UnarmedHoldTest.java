package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the new rule for a player held to fight with no weapon never touches an armed player, nor one with a
 * mob already on it, and gives each way out once per hold.
 *
 * Technical: F-25c4ee (a). Armed, or with a mob on foot in reach, {@link UnarmedHold#applies} is false whatever else holds,
 * so `defend` and the hole-up take the hold's own path unchanged (the armed path byte-identical).
 */
class UnarmedHoldTest {
    @Test
    void neverArmedNeverWithAMobInReachNeverUnheld() {
        for (boolean held : new boolean[] {false, true}) for (boolean inReach : new boolean[] {false, true}) {
            assertFalse(UnarmedHold.applies(held, true, inReach), "armed, held " + held + ", in reach " + inReach);
        }
        assertFalse(UnarmedHold.applies(true, false, true));
        assertFalse(UnarmedHold.applies(false, false, false));
        assertTrue(UnarmedHold.applies(true, false, false));
    }

    @Test
    void eachStepOnceAHoldAndAgainInTheNext() {
        var hold = new UnarmedHold();
        assertTrue(hold.first(100, 300, "Back off from spider"));
        assertFalse(hold.first(101, 300, "Back off from spider"));
        assertTrue(hold.first(102, 300, "Take cover from spider"));
        assertTrue(hold.first(103, 300, "Hole up: back into the passage"));
        assertFalse(hold.first(104, 300, "Take cover from spider"));
        // A new hold, begun after the last ran out: its ways are new again.
        assertTrue(hold.first(320, 520, "Back off from spider"));
        assertFalse(hold.first(321, 520, "Back off from spider"));
    }

    @Test
    void aHoldExtendedWhileItRunsIsTheSameHold() {
        var hold = new UnarmedHold();
        assertTrue(hold.first(100, 300, "Back off from zombie"));
        // Extended at 150 (A1 with the zombie back in reach, or a refused back-off): no way given again.
        assertFalse(hold.first(151, 350, "Back off from zombie"));
        assertFalse(hold.first(340, 350, "Back off from zombie"));
        // It runs out at 350; one begun after is new.
        assertTrue(hold.first(360, 560, "Back off from zombie"));
    }
}
