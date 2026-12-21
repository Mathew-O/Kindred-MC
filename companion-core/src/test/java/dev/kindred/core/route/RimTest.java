package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q2: enclosed below its rim, by its geometry alone. */
class RimTest {
    /**
     * Stone to y 2, air above, but the cells dug out: a dug cell is air from its floor up. The ground at y -1 is solid
     * everywhere; a cell dug to y 0 has its floor at y -1.
     */
    private static final class Dug implements Rim.Ground {
        private final Set<Long> dug = new HashSet<>();
        private final int floor; // the dug cells' feet level
        Dug(int floor) { this.floor = floor; }
        Dug dig(int x, int z) { dug.add(((long) x << 32) ^ (z & 0xffffffffL)); return this; }
        Dug area(int x0, int z0, int x1, int z1) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) dig(x, z);
            return this;
        }
        private boolean isDug(int x, int z) { return dug.contains(((long) x << 32) ^ (z & 0xffffffffL)); }
        /** Solid where not dug and up to the top, y 2; air above y 2 everywhere; dug cells air down to their floor. */
        private boolean solid(int x, int y, int z) {
            if (y < floor) return true;
            if (y > 2) return false;
            return !isDug(x, z);
        }
        @Override public boolean wall(int x, int y, int z) { return solid(x, y, z); }
        @Override public boolean stand(int x, int y, int z) { return solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z); }
    }

    private static boolean rim(Rim.Ground g, int x, int y, int z) { return Rim.enclosedBelowRim(true, true, new Cell(x, y, z), g); }

    @Test
    void aShaftAQuarryAndASevenWideQuarryAreEnclosed() {
        assertTrue(rim(new Dug(0).dig(0, 0), 0, 0, 0), "a shaft one wide, three deep");
        assertTrue(rim(new Dug(0).area(-1, -1, 1, 1), 0, 0, 0), "a quarry three by three, from its middle");
        assertTrue(rim(new Dug(0).area(0, 0, 6, 6), 0, 0, 0), "seven by seven, from a corner");
    }

    @Test
    void flatGroundIsNotEvenWithEveryWalkRefused() {
        // The ground's top at y 2, the feet at y 3 on it: the fill meets no wall and passes the span. A walk refused from
        // here (its target across water, behind a cliff) is no input.
        Rim.Ground flat = new Rim.Ground() {
            @Override public boolean wall(int x, int y, int z) { return y <= 2; }
            @Override public boolean stand(int x, int y, int z) { return y == 3; }
        };
        assertFalse(rim(flat, 0, 3, 0));
    }

    @Test
    void aWayOffTheFloorIsNoPit() {
        // A trench open at one end, to the hillside: the ground beyond it at the trench's level.
        Rim.Ground trench = new Rim.Ground() {
            private final Dug d = new Dug(0).area(0, 0, 4, 0);
            @Override public boolean wall(int x, int y, int z) { return x <= 4 && d.wall(x, y, z); }
            @Override public boolean stand(int x, int y, int z) { return x > 4 ? y == 0 : d.stand(x, y, z); }
        };
        assertFalse(rim(trench, 0, 0, 0), "a trench open at an end walks out");
        // A stair with a step of one up from the floor: a way off.
        Rim.Ground stair = new Rim.Ground() {
            private final Dug low = new Dug(0).dig(0, 0);
            @Override public boolean wall(int x, int y, int z) { return x == 1 && z == 0 ? y <= 0 : low.wall(x, y, z); }
            @Override public boolean stand(int x, int y, int z) { return x == 1 && z == 0 ? y == 1 : low.stand(x, y, z); }
        };
        assertFalse(rim(stair, 0, 0, 0), "a stair whose next step is one up");
    }

    @Test
    void widerThanTheSpanOrWithAHoleInItsFloorReadsOpen() {
        assertFalse(rim(new Dug(0).area(0, 0, 10, 10), 0, 0, 0), "eleven wide: out of scope");
        // A quarry three by three with one cell dug a block deeper: a step down counts as a way off (conservative).
        Rim.Ground holed = new Rim.Ground() {
            private final Dug q = new Dug(0).area(-1, -1, 1, 1);
            @Override public boolean wall(int x, int y, int z) { return x == 1 && z == 1 ? y < -1 : q.wall(x, y, z); // dug a block deeper: air from y -1 up }
            @Override public boolean stand(int x, int y, int z) { return x == 1 && z == 1 ? y == -1 : q.stand(x, y, z); }
        };
        assertFalse(rim(holed, 0, 0, 0), "a hole one deep in its floor: a step down, read as a way off");
    }

    @Test
    void underARoofOrInTheNetherItIsTheUndergroundRulesNotThis() {
        var shaft = new Dug(0).dig(0, 0);
        assertFalse(Rim.enclosedBelowRim(true, false, new Cell(0, 0, 0), shaft));
        assertFalse(Rim.enclosedBelowRim(false, true, new Cell(0, 0, 0), shaft));
    }
}
