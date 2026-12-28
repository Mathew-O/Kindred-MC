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

    /** F-25c6n32: from lava a light hitter's blow is read longer, longer still in a jump; a drop counts as lava only where told so. */
    @Test
    void aLightBlowIsReadLongerFromLava() {
        assertTrue(KnockbackGuard.lightIntoLava(floor(2, null), X, Y, Z, BEHIND, false, false));
        assertFalse(KnockbackGuard.lightIntoLava(floor(3, null), X, Y, Z, BEHIND, false, false));
        assertTrue(KnockbackGuard.lightIntoLava(floor(3, null), X, Y, Z, BEHIND, true, false));
        assertFalse(KnockbackGuard.lightIntoLava(floor(4, null), X, Y, Z, BEHIND, true, false));
        assertFalse(KnockbackGuard.lightIntoLava(floor(null, 2), X, Y, Z, BEHIND, true, false));
        assertTrue(KnockbackGuard.lightIntoLava(floor(null, 2), X, Y, Z, BEHIND, true, true));
    }

    /** F-25c6n32: in a cell of its own beside lava, a body that slides along a wall is in the lava once its side is. */
    @Test
    void aSideInTheLavaIsWading() {
        var box = new RoutePlannerTest.Box();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) box.set(x, -1, z, RoutePlannerTest.Block.STONE);
        for (int x = -4; x <= 4; x++) box.set(x, 0, 1, RoutePlannerTest.Block.LAVA);
        for (int y = 0; y <= 2; y++) box.set(-1, y, 0, RoutePlannerTest.Block.STONE);
        var nav = new Navigator(box);
        // Toward +z by 30 degrees from -x: the cell 0.6 ahead is the wall, and it slides to the lava.
        assertTrue(nav.wades(0.4, 0, 0.6, 60, 0.6, 0.35));
        assertFalse(nav.wades(0.4, 0, 0.6, 120, 0.6, 0.35));
        assertFalse(nav.wades(0.4, 0, 0.6, 90, 0.6, 0.35));
        assertTrue(nav.wades(0.4, 0, 0.6, 0, 0.6, 0.35));
    }

    /** F-25c6n32: on a ledge walled at its sides a blow at a slant takes it along the wall and off the open end; a wall behind it stops it. */
    @Test
    void aBlowAtASlantGoesAlongTheWall() {
        var box = new RoutePlannerTest.Box();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            boolean wall = Math.abs(z) > 1;
            if (x >= -1 || wall) box.set(x, -1, z, RoutePlannerTest.Block.STONE);
            else box.set(x, -3, z, RoutePlannerTest.Block.LAVA);
            if (wall) for (int y = 0; y <= 3; y++) box.set(x, y, z, RoutePlannerTest.Block.STONE);
        }
        var nav = new Navigator(box);
        // Toward -x and +z, 50 degrees off the ledge's line: a straight look meets the wall first.
        assertEquals(Double.POSITIVE_INFINITY, nav.lavaAlong(0.9, 0, 0.5, 40, 3.3, true));
        assertTrue(nav.lavaThrown(0.9, 0, 0.5, 40, 3.3, true) <= 3.3);
        assertEquals(Double.POSITIVE_INFINITY, nav.lavaThrown(0.9, 0, 0.5, 0, 3.3, true));
        // Before a jump the sides count as well: the mob is on one by the time it comes down. Standing, 45 degrees round.
        assertTrue(KnockbackGuard.lightIntoLava(nav, 1.4, 0, 0.5, 0, true, true));
        assertFalse(KnockbackGuard.lightIntoLava(nav, 1.4, 0, 0.5, 0, false, true));
        assertFalse(KnockbackGuard.lightIntoLava(nav, 4.5, 0, 0.5, 90, true, true));
    }

    /**
     * F-25c6n42: where the red play of #1173's CI jumped, 2.93 from the ledge's open end with the cube 22 degrees to the side. A blow in a jump carries 3.3, 3.06 of it toward the end; at its last half block, 3.1,
     * it is 2.87.
     */
    @Test
    void aBlowIsReadToItsWholeLength() {
        var box = new RoutePlannerTest.Box();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            boolean wall = Math.abs(z) > 1;
            if (x >= -1 || wall) box.set(x, -1, z, RoutePlannerTest.Block.STONE);
            else box.set(x, -3, z, RoutePlannerTest.Block.LAVA);
            if (wall) for (int y = 0; y <= 3; y++) box.set(x, y, z, RoutePlannerTest.Block.STONE);
        }
        var nav = new Navigator(box);
        assertEquals(3.3, nav.lavaThrown(1.93, 0, -0.14, 90 + 22, KnockbackGuard.LIGHT_JUMP, true), 1.0E-6);
        assertTrue(KnockbackGuard.lightIntoLava(nav, 1.93, 0, -0.14, 90 + 22, true, true));
        // Past its length, no farther; and the half blocks before it as they were.
        assertFalse(KnockbackGuard.lightIntoLava(nav, 2.35, 0, -0.14, 90, true, true));
        assertEquals(2.1, nav.lavaThrown(0.9, 0, 0.5, 90, 3.3, true), 1.0E-6);
    }
}
