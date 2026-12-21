package dev.kindred.core.route;

import java.util.ArrayDeque;
import java.util.HashSet;

/**
 * F-25c6q2: enclosed below its rim. A pit, quarry or unfinished stair the player dug, open to the sky, whose floor at its
 * feet's level has no way off it: every cell beside that floor is a wall at head height (two and more over the floor),
 * with no step up of one and no step down. No walk gets out of it, and it is not "underground", so the last resort's
 * climb was never asked for and the goal waited at the bottom (F-25c6q's fixture, 3 of 20). Geometry alone: a walk refused
 * from level ground (to a target across water, behind a cliff) is not a pit and starts no climb.
 *
 * The floor is filled from the feet up to {@link #SPAN} by {@link #SPAN} (81 cells at most), and only when the goal's last
 * resort is reached, never each tick. A quarry wider than that reads as open: out of scope. Any step down counts as a way
 * off, so a quarry with a hole one deep in its floor reads as open too (conservative, and on record in RimTest).
 */
public final class Rim {
    private Rim() { }

    /** The widest floor, along x or z, that is still judged: 9, so 81 cells at most. */
    public static final int SPAN = 9;

    /** The blocks the fill reads, at a cell. */
    public interface Ground {
        /** Solid at head height there: no step in. */
        boolean wall(int x, int y, int z);

        /** A stand with its feet there: a floor under it, feet and head clear. */
        boolean stand(int x, int y, int z);
    }

    /**
     * Whether the player at {@code feet} stands on a floor enclosed below its rim.
     *
     * @param skyLight the dimension has a sky (the Nether has none, and no surface to climb to)
     * @param skyOpen open sky over its head
     */
    public static boolean enclosedBelowRim(boolean skyLight, boolean skyOpen, Cell feet, Ground ground) {
        if (!skyLight || !skyOpen) return false;
        int y = feet.y();
        var seen = new HashSet<Long>();
        var open = new ArrayDeque<int[]>();
        open.add(new int[] {feet.x(), feet.z()});
        seen.add(key(feet.x(), feet.z()));
        int minX = feet.x(), maxX = feet.x(), minZ = feet.z(), maxZ = feet.z();
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            int[] at = open.poll();
            for (int[] side : sides) {
                int x = at[0] + side[0], z = at[1] + side[1];
                if (seen.contains(key(x, z))) continue;
                if (ground.stand(x, y, z)) {
                    seen.add(key(x, z));
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
                    if (maxX - minX + 1 > SPAN || maxZ - minZ + 1 > SPAN) return false;
                    open.add(new int[] {x, z});
                } else if (!ground.wall(x, y + 1, z)) {
                    return false; // a step up of one, or down: a way off the floor
                }
            }
        }
        return true;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }
}
