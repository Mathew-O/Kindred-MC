package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalkTriesTest {
    @Test void aRefusedWalkCountsOnce() {
        var tries = new WalkTries(1);
        for (int refused = 1; refused <= 3; refused++) {
            tries.setOut(20);
            assertFalse(tries.over(3), "setting out for the " + refused + ".");
            tries.missed();
            assertTrue(refused == 3 == tries.over(3), "refused " + refused);
        }
    }

    @Test void oneThatEndsWhereItBeganCountsAsTheNextSetsOut() {
        var tries = new WalkTries(1);
        for (int walk = 0; walk < 4; walk++) tries.setOut(20);
        assertTrue(tries.over(3));
    }

    @Test void headwayBeginsTheCountAfresh() {
        var tries = new WalkTries(1);
        tries.setOut(20);
        tries.missed();
        tries.setOut(20);
        tries.missed();
        tries.setOut(18);
        assertFalse(tries.over(1));
        tries.missed();
        assertFalse(tries.over(2));
    }
}
