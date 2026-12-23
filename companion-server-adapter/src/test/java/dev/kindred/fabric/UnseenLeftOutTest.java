package dev.kindred.fabric;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: unseen ground the player has gone for twice and not got to is left out of its choices for six minutes, so
 * it does not shuffle for ever between two places that each seem to have some just beyond the other. Ground it was called
 * away from is never held against it, and there is always some it may go for.
 *
 * Technical: F-25c6v, {@link NetherCoverage#take} and {@link NetherCoverage#leave}. The two shuffles are the diagnosis runs'
 * own cells and unseen chunks (THICK with the turn forced, runs d3 and d5).
 */
class UnseenLeftOutTest {
    private static final double REACH = StrongholdLeg.COVER_REACH;
    private static final int[] NORTH = {0, -1}, EAST = {1, 0}, SOUTH = {0, 1}, WEST = {-1, 0};
    private final NetherCoverage coverage = new NetherCoverage();
    private long tick;

    @BeforeEach
    void start() { coverage.pass(tick = 1000); }

    private void unseen(int fx, int fz, int[]... off) { for (int[] o : off) coverage.unseenForTest(fx + o[0], fz + o[1]); }
    private int toward(int fx, int fz, int[] way) { return coverage.toward(fx, fz, way[0], way[1], REACH); }
    private void take(int fx, int fz, int[] way) { coverage.take(fx, fz, way[0], way[1], REACH); }
    private void later(long ticks) { coverage.pass(tick += ticks); }

    @Test
    void fromSideToSideOfOneArmEndsAndTheOpenArmIsNext() {
        int east = -1_075_702, west = -1_075_710, z = -1_656_828;
        unseen(west, z, new int[][] {{-58, 4}, {-90, 20}, {102, 20}, {-106, 36}, {-122, 52}, {-122, 68}, {134, 52}, {134, 68}, {-138, 84}, {150, 84},
                {-138, 116}, {22, 260}, {-10, 276}, {6, 292}});
        assertTrue(toward(east, z, WEST) > 0 && toward(west, z, EAST) > 0, "each side shows some beyond the other");
        int crossings = 0;
        while (crossings < 20 && (toward(east, z, WEST) > 0 || toward(west, z, EAST) > 0)) {
            boolean westward = toward(east, z, WEST) > 0;
            take(westward ? east : west, z, westward ? WEST : EAST);
            later(110);
            coverage.leave(true); // Against the other wall: no way on.
            later(5);
            crossings++;
        }
        assertEquals(4, crossings, "twice each way");
        // Three more behind the walls lie past its reach: each gone for twice as the nearest, then the open arm's is next.
        for (int[] off : new int[][] {{-138, 84}, {150, 84}, {-138, 116}}) for (int i = 0; i < 2; i++) {
            assertArrayEquals(new int[] {west + off[0], z + off[1]}, coverage.nearest(west, z));
            take(west, z, NORTH);
            later(110);
            coverage.leave(true);
        }
        assertArrayEquals(new int[] {west + 22, z + 260}, coverage.nearest(west, z));
    }

    @Test
    void upAndDownBetweenTwoStandsWithNoWayGivenUpEnds() {
        int x = 1_108_633, south = -878_441, north = -878_568;
        unseen(x, south, new int[][] {{63, -31}, {79, -31}, {63, -63}, {111, 1}, {111, -15}, {127, 1}, {127, 17}, {143, 33}, {15, 209}, {-1, 241}, {-17, 241}});
        assertTrue(toward(x, south, NORTH) > 0 && toward(x, north, SOUTH) > 0);
        int legs = 0;
        while (legs < 20 && (toward(x, south, NORTH) > 0 || toward(x, north, SOUTH) > 0)) {
            boolean northward = toward(x, south, NORTH) > 0;
            take(x, northward ? south : north, northward ? NORTH : SOUTH);
            later(600);
            coverage.leave(true); // Seen out from the other end, what it came for still unseen.
            legs++;
        }
        assertEquals(4, legs, "twice each way");
    }

    @Test
    void aWayLeftForSomethingElseIsNoMiss() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0});
        for (int i = 0; i < 10; i++) {
            take(0, 0, EAST);
            later(500);
            assertEquals(0, coverage.leave(false));
        }
        assertEquals(1, toward(0, 0, EAST));
    }

    @Test
    void everyWayTriedInOnePassIsOneTry() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0});
        for (int i = 0; i < 10; i++) {
            take(0, 0, EAST);
            assertEquals(0, coverage.leave(true));
            later(9);
        }
        assertEquals(1, toward(0, 0, EAST));
        later(NetherCoverage.ONE_TRY);
        take(0, 0, EAST);
        assertEquals(1, coverage.leave(true));
        assertEquals(0, toward(0, 0, EAST));
    }

    /** One pass that tries each way from one spot and finds none. */
    private void triesEveryWay(int fx, int fz) {
        for (int[] way : new int[][] {NORTH, EAST, SOUTH, WEST}) {
            take(fx, fz, way);
            coverage.leave(true);
        }
    }

    @Test
    void boxedInForFortyPassesItLeavesOutNone() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0}, new int[] {0, 40}, new int[] {0, -40});
        for (int i = 0; i < 40; i++) {
            later(20);
            triesEveryWay(0, 0);
            coverage.boxedIn();
            assertEquals(0, coverage.leftOut(), "pass " + i);
        }
        // Not one miss kept: out of the hole, its first real try at any is its first.
        later(200);
        take(0, 0, EAST);
        assertEquals(0, coverage.leave(true));
        for (int[] way : new int[][] {NORTH, EAST, SOUTH, WEST}) assertEquals(1, toward(0, 0, way));
    }

    @Test
    void theSamePassesWithOneWayOpenLeaveOutWhatItWentFor() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0}, new int[] {0, 40}, new int[] {0, -40});
        for (int i = 0; i < 40 && coverage.leftOut() < 3; i++) {
            later(20);
            for (int[] way : new int[][] {NORTH, EAST, WEST}) { // South is open: it goes that way, and the pass keeps its misses.
                take(0, 0, way);
                coverage.leave(true);
            }
        }
        assertEquals(3, coverage.leftOut());
        assertEquals(1, toward(0, 0, SOUTH));
    }

    @Test
    void boxedInTakesBackItsOwnPassOnly() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0});
        take(0, 0, EAST);
        later(200);
        assertEquals(0, coverage.leave(true), "a real try");
        later(200);
        triesEveryWay(0, 0);
        coverage.boxedIn();
        later(200);
        take(0, 0, EAST);
        assertEquals(1, coverage.leave(true), "the second real try");
    }

    @Test
    void itCountsAgainAfterTwoOfTheWatchdogsClocks() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0});
        missTwice(EAST);
        assertEquals(1, coverage.leftOut());
        later(NetherCoverage.LEFT_OUT - 1);
        assertEquals(0, toward(0, 0, EAST));
        later(1);
        assertEquals(1, toward(0, 0, EAST));
        take(0, 0, EAST);
        assertEquals(0, coverage.leave(true), "its misses start again from none");
    }

    @Test
    void withAllLeftOutTheOneMissedLongestAgoIsBackFirst() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0}, new int[] {0, 40});
        for (int[] way : new int[][] {EAST, WEST}) missTwice(way);
        assertEquals(1, toward(0, 0, SOUTH));
        missTwice(SOUTH);
        assertEquals(1, toward(0, 0, EAST), "the oldest");
        assertEquals(0, toward(0, 0, WEST));
        assertEquals(0, toward(0, 0, SOUTH));
        take(0, 0, EAST);
        later(200);
        coverage.leave(true);
        assertEquals(0, toward(0, 0, EAST), "missed again: the next oldest in its place");
        assertEquals(1, toward(0, 0, WEST));
    }

    @Test
    void seenOrACrossingAndItsMissesAreGone() {
        unseen(0, 0, new int[] {40, 0}, new int[] {-40, 0});
        missTwice(EAST);
        coverage.line(0.5, 0.5, 48.5, 0.5, 1, 0, false, false);
        assertEquals(0, coverage.leftOut());
        assertArrayEquals(new int[] {-40, 8}, coverage.nearest(0, 0));
        coverage.clear();
        assertNull(coverage.nearest(0, 0));
        unseen(0, 0, new int[] {40, 0});
        take(0, 0, EAST);
        later(200);
        assertEquals(0, coverage.leave(true), "a first miss again");
    }

    private void missTwice(int[] way) {
        for (int i = 0; i < 2; i++) {
            take(0, 0, way);
            later(200);
            coverage.leave(true);
        }
    }
}
