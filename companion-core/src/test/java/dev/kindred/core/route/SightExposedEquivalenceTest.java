package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * M-06k10: {@link Sight#exposed} reading each side once ({@link SightWorld#face}) decides exactly as it did reading the
 * side's fluid, water, air and opaqueness one by one. Every block of a seeded world answers those four independently,
 * the combinations no real block has among them, and every cell and kind is asked of both.
 */
class SightExposedEquivalenceTest {
    /** The rule as it was before M-06k10, kept here to compare against. */
    private static boolean exposedBefore(SightWorld world, Cell pos, Sight.Kind kind) {
        for (Side side : Side.values()) {
            Cell near = pos.offset(side);
            int x = near.x(), y = near.y(), z = near.z();
            if (!world.inLoadedChunk(x, y, z)) continue;
            if (kind == Sight.Kind.WATER || kind == Sight.Kind.LAVA) {
                if (world.air(x, y, z)) return true;
                continue;
            }
            if (!world.fluidEmpty(x, y, z) && kind == Sight.Kind.OBSIDIAN && world.water(x, y, z)) return true;
            if (world.fluidEmpty(x, y, z) && (world.air(x, y, z) || !world.opaqueFullCube(x, y, z))) return true;
        }
        return false;
    }

    /** A world whose every block answers each question by its own seeded bit; some columns not loaded. */
    private record Noise(long seed) implements SightWorld {
        private boolean bit(int x, int y, int z, int which) {
            long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L) ^ (which * 0x27D4EB2F165667C5L);
            h ^= h >>> 33;
            h *= 0xFF51AFD7ED558CCDL;
            h ^= h >>> 33;
            return (h & 3) != 0 ? (h & 4) != 0 : (h & 8) != 0;
        }

        @Override public boolean inLoadedChunk(int x, int y, int z) { return Math.floorMod(x >> 4, 7) != 3; }
        @Override public boolean columnLoaded(int chunkX, int chunkZ) { return Math.floorMod(chunkX, 7) != 3; }
        @Override public boolean sectionLoaded(int sx, int sy, int sz) { return true; }
        @Override public boolean sectionOfInterest(int sx, int sy, int sz) { return true; }
        @Override public Sight.Kind kind(int x, int y, int z) { return null; }
        @Override public boolean air(int x, int y, int z) { return bit(x, y, z, 1); }
        @Override public boolean fluidEmpty(int x, int y, int z) { return bit(x, y, z, 2); }
        @Override public boolean water(int x, int y, int z) { return bit(x, y, z, 3); }
        @Override public boolean opaqueFullCube(int x, int y, int z) { return bit(x, y, z, 4); }
        @Override public boolean log(int x, int y, int z) { return false; }
        @Override public boolean leaves(int x, int y, int z) { return false; }
        @Override public boolean collisionEmpty(int x, int y, int z) { return true; }
        @Override public boolean built(int x, int y, int z) { return false; }
        @Override public int seaLevel() { return 63; }
        @Override public int skyLight(int x, int y, int z) { return 15; }
        @Override public int motionTop(int x, int z) { return 64; }
        @Override public float fluidHeight(int x, int y, int z) { return 0.9f; }
        @Override public Cell ray(double ax, double ay, double az, double bx, double by, double bz, boolean fluids) { return null; }
    }

    @Test
    void readingEachSideOnceDecidesExactlyAsReadingItsFourAnswersDid() {
        int cells = 0, exposed = 0;
        for (long seed : new long[] {1L, 101L, 20261030L}) {
            var world = new Noise(seed);
            for (int x = -24; x < 24; x++) for (int y = -4; y < 4; y++) for (int z = -24; z < 24; z++) {
                var pos = new Cell(x, y, z);
                for (Sight.Kind kind : Sight.Kind.values()) {
                    boolean before = exposedBefore(world, pos, kind);
                    assertEquals(before, Sight.exposed(world, pos, kind), () -> "exposed at " + pos + " for " + kind);
                    cells++;
                    if (before) exposed++;
                }
            }
        }
        // Both answers met many times over: the comparison is not of a world where nothing, or everything, shows.
        assertTrue(exposed > cells / 100 && cells - exposed > cells / 100, exposed + " exposed of " + cells);
    }

    @Test
    void theDefaultFaceIsTheFourAnswersTogether() {
        var world = new Noise(7L);
        for (int x = -16; x < 16; x++) for (int z = -16; z < 16; z++) {
            int face = world.face(x, 0, z);
            boolean dry = world.fluidEmpty(x, 0, z);
            assertEquals(!dry && world.water(x, 0, z), face == SightWorld.FACE_WATER);
            assertEquals(!dry && !world.water(x, 0, z), face == SightWorld.FACE_FLUID);
            assertEquals(dry && world.air(x, 0, z), face == SightWorld.FACE_AIR);
            assertEquals(dry && !world.air(x, 0, z) && !world.opaqueFullCube(x, 0, z), face == SightWorld.FACE_OPEN);
            assertEquals(dry && !world.air(x, 0, z) && world.opaqueFullCube(x, 0, z), face == SightWorld.FACE_OPAQUE);
        }
    }
}
