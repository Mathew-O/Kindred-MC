package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q2: enclosed below its rim, by its geometry alone: the walk-fill from the feet. */
class RimTest {
    /**
     * Ground solid to y 2, air above: the surface's stands at y 3. A dug column is air from its floor up; a cut cell is air.
     */
    private static final class Dug implements Rim.Ground {
        private final Map<Long, Integer> floors = new HashMap<>();
        private final Set<Long> cuts = new HashSet<>();
        private static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
        /** The column at x, z dug out down to its feet at {@code feet}. */
        Dug dig(int x, int z, int feet) { floors.put(key(x, z), feet); return this; }
        Dug dig(int x, int z) { return dig(x, z, 0); }
        Dug area(int x0, int z0, int x1, int z1) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) dig(x, z);
            return this;
        }
        Dug cut(int x, int y, int z) { cuts.add(new Cell(x, y, z).asLong()); return this; }
        private boolean solid(int x, int y, int z) {
            if (y > 2 || cuts.contains(new Cell(x, y, z).asLong())) return false;
            Integer floor = floors.get(key(x, z));
            return floor == null || y < floor;
        }
        @Override public boolean wall(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean stand(int x, int y, int z) { return solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z); }
    }

    private static boolean rim(Rim.Ground g, int x, int y, int z) { return Rim.enclosedBelowRim(true, true, new Cell(x, y, z), g); }

    /** The fixture's quarry: three by three, three deep, its floor's feet at y 0, the surface's at y 3. */
    private static Dug quarry() { return new Dug().area(-1, -1, 1, 1); }

    @Test
    void aShaftAQuarryAndASevenWideQuarryAreEnclosed() {
        assertTrue(rim(new Dug().dig(0, 0), 0, 0, 0), "a shaft one wide, three deep");
        assertTrue(rim(quarry(), 0, 0, 0), "a quarry three by three, from its middle");
        assertTrue(rim(new Dug().area(0, 0, 6, 6), 0, 0, 0), "seven by seven, from a corner");
    }

    @Test
    void flatGroundIsNotEvenWithEveryWalkRefused() {
        // The feet on the surface: the walk leaves the box at once. A walk refused from here (its target across water,
        // behind a cliff) is no input.
        assertFalse(rim(new Dug(), 0, 3, 0));
    }

    @Test
    void theClimbsOwnStairStaysEnclosedUntilTheLip() {
        // The climb from the floor's east edge, heading east: step onto x 2 (its landing x 2 y 1, over it y 2), then x 3
        // (landing y 2), then the surface at x 4.
        var q = quarry().cut(2, 1, 0);
        assertTrue(rim(q, 1, 0, 0), "the landing cut, the cell over it not: no step up yet");
        q.cut(2, 2, 0);
        assertTrue(rim(q, 1, 0, 0), "the landing and its head room cut, the step not yet taken: the stair leads nowhere");
        assertTrue(rim(q, 2, 1, 0), "on the first stair: the quarry beside it is a step down into its own floor, no way off");
        q.cut(3, 2, 0);
        assertFalse(rim(q, 2, 1, 0), "the last stair meets the lip: the walk spreads over the surface");
        assertFalse(rim(q, 0, 0, 0), "and from the floor too");
    }

    @Test
    void aTrenchOpenToTheHillsideIsNoPit() {
        // Dug along x 0..4 at z 0, its floor at the level of open ground east of x 4.
        Rim.Ground trench = new Rim.Ground() {
            private final Dug d = new Dug().area(0, 0, 4, 0);
            @Override public boolean wall(int x, int y, int z) { return x <= 4 ? d.wall(x, y, z) : y < 0; }
            @Override public boolean stand(int x, int y, int z) { return x <= 4 ? d.stand(x, y, z) : y == 0; }
        };
        assertFalse(rim(trench, 0, 0, 0), "a trench open at an end walks out");
    }

    @Test
    void aHoleInItsFloorIsStillEnclosed() {
        // One cell of the quarry a block deeper: a step down and back up, inside the walk. Read as open by the first,
        // same-level fill (conservative then); the walk-fill reads it as what it is.
        assertTrue(rim(quarry().dig(1, 1, -1), 0, 0, 0));
    }

    @Test
    void aDropWithNoStandWithinThreeIsAWayOff() {
        // East of the quarry's floor a column open four below it: a cliff edge, no stand within the drop.
        assertFalse(rim(quarry().dig(2, 0, -4), 1, 0, 0));
        // Three below: a stand within the drop, and back up nowhere: enclosed still.
        assertTrue(rim(quarry().dig(2, 0, -3), 1, 0, 0));
    }

    @Test
    void widerThanTheSpanReadsOpen() {
        assertFalse(rim(new Dug().area(0, 0, 10, 10), 0, 0, 0), "eleven wide: out of scope");
    }

    @Test
    void underARoofOrInTheNetherItIsTheUndergroundRulesNotThis() {
        var shaft = new Dug().dig(0, 0);
        assertFalse(Rim.enclosedBelowRim(true, false, new Cell(0, 0, 0), shaft));
        assertFalse(Rim.enclosedBelowRim(false, true, new Cell(0, 0, 0), shaft));
    }

    // ---------------------------------------------------------------- F-25c6q5: a way out and up, the sky not asked

    @Test
    void aPitWithNoStairHasNoWayUpAndFlatGroundHasOne() {
        assertFalse(Rim.wayOut(new Cell(0, 0, 0), quarry()), "three deep, three by three, no stair");
        assertTrue(Rim.wayOut(new Cell(0, 3, 0), new Dug()), "flat ground");
    }

    @Test
    void aStairUpTheWallIsAWayUp() {
        // The climb's stair east out of the quarry: x 2 at feet 1, x 3 at feet 2, the surface at x 4.
        var q = quarry().cut(2, 1, 0).cut(2, 2, 0).cut(3, 2, 0);
        assertTrue(Rim.wayOut(new Cell(0, 0, 0), q));
    }

    @Test
    void breakingTheStairsLastStepIsRefusedAndAWallBlockIsNot() {
        var q = quarry().cut(2, 1, 0).cut(2, 2, 0).cut(3, 2, 0);
        // The block under the second step: gone, the step is a hole two deep, and no walk climbs out.
        assertFalse(Rim.wayOut(new Cell(0, 0, 0), Rim.without(q, new Cell(3, 1, 0))), "the step's floor");
        // A block of the quarry's wall at the floor's level, away from the stair: the stair still leads up.
        assertTrue(Rim.wayOut(new Cell(0, 0, 0), Rim.without(q, new Cell(0, 0, 2))), "a wall block");
    }

    @Test
    void aShaftDownIsNoWayUp() {
        // From the bottom of a shaft six deep under the surface: down is not out, and nothing climbs.
        assertFalse(Rim.wayOut(new Cell(0, -3, 0), new Dug().dig(0, 0, -3)));
    }
}
