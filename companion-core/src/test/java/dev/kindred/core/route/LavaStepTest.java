package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the step away from lava goes to the ground with most room, round the mob, and is not taken where it gains
 * nothing.
 *
 * Technical: E-07e4, {@link LavaStep#away} on a stone floor from x {@code west} to 12, z -8 to 8, lava at the cells west of it, and
 * east of {@code east} where given.
 */
class LavaStepTest {
    private static final double ENOUGH = KnockbackGuard.HEAVY_STANDING, CLEAR = 1.0;

    private static Navigator floor(int west, Integer east) {
        var box = new RoutePlannerTest.Box();
        for (int x = -8; x <= 20; x++) for (int z = -8; z <= 8; z++) {
            box.set(x, -1, z, x < west || east != null && x > east ? RoutePlannerTest.Block.LAVA : RoutePlannerTest.Block.STONE);
        }
        return new Navigator(box);
    }

    @Test
    void fromTheLavasEdgeItGoesRoundTheMobToRoom() {
        // As the hoglin's stage: half a block from the lava, the mob 1.8 off in front.
        var spot = LavaStep.away(floor(0, null), 0.5, 0, 0.5, 2.3, 0.5, CLEAR, ENOUGH).orElseThrow();
        assertTrue(spot.room() >= 4, "room " + spot.room());
        double length = Math.hypot(spot.x() - 0.5, spot.z() - 0.5);
        double across = Math.abs((spot.x() - 0.5) * 0 - (spot.z() - 0.5) * 1.8) / length;
        assertTrue(across >= CLEAR - 1.0E-6, "passes the mob " + across + " off");
    }

    @Test
    void betweenTwoLavasWithNothingBetterItStays() {
        // Ten wide, in the middle: nowhere is a block farther from both.
        assertTrue(LavaStep.away(floor(0, 9), 5, 0, 0.5, 7, 0.5, CLEAR, ENOUGH).isEmpty());
    }

    @Test
    void aStepWorthLessThanABlockIsNotTaken() {
        // Twelve wide, 5.5 from the one: the middle is half a block better.
        assertTrue(LavaStep.away(floor(0, 11), 5.5, 0, 0.5, 7.5, 0.5, CLEAR, ENOUGH).isEmpty());
        assertFalse(LavaStep.away(floor(0, 11), 3.5, 0, 0.5, 1.5, 0.5, CLEAR, ENOUGH).isEmpty());
    }

    @Test
    void aWayOverLavaIsNone() {
        // On an island three wide: the ground beyond is better, and not to be walked to.
        var box = new RoutePlannerTest.Box();
        for (int x = -8; x <= 20; x++) for (int z = -8; z <= 8; z++) box.set(x, -1, z, x >= 0 && x <= 2 || x >= 5 ? RoutePlannerTest.Block.STONE : RoutePlannerTest.Block.LAVA);
        assertTrue(LavaStep.away(new Navigator(box), 1.5, 0, 0.5, 1.5, 2.5, CLEAR, ENOUGH).isEmpty());
    }

    @Test
    void roomIsCountedOnlyAsFarAsItMatters() {
        assertEquals(ENOUGH, LavaStep.room(floor(-8, null), 6, 0, 0.5, ENOUGH), 1.0E-6);
        assertEquals(2.4, LavaStep.room(floor(-8, null), 6, 0, 0.5, 2.4), 1.0E-6);
    }
}
