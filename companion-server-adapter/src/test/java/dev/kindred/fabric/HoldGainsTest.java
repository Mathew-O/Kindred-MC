package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * In plain terms: a held player gains by what it wanted, by higher ground, and by getting nearer or somewhere new; not by doing the same again.
 *
 * Technical: F-25c4ea1, {@link HoldGains} on scripted passes.
 */
class HoldGainsTest {
    private static final int[] NONE = {0, 0};

    private static HoldGains begun() {
        var gains = new HoldGains();
        assertNull(gains.gained(NONE, 0, 64, 0, null));
        return gains;
    }

    @Test
    void somethingItWantedCountsOnceForEachNewMost() {
        var gains = begun();
        assertEquals("something it wanted", gains.gained(new int[] {0, 4}, 0, 64, 0, null));
        assertNull(gains.gained(new int[] {0, 4}, 0, 64, 0, null));
        // Spent and got again is no gain; more than ever is.
        assertNull(gains.gained(NONE, 0, 64, 0, null));
        assertNull(gains.gained(new int[] {0, 4}, 0, 64, 0, null));
        assertNotNull(gains.gained(new int[] {0, 5}, 0, 64, 0, null));
    }

    @Test
    void onlyANewHighestPointCountsNotTheSameStepsUpAndDown() {
        var gains = begun();
        assertEquals("higher than before", gains.gained(NONE, 1, 65, 0, null));
        for (int i = 0; i < 20; i++) {
            assertNull(gains.gained(NONE, 0, 64, 0, null));
            assertNull(gains.gained(NONE, 1, 65, 0, null));
        }
        assertNotNull(gains.gained(NONE, 2, 66, 0, null));
    }

    @Test
    void nearerToWhereItGoesCountsAndPacingDoesNot() {
        var gains = begun();
        int[] far = {25, 64, 0}, other = {-25, 64, 0};
        assertNull(gains.gained(NONE, 0, 64, 0, far));
        assertEquals("nearer to where it goes", gains.gained(NONE, 1, 64, 0, far));
        assertNotNull(gains.gained(NONE, 5, 64, 0, far));
        // To and fro between two spots: each approach once, and never again.
        assertNull(gains.gained(NONE, 5, 64, 0, other));
        for (int x = 4; x >= -5; x--) assertNotNull(gains.gained(NONE, x, 64, 0, other));
        for (int i = 0; i < 10; i++) {
            assertNull(gains.gained(NONE, 5, 64, 0, far));
            assertNull(gains.gained(NONE, -5, 64, 0, other));
        }
    }

    @Test
    void aTargetOnGroundItHasIsNoWalk() {
        var gains = begun();
        // Starveling's sealed chamber: corner to corner and back.
        assertNull(gains.gained(NONE, 0, 64, 0, new int[] {7, 64, 6}));
        assertNull(gains.gained(NONE, 6, 64, 5, new int[] {7, 64, 6}));
        assertNull(gains.gained(NONE, 7, 64, 6, new int[] {0, 64, 0}));
        assertNull(gains.gained(NONE, 1, 64, 1, new int[] {0, 64, 0}));
        assertNull(gains.gained(NONE, 0, 64, 0, new int[] {15, 64, 0}));
        assertNull(gains.gained(NONE, 5, 64, 0, new int[] {15, 64, 0}));
        assertNull(gains.gained(NONE, 0, 64, 0, new int[] {3, 64, 0}));
        assertNull(gains.gained(NONE, 2, 64, 0, new int[] {3, 64, 0}));
    }

    @Test
    void newGroundIsSixteenFromEverywhereItStood() {
        var gains = begun();
        assertNull(gains.gained(NONE, 15, 64, 0, null));
        assertEquals("new ground", gains.gained(NONE, 16, 64, 0, null));
        assertNull(gains.gained(NONE, 0, 64, 0, null));
        assertNull(gains.gained(NONE, 16, 64, 0, null));
        assertNull(gains.gained(NONE, 8, 64, 8, null));
        assertNotNull(gains.gained(NONE, 32, 64, 0, null));
        gains.reset();
        assertNull(gains.gained(NONE, 100, 80, 0, null), "a new hold begins afresh");
    }
}
