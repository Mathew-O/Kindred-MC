package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * F-25c6n5c: a halt keeps the crouch only after the bridge's crouch walk and only at an open edge; with no bridge, or
 * away from any edge, the halt lets go of everything as before.
 */
final class EdgeCrouchHoldTest {
    @Test
    void aBridgeStoppedAtItsOpenEdgeKeepsTheCrouch() {
        assertTrue(EdgeCrouchHold.keeps(true, true, true, true));
    }

    @Test
    void noBridgeMeansTheHaltIsAsBefore() {
        assertFalse(EdgeCrouchHold.keeps(false, true, true, true), "a walk or a fight stopped at an edge: let go as before");
    }

    @Test
    void notAtAnEdgeMeansTheHaltIsAsBefore() {
        assertFalse(EdgeCrouchHold.keeps(true, true, true, false), "a bridge stopped on the middle of a block: let go as before");
    }

    @Test
    void deadOrOffTheGroundNothingIsKept() {
        assertFalse(EdgeCrouchHold.keeps(true, false, true, true), "dead");
        assertFalse(EdgeCrouchHold.keeps(true, true, false, true), "already off the ground");
        assertTrue(EdgeCrouchHold.stillHeld(true, true));
        assertFalse(EdgeCrouchHold.stillHeld(true, false), "off the ground: let go");
        assertFalse(EdgeCrouchHold.stillHeld(false, true), "dead: let go");
    }
}
