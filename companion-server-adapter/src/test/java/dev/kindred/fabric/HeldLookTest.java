package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: held at its portal for food at the top of its stair, a look for animals whose way dips down the stair
 * and comes back up somewhere is not taken; the same look is fine when it is not held, judged by where it ends as before.
 *
 * Technical: F-25c6j4. {@link CrossingHold#lookBelow} with an anchor three below the hold's top.
 */
class HeldLookTest {
    private static final int TOP = -47, ANCHOR = TOP - 3;

    @Test
    void aPathThatDipsBelowTheBandAndRisesBackIsRefusedInTheHoldAndAllowedOutsideIt() {
        int end = TOP, lowest = TOP - 5;
        assertTrue(CrossingHold.lookBelow(end, lowest, ANCHOR, true));
        assertFalse(CrossingHold.lookBelow(end, lowest, ANCHOR, false));
    }

    @Test
    void aPathThatEndsBelowIsRefusedEitherWay() {
        assertTrue(CrossingHold.lookBelow(ANCHOR - 1, ANCHOR - 1, ANCHOR, true));
        assertTrue(CrossingHold.lookBelow(ANCHOR - 1, ANCHOR - 1, ANCHOR, false));
    }

    @Test
    void aPathThatStaysWithinTheBandIsAllowedEitherWay() {
        assertFalse(CrossingHold.lookBelow(TOP, ANCHOR, ANCHOR, true));
        assertFalse(CrossingHold.lookBelow(TOP, ANCHOR, ANCHOR, false));
    }
}
