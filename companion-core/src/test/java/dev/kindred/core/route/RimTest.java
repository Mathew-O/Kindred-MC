package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q2: below its own rim by its geometry alone. */
class RimTest {
    @Test
    void aPitOrAStairWalledOnThreeSidesUnderOpenSkyIsBelowItsRim() {
        assertTrue(Rim.belowOwnRim(true, true, 3), "a stair: two walls and its way up more than a step");
        assertTrue(Rim.belowOwnRim(true, true, 4), "a pit");
    }

    @Test
    void flatGroundIsNotEvenWithEveryWalkRefused() {
        // A walk refused from level ground (its target across water or behind a cliff) is no input here: flat ground has no
        // walled side, and no climb starts from it.
        assertFalse(Rim.belowOwnRim(true, true, 0));
        assertFalse(Rim.belowOwnRim(true, true, 2), "a trench open at both ends walks out");
    }

    @Test
    void underARoofOrInTheNetherItIsTheUndergroundRulesNotThis() {
        assertFalse(Rim.belowOwnRim(true, false, 4));
        assertFalse(Rim.belowOwnRim(false, true, 4));
    }
}
