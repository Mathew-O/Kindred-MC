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
        assertFalse(StairMining.takes(9, 10));
        assertFalse(StairMining.takes(-48, -47));
    }

    @Test
    void levelWithItsFeetAndHeadIsTaken() {
        assertTrue(StairMining.takes(10, 10), "its feet's level");
        assertTrue(StairMining.takes(11, 10), "its head's level");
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
        for (int[] c : new int[][] {{3, 0, 1}, {3, 1, 1}, {3, 0, -1}, {3, 1, -1}, {4, 0, 0}, {4, 1, 0}}) {
            assertTrue(StairMining.takes(c[1], 0));
            air.add(new Cell(c[0], c[1], c[2]).asLong());
        }
        assertTrue(Rim.wayOut(new Cell(3, 0, 0), ground(air)), "the stair still its way up");
        assertTrue(Rim.wayOut(new Cell(4, 0, 0), ground(air)), "and from the pocket it opened ahead");
    }
}
