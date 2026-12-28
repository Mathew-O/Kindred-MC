package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a hop off a wall is made on dry ground and not where it comes down in lava or over a deep drop.
 *
 * Technical: F-25c6n40, {@link Navigator#hopLandsSafe}, on ground x and z -8 to 8. Yaw 0 is toward +z, 90 toward -x.
 */
class HopLandingTest {
    private static final RoutePlannerTest.Block STONE = RoutePlannerTest.Block.STONE, LAVA = RoutePlannerTest.Block.LAVA, AIR = RoutePlannerTest.Block.AIR;
    private static final double WIDTH = 0.6, HOP = 3.7;

    private interface Ground { RoutePlannerTest.Block at(int x, int y, int z); }

    private static boolean safe(Ground ground, double x, double z, double yaw) {
        var box = new RoutePlannerTest.Box();
        for (int x1 = -8; x1 <= 8; x1++) for (int z1 = -8; z1 <= 8; z1++) for (int y = -8; y <= 4; y++) box.set(x1, y, z1, ground.at(x1, y, z1));
        return new Navigator(box).hopLandsSafe(x, 0, z, yaw, WIDTH, HOP);
    }

    /** 606's portal: two panes along z in a frame, lava to either side. */
    private static RoutePlannerTest.Block portal(int x, int y, int z) {
        if (y < 0) return STONE;
        if (x == 0 && (z == -1 || z == 2 || y >= 3)) return STONE;
        return x == 0 ? AIR : y == 0 || x == 1 ? LAVA : AIR;
    }

    @Test
    void inAPortalBetweenLavaNoHopOffItsFrame() {
        for (double yaw : new double[]{180, 175, 185, 145, 215}) assertFalse(safe(HopLandingTest::portal, 0.4, 0.3, yaw), "yaw " + yaw);
    }

    @Test
    void onAPillarByAWallNoHopAlongTheWallOverTheSide() {
        Ground pillar = (x, y, z) -> x == 1 ? STONE : x == 0 && (z == 0 || z == 1) && y < 0 ? STONE : AIR;
        assertFalse(safe(pillar, 0.7, 1.1, -35));
        assertFalse(safe(pillar, 0.7, 1.1, -70));
    }

    @Test
    void onDryGroundItHopsUpAStepAndOffAWall() {
        assertTrue(safe((x, y, z) -> y < 0 || z >= 2 && y < 1 ? STONE : AIR, 0.5, 1.7, 0), "a step one high");
        assertTrue(safe((x, y, z) -> y < 0 || z >= 2 ? STONE : AIR, 0.5, 1.7, 30), "a wall");
        assertTrue(safe((x, y, z) -> y < 0 && (x > -2 || y < -2) || z >= 2 ? STONE : AIR, 0.5, 1.7, 30), "a wall, a drop of two");
        assertFalse(safe((x, y, z) -> y < 0 && (x > -2 || y < -3) || z >= 2 ? STONE : AIR, 0.5, 1.7, 30), "a drop of three, four from the top of a step: taken as deep");
    }

    @Test
    void upAStepWithLavaJustPastItNoHop() {
        assertFalse(safe((x, y, z) -> y < 0 || z == 2 && y < 1 ? STONE : z >= 3 && y == 0 ? LAVA : AIR, 0.5, 1.7, 0));
    }

    @Test
    void aWallThatStopsTheHopIsBetweenItAndTheLava() {
        assertTrue(safe((x, y, z) -> y < 0 || z == 2 ? STONE : z == 3 ? LAVA : AIR, 0.5, 1.7, 0));
    }
}
