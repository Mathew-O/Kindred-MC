package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: an AI player does not jump for a critical hit when a blow could knock it into lava or off a drop behind
 * it; with solid ground all round it still does. The check reads how far a blow carries: a heavy hitter's (a hoglin's)
 * 3.6 blocks, fanned to the sides; a light hitter's 1.6, straight back.
 *
 * Technical: E-07e2, {@link KnockbackGuard#safe} on a stone floor. The body stands at x 0.0 (a cell's edge), so a hazard
 * "d blocks behind" (toward -x, yaw 90) has its near edge exactly d blocks off: the column of cells at x -(d + 1). Lava
 * replaces the floor there; a drop takes the floor away, eight deep.
 */
class KnockbackGuardTest {
    private static final double X = 0.0, Y = 0, Z = 0.5;
    /** Toward -x: Minecraft's yaw 90. */
    private static final float BEHIND = 90;

    /** A stone floor under y 0 from x -12 to 12, z -12 to 12; a hazard across it, its near edge {@code d} behind. */
    private static Navigator floor(Integer lavaAt, Integer dropAt) {
        var box = new RoutePlannerTest.Box();
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            box.set(x, -10, z, RoutePlannerTest.Block.STONE);
            box.set(x, -1, z, RoutePlannerTest.Block.STONE);
        }
        for (int z = -12; z <= 12; z++) {
            if (lavaAt != null) for (int y = -9; y <= -1; y++) box.set(-(lavaAt + 1), y, z, RoutePlannerTest.Block.LAVA);
            if (dropAt != null) for (int y = -9; y <= -1; y++) box.set(-(dropAt + 1), y, z, RoutePlannerTest.Block.AIR);
        }
        return new Navigator(box);
    }

    @Test
    void aHeavyHittersTossReachesLavaThreeBehindNotFour() {
        assertFalse(KnockbackGuard.safe(floor(3, null), X, Y, Z, BEHIND, true), "lava 3 behind: no jump");
        assertTrue(KnockbackGuard.safe(floor(4, null), X, Y, Z, BEHIND, true), "lava 4 behind: a jump");
    }

    @Test
    void aLightHittersBlowReachesLavaOneBehindNotTwo() {
        assertFalse(KnockbackGuard.safe(floor(1, null), X, Y, Z, BEHIND, false), "lava 1 behind: no jump");
        assertTrue(KnockbackGuard.safe(floor(2, null), X, Y, Z, BEHIND, false), "lava 2 behind: a jump");
    }

    @Test
    void aDropAnswersAsLavaDoes() {
        assertFalse(KnockbackGuard.safe(floor(null, 3), X, Y, Z, BEHIND, true));
        assertTrue(KnockbackGuard.safe(floor(null, 4), X, Y, Z, BEHIND, true));
        assertFalse(KnockbackGuard.safe(floor(null, 1), X, Y, Z, BEHIND, false));
        assertTrue(KnockbackGuard.safe(floor(null, 2), X, Y, Z, BEHIND, false));
    }

    @Test
    void solidGroundAllRoundAllowsTheJump() {
        assertTrue(KnockbackGuard.safe(floor(null, null), X, Y, Z, BEHIND, true));
        assertTrue(KnockbackGuard.safe(floor(null, null), X, Y, Z, BEHIND, false));
    }

    @Test
    void aHeavyHittersFanReadsTheSidesALightOnesDoesNot() {
        // A lava trench to the side, not behind: the cells at z 3 for every x, its near edge 2.5 from the body (z 0.5).
        var box = new RoutePlannerTest.Box();
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            box.set(x, -10, z, RoutePlannerTest.Block.STONE);
            box.set(x, -1, z, RoutePlannerTest.Block.STONE);
        }
        for (int x = -12; x <= 12; x++) for (int y = -9; y <= -1; y++) box.set(x, y, 3, RoutePlannerTest.Block.LAVA);
        var navigator = new Navigator(box);
        assertFalse(KnockbackGuard.safe(navigator, X, Y, Z, BEHIND, true), "a heavy toss fanned 90° to the side reaches lava 2.5 off");
        assertTrue(KnockbackGuard.safe(navigator, X, Y, Z, BEHIND, false), "a light blow straight back does not");
    }

    @Test
    void inAJumpAHoglinsBlowReachesFartherAZombiesIsAsItWas() {
        assertFalse(KnockbackGuard.safeInAJump(floor(7, null), X, Y, Z, BEHIND, true), "lava 7 behind, a hoglin: no jump");
        assertTrue(KnockbackGuard.safe(floor(7, null), X, Y, Z, BEHIND, true), "the older length does not see it");
        assertFalse(KnockbackGuard.safeInAJump(floor(null, 7), X, Y, Z, BEHIND, true), "a drop, the same");
        assertFalse(KnockbackGuard.safeInAJump(floor(1, null), X, Y, Z, BEHIND, false), "lava 1 behind, a zombie: no jump");
        assertTrue(KnockbackGuard.safeInAJump(floor(2, null), X, Y, Z, BEHIND, false), "lava 2 behind, a zombie: a jump");
    }

    @Test
    void lavaIsFoundAsFarAsTheBlowGoesAndADropIsNoLava() {
        assertEquals(6.1, KnockbackGuard.lava(floor(6, null), X, Y, Z, BEHIND), 1.0E-6);
        assertEquals(Double.POSITIVE_INFINITY, KnockbackGuard.lava(floor(7, null), X, Y, Z, BEHIND));
        assertEquals(Double.POSITIVE_INFINITY, KnockbackGuard.lava(floor(null, 2), X, Y, Z, BEHIND), "a drop");
        assertTrue(KnockbackGuard.drop(floor(null, 2), X, Y, Z, BEHIND));
        assertFalse(KnockbackGuard.drop(floor(2, null), X, Y, Z, BEHIND), "lava");
        assertFalse(KnockbackGuard.drop(floor(null, 4), X, Y, Z, BEHIND), "past the older length");
    }

    @Test
    void aWallBetweenEndsTheBlow() {
        var box = new RoutePlannerTest.Box();
        for (int x = -8; x <= 12; x++) for (int z = -8; z <= 8; z++) box.set(x, -1, z, x == -4 ? RoutePlannerTest.Block.LAVA : RoutePlannerTest.Block.STONE);
        for (int z = -8; z <= 8; z++) for (int y = 0; y <= 1; y++) box.set(-2, y, z, RoutePlannerTest.Block.STONE);
        assertEquals(Double.POSITIVE_INFINITY, KnockbackGuard.lava(new Navigator(box), X, Y, Z, BEHIND));
    }
}
