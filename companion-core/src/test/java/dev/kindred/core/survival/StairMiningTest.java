package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Rim;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q5: never the floor under its feet; level with its feet and head, and its stair stays its way up. */
class StairMiningTest {
    @Test
    void aBlockBelowItsFeetIsNeverTaken() {
        assertFalse(StairMining.takes(8, 10, false, true, true), "two below, whatever is over it");
        assertFalse(StairMining.takes(8, 10, false, false, true), "two below, on the surface too");
        assertFalse(StairMining.takes(-48, -47, true, true, false), "one below with rock over it");
        assertFalse(StairMining.takes(9, 10, false, false, false), "one below with rock over it, on the surface");
    }

    @Test
    void levelWithItsFeetAndHeadIsTaken() {
        assertTrue(StairMining.takes(10, 10, false, true, false), "its feet's level");
        assertTrue(StairMining.takes(11, 10, false, true, false), "its head's level");
    }

    @Test
    void theFloorOfItsStairsStepAboveIsNeverTaken() {
        // At the stair's foot, the block behind it level with its feet, open over it: the floor of the step it came down by.
        assertFalse(StairMining.takes(0, 0, true, true, false));
        // Level with its head, open over it: the floor of the step two up its stair.
        assertFalse(StairMining.takes(1, 0, true, true, false));
        // Over its head, open over it: the floor of a step higher up its stair, or of the surface at its top.
        assertFalse(StairMining.takes(2, 0, true, true, false));
        // Over its head with rock over it: taken.
        assertTrue(StairMining.takes(2, 0, false, true, false));
    }

    @Test
    void onTheSurfaceAnOutcropsTopIsTaken() {
        // At or above where its gather began: the floor of a stand is surface, not its stair.
        assertTrue(StairMining.takes(11, 10, true, false, false), "an outcrop's top at its head's level");
        assertTrue(StairMining.takes(10, 10, true, false, false), "level with its feet");
    }

    @Test
    void onAThinFloorTheBlockBesideItOneBelowIsTakenWithRoomToStepBackUp() {
        assertTrue(StairMining.takes(9, 10, false, false, true), "a one-deep hole beside it, two open over it");
        assertTrue(StairMining.takes(9, 10, false, true, true), "and below where it began");
    }

    @Test
    void inAnOpenPitDugFromWhereItBeganTheStairRuleHolds() {
        // Open to the sky, the world's heightmap at its column is the pit's floor; its own start says it is below.
        assertFalse(StairMining.takes(-3, -3, true, true, false), "the floor of a step, in its own open pit");
        assertTrue(StairMining.takes(-3, -3, false, true, false), "a wall with rock over it, in its own open pit");
    }

    /** Solid to y 2, air over; the cells in {@code air} cut. */
    private static Rim.Ground ground(Set<Long> air) {
        return new Rim.Ground() {
            private boolean solid(int x, int y, int z) { return y <= 2 && !air.contains(new Cell(x, y, z).asLong()); }
            @Override public boolean wall(int x, int y, int z) { return solid(x, y, z); }
            @Override public boolean stand(int x, int y, int z) { return solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z); }
        };
    }

    @Test
    void stoneTakenLevelWithItsFeetAndHeadOffItsStairLeavesTheStairItsWayUp() {
        // A staircase down east from the surface (feet at y 3): steps at x 1 (feet 2), x 2 (feet 1), x 3 (feet 0), each with
        // its feet, head and the cell over its head open, as digDown cuts it.
        var air = new HashSet<Long>();
        for (int step = 1; step <= 3; step++) {
            int feet = 3 - step;
            for (int y = feet; y <= feet + 2; y++) air.add(new Cell(step, y, 0).asLong());
        }
        assertTrue(Rim.wayOut(new Cell(3, 0, 0), ground(air)), "its stair, its way up");
        // On the bottom step it takes the stone level with its feet and head on either side, and ahead: all at y >= 0.
        var g = ground(air);
        for (int[] c : new int[][] {{3, 1, 1}, {3, 0, 1}, {3, 1, -1}, {3, 0, -1}, {4, 1, 0}, {4, 0, 0}}) {
            boolean stepOver = !g.wall(c[0], c[1] + 1, c[2]) && !g.wall(c[0], c[1] + 2, c[2]);
            assertTrue(StairMining.takes(c[1], 0, stepOver, true, false), "taken: " + c[0] + "," + c[1] + "," + c[2]);
            air.add(new Cell(c[0], c[1], c[2]).asLong());
        }
        // And the step it came down by, behind it: its floor (x 2, y 0) level with its feet, open over it, refused.
        assertFalse(StairMining.takes(0, 0, !g.wall(2, 1, 0) && !g.wall(2, 2, 0), true, false), "the stair's step above");
        assertTrue(Rim.wayOut(new Cell(3, 0, 0), ground(air)), "the stair still its way up");
        assertTrue(Rim.wayOut(new Cell(4, 0, 0), ground(air)), "and from the pocket it opened ahead");
    }
}
