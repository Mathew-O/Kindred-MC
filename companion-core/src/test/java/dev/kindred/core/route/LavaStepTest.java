package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: the step away from lava goes to the ground with most room, round the mob, by no drop, and is not taken where it
 * gains nothing or for lava the player does not see.
 *
 * Technical: E-07e4, {@link LavaStep#away} on ground x -8 to 20, z -8 to 8, made cell by cell.
 */
class LavaStepTest {
    private static final double ENOUGH = KnockbackGuard.HEAVY_STANDING + LavaStep.WORTH, CLEAR = 1.0;
    private static final RoutePlannerTest.Block STONE = RoutePlannerTest.Block.STONE, LAVA = RoutePlannerTest.Block.LAVA, AIR = RoutePlannerTest.Block.AIR;

    private interface Ground { RoutePlannerTest.Block at(int x, int z); }

    private static Navigator nav(Ground ground) {
        var box = new RoutePlannerTest.Box();
        for (int x = -8; x <= 20; x++) for (int z = -8; z <= 8; z++) box.set(x, -1, z, ground.at(x, z));
        return new Navigator(box);
    }

    /** All the ground's lava, as if every bit of it were seen. */
    private static List<Cell> lava(Ground ground) {
        var cells = new ArrayList<Cell>();
        for (int x = -8; x <= 20; x++) for (int z = -8; z <= 8; z++) if (ground.at(x, z) == LAVA) cells.add(new Cell(x, -1, z));
        return cells;
    }

    private static java.util.Optional<LavaStep.Spot> away(Ground ground, double x, double z, double mx, double mz) {
        return LavaStep.away(nav(ground), lava(ground), x, 0, z, mx, mz, CLEAR, ENOUGH);
    }

    @Test
    void fromTheLavasEdgeItGoesRoundTheMobToRoom() {
        // As the hoglin's stage: half a block from the lava, the mob 1.8 off in front.
        var spot = away((x, z) -> x < 0 ? LAVA : STONE, 0.5, 0.5, 2.3, 0.5).orElseThrow();
        assertTrue(spot.room() >= 4, "room " + spot.room());
        double dx = spot.x() - 0.5, dz = spot.z() - 0.5;
        assertTrue(Math.abs(dz * 1.8) / Math.hypot(dx, dz) >= CLEAR - 0.05, "passes the mob a block off: " + spot);
    }

    @Test
    void betweenTwoLavasWithNothingBetterItStays() {
        // Ten wide, in the middle: nowhere is a block farther from both.
        assertTrue(away((x, z) -> x < 0 || x > 9 ? LAVA : STONE, 5, 0.5, 7, 0.5).isEmpty());
    }

    @Test
    void aStepWorthLessThanABlockIsNotTaken() {
        Ground twelve = (x, z) -> x < 0 || x > 11 ? LAVA : STONE;
        assertTrue(away(twelve, 5.5, 0.5, 7.5, 0.5).isEmpty(), "the middle is half a block better");
        assertFalse(away(twelve, 3.5, 0.5, 1.5, 0.5).isEmpty());
    }

    @Test
    void aWayOverLavaIsNone() {
        // On an island three wide: the ground beyond is better, and not to be walked to.
        assertTrue(away((x, z) -> x >= 0 && x <= 2 || x >= 5 ? STONE : LAVA, 1.5, 0.5, 1.5, 2.5).isEmpty());
    }

    @Test
    void lavaItDoesNotSeeIsNotCounted() {
        Ground ground = (x, z) -> x < 0 || x > 9 ? LAVA : STONE;
        var seen = lava(ground).stream().filter(cell -> cell.x() < 0).toList();
        assertTrue(LavaStep.away(nav(ground), List.of(), 3, 0, 0.5, 1, 0.5, CLEAR, ENOUGH).isEmpty(), "none seen: none to step from");
        // Only the west side seen: it goes as far east as the room asked for, though lava it does not see is there.
        var spot = LavaStep.away(nav(ground), seen, 3, 0, 0.5, 1, 0.5, CLEAR, ENOUGH).orElseThrow();
        assertEquals(ENOUGH, spot.room(), 0.3);
    }

    @Test
    void noEndByADrop() {
        // Lava west, a deep drop from x 9 on, the mob west of it, so a blow pushes it east: room alone would take it to the edge of the drop.
        Ground ground = (x, z) -> x < 0 ? LAVA : x >= 9 ? AIR : STONE;
        var spot = away(ground, 2, 0.5, 0.2, 0.5);
        assertTrue(spot.isPresent());
        assertFalse(KnockbackGuard.drop(nav(ground), spot.get().x(), 0, spot.get().z(), (float) Math.toDegrees(Math.atan2(-(spot.get().x() - 0.2), spot.get().z() - 0.5))), "by a drop: " + spot.get());
        // Unless one is by it already where it stands.
        Ground narrow = (x, z) -> x < 0 ? LAVA : x >= 5 ? AIR : STONE;
        assertFalse(away(narrow, 2.5, 0.5, 0.5, 0.5).isEmpty(), "a drop behind it already, and more room from the lava to be had");
    }

    @Test
    void roomIsCountedOnlyAsFarAsItMatters() {
        assertEquals(ENOUGH, LavaStep.room(List.of(new Cell(-5, -1, 0)), 6, 0.5, ENOUGH), 1.0E-6);
        assertEquals(2, LavaStep.room(List.of(new Cell(-1, -1, 0)), 2, 0.5, ENOUGH), 1.0E-6);
    }

    @Test
    void justShortOfAThrowsReachItMayStepToo() {
        // Six from the lava, with the floor going on: a block more is out of a throw's reach.
        var spot = away((x, z) -> x < 0 ? LAVA : STONE, 6, 0.5, 8, 0.5).orElseThrow();
        assertTrue(spot.room() >= 7 && spot.room() >= KnockbackGuard.HEAVY_STANDING, "room " + spot.room());
    }
}
