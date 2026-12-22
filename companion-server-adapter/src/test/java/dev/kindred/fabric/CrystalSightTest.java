package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** F-22c135k1: a crystal's sight line passes iron bars only, at most {@link CrystalSight#MAX_BARS} of them. */
class CrystalSightTest {
    /** Full blocks on a grid, and a raycast through them that stops at the first it enters. */
    private static final class Grid implements CrystalSight.Caster {
        final Map<Long, CrystalSight.Kind> cells = new HashMap<>();

        Grid put(int x, int y, int z, CrystalSight.Kind kind) {
            cells.put(key(x, y, z), kind);
            return this;
        }

        static long key(int x, int y, int z) {
            return ((long) x & 0xFFFFF) << 40 | ((long) y & 0xFFFFF) << 20 | ((long) z & 0xFFFFF);
        }

        @Override
        public CrystalSight.Hit cast(double fx, double fy, double fz, double tx, double ty, double tz) {
            int steps = 2000;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                int x = (int) Math.floor(fx + (tx - fx) * t), y = (int) Math.floor(fy + (ty - fy) * t), z = (int) Math.floor(fz + (tz - fz) * t);
                var kind = cells.get(key(x, y, z));
                if (kind != null) return new CrystalSight.Hit(kind, x, y, z);
            }
            return null;
        }
    }

    /** From an eye at x 0.5 to a crystal at x 10.5, on one level. */
    private static boolean sees(Grid grid) {
        return CrystalSight.reaches(0.5, 1.6, 0.5, 10.5, 1.6, 0.5, grid);
    }

    @Test
    void throughOneCageWallItIsSeen() {
        assertTrue(sees(new Grid().put(8, 1, 0, CrystalSight.Kind.BARS)));
        assertTrue(sees(new Grid()), "nothing in the way");
    }

    @Test
    void throughBarsThenAnythingElseItIsNotSeen() {
        assertFalse(sees(new Grid().put(4, 1, 0, CrystalSight.Kind.BARS).put(8, 1, 0, CrystalSight.Kind.OTHER)));
        assertFalse(sees(new Grid().put(4, 1, 0, CrystalSight.Kind.OTHER)), "obsidian alone");
    }

    @Test
    void pastItsCapOfBarsItIsNotSeen() {
        var four = new Grid();
        for (int x = 2; x < 2 + CrystalSight.MAX_BARS; x++) four.put(x, 1, 0, CrystalSight.Kind.BARS);
        assertTrue(sees(four), CrystalSight.MAX_BARS + " bars passed");
        var five = new Grid();
        for (int x = 2; x < 3 + CrystalSight.MAX_BARS; x++) five.put(x, 1, 0, CrystalSight.Kind.BARS);
        assertFalse(sees(five), "one more than the cap");
    }

    @Test
    void anEmptyPlaceBehindBarsIsDroppedOnlyWhenTheLineReachesIt() {
        var store = new KnownCrystals();
        UUID id = UUID.randomUUID();
        store.seen(id, new KnownCrystals.Place(10.5, 0, 0.5));
        // Behind obsidian: the line does not reach its place, so it is kept.
        if (sees(new Grid().put(9, 1, 0, CrystalSight.Kind.BARS).put(6, 1, 0, CrystalSight.Kind.OTHER))) store.seenEmpty(id);
        assertTrue(store.knows(id), "kept while its place is hidden");
        // Behind its cage's bars alone: the line reaches its empty place, so it is dropped.
        if (sees(new Grid().put(9, 1, 0, CrystalSight.Kind.BARS))) store.seenEmpty(id);
        assertFalse(store.knows(id), "dropped once the line reaches its place through the bars");
    }
}
