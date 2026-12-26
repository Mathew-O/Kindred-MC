package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a held player gains by what it wanted, by higher ground, and by getting nearer or somewhere new; not by doing the same again.
 *
 * Technical: F-25c4ea1, {@link HoldGains} on scripted passes.
 */
class HoldGainsTest {
    private static final int[] NONE = {0, 0};

    private static HoldGains begun() {
        var gains = new HoldGains();
        assertNull(gains.gained(NONE, 0, 64, 0, true, null));
        return gains;
    }

    @Test
    void somethingItWantedCountsOnceForEachNewMost() {
        var gains = begun();
        assertEquals("something it wanted", gains.gained(new int[] {0, 4}, 0, 64, 0, true, null));
        assertNull(gains.gained(new int[] {0, 4}, 0, 64, 0, true, null));
        // Spent and got again is no gain; more than ever is.
        assertNull(gains.gained(NONE, 0, 64, 0, true, null));
        assertNull(gains.gained(new int[] {0, 4}, 0, 64, 0, true, null));
        assertNotNull(gains.gained(new int[] {0, 5}, 0, 64, 0, true, null));
    }

    @Test
    void onlyANewHighestPointCountsNotTheSameStepsUpAndDown() {
        var gains = begun();
        assertEquals("higher than before", gains.gained(NONE, 1, 65, 0, true, null));
        for (int i = 0; i < 20; i++) {
            assertNull(gains.gained(NONE, 0, 64, 0, true, null));
            assertNull(gains.gained(NONE, 1, 65, 0, true, null));
        }
        assertNotNull(gains.gained(NONE, 2, 66, 0, true, null));
    }

    /** Shut in, a hop at its wall is no way up; standing on the same block is. */
    @Test
    void aHopIsNotHigherGround() {
        var gains = begun();
        assertNull(gains.gained(NONE, 0, 65, 0, false, null));
        assertNull(gains.gained(NONE, 0, 64, 0, true, null));
        assertEquals("higher than before", gains.gained(NONE, 0, 65, 0, true, null));
    }

    @Test
    void nearerToWhereItGoesThanEverCounts() {
        var gains = begun();
        int[] far = {40, 64, 0};
        assertNull(gains.gained(NONE, 0, 64, 0, true, far));
        for (int x = 1; x <= 15; x++) assertEquals("nearer to where it goes", gains.gained(NONE, x, 64, 0, true, far));
        assertNull(gains.gained(NONE, 10, 64, 0, true, far));
        assertNull(gains.gained(NONE, 15, 64, 0, true, far));
    }

    /** Shut in a room ten by ten, whatever it is sent to, in the room or far outside it, its gains run out. */
    @Test
    void shutInARoomItsGainsRunOutHoweverItsTargetsChange() {
        int[][] corners = {{0, 0}, {9, 9}, {0, 9}, {9, 0}};
        for (boolean outside : new boolean[] {false, true}) {
            var gains = begun();
            int last = -1, x = 0, z = 0;
            for (int turn = 0; turn < 400; turn++) {
                int[] corner = corners[turn % 4];
                // Outside: another place each time, 20 to 60 off, on the corner's side.
                int[] target = outside ? new int[] {corner[0] == 0 ? -20 - turn % 40 : 29 + turn % 40, 64, corner[1] == 0 ? -20 - turn % 37 : 29 + turn % 37} : new int[] {corner[0], 64, corner[1]};
                for (int step = 0; step < 10; step++) {
                    if (gains.gained(NONE, x, 64, z, true, target) != null) last = turn;
                    x += Integer.signum(corner[0] - x);
                    z += Integer.signum(corner[1] - z);
                }
            }
            assertTrue(last < 200, "outside " + outside + ": last gained on turn " + last + " of 400");
        }
    }

    @Test
    void aTargetOnGroundItHasIsNoWalk() {
        var gains = begun();
        // Starveling's sealed chamber: corner to corner and back.
        assertNull(gains.gained(NONE, 0, 64, 0, true, new int[] {7, 64, 6}));
        assertNull(gains.gained(NONE, 6, 64, 5, true, new int[] {7, 64, 6}));
        assertNull(gains.gained(NONE, 7, 64, 6, true, new int[] {0, 64, 0}));
        assertNull(gains.gained(NONE, 1, 64, 1, true, new int[] {0, 64, 0}));
        assertNull(gains.gained(NONE, 0, 64, 0, true, new int[] {15, 64, 0}));
        assertNull(gains.gained(NONE, 5, 64, 0, true, new int[] {15, 64, 0}));
        assertNull(gains.gained(NONE, 0, 64, 0, true, new int[] {3, 64, 0}));
        assertNull(gains.gained(NONE, 2, 64, 0, true, new int[] {3, 64, 0}));
    }

    @Test
    void newGroundIsSixteenFromEverywhereItStood() {
        var gains = begun();
        assertNull(gains.gained(NONE, 15, 64, 0, true, null));
        assertEquals("new ground", gains.gained(NONE, 16, 64, 0, true, null));
        assertNull(gains.gained(NONE, 0, 64, 0, true, null));
        assertNull(gains.gained(NONE, 16, 64, 0, true, null));
        assertNull(gains.gained(NONE, 8, 64, 8, true, null));
        assertNotNull(gains.gained(NONE, 32, 64, 0, true, null));
        gains.reset();
        assertNull(gains.gained(NONE, 100, 80, 0, true, null), "a new hold begins afresh");
    }
}
