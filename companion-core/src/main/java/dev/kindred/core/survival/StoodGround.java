package dev.kindred.core.survival;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * In plain terms: a player looking for animals remembers where it has walked lately, and looks somewhere else first.
 *
 * Technical: F-25c4hv. The ground it stood on under the open, in squares of {@value #SQUARE}, each with the tick it last stood there. A place is new ground when it
 * has stood nowhere within {@value #NEAR} blocks of it for {@value #KEPT} ticks. The Overworld's only, told so by the caller. Not saved: after a restart all
 * ground is new, and its ways go as before this rule. No Minecraft types, no model call. Not safe for more than one thread.
 */
public final class StoodGround {
    public static final int KEPT = 12_000, NEAR = 16;
    static final int SQUARE = 8;
    /** Squares kept before the old ones are let go. */
    private static final int MOST = 4_096;

    private final Map<Long, Long> stood = new HashMap<>();

    public void stood(int x, int z, long tick) {
        if (stood.size() >= MOST) stood.values().removeIf(at -> tick - at > KEPT);
        stood.put(key(Math.floorDiv(x, SQUARE), Math.floorDiv(z, SQUARE)), tick);
    }

    /** How far to each side of a way that could not be walked, and how far along it, its ground counts as stood on. */
    static final int BAND = 24, BEHIND = 56;

    /**
     * A walk from {@code x, z} along {@code dx, dz} to new ground could not be walked: that ground, and what lies behind and beside it, counts as stood on. With the walk's own end alone
     * counted, a few steps to the side the ground behind the same wall was new again, and it went back to the wall time after time.
     */
    public void barred(int x, int z, int dx, int dz, long tick) {
        for (int along = SQUARE; along <= BEHIND; along += SQUARE) for (int across = -BAND; across <= BAND; across += SQUARE) {
            stood(x + dx * along - dz * across, z + dz * along + dx * across, tick);
        }
    }

    /**
     * Whether a walk that ended for {@code why} found no way over the ground, so that {@link #barred} is asked. One cut short, by a mob, a fall, no weapon in hand or
     * its death, says nothing of the ground ahead (44 of 152 such walks in e40c18).
     */
    public static boolean noWay(String why) {
        return why != null && (why.startsWith("No walkable route") || why.startsWith("Route to ") && why.contains(" is blocked"));
    }

    /** Whether it has stood nowhere near {@code x, z} for {@value #KEPT} ticks: by the squares' middles. */
    public boolean isNew(int x, int z, long tick) {
        int reach = NEAR / SQUARE + 1, sx = Math.floorDiv(x, SQUARE), sz = Math.floorDiv(z, SQUARE);
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
            Long at = stood.get(key(sx + dx, sz + dz));
            if (at == null || tick - at > KEPT) continue;
            if (Math.hypot((sx + dx) * SQUARE + SQUARE / 2.0 - x, (sz + dz) * SQUARE + SQUARE / 2.0 - z) <= NEAR) return false;
        }
        return true;
    }

    /**
     * The ways in the order to try them: those that lead to new ground first, else as they are given. Given the way it is on first, it keeps to that while it leads to
     * new ground, and does not go from one new way to another; with none new, nothing is changed.
     */
    public static <W> List<W> order(List<W> ways, Predicate<W> leadsToNew) {
        var ordered = new ArrayList<W>(ways.size());
        for (W way : ways) if (leadsToNew.test(way)) ordered.add(way);
        for (W way : ways) if (!ordered.contains(way)) ordered.add(way);
        return List.copyOf(ordered);
    }

    private static long key(int x, int z) { return (long) x << 32 | z & 0xffff_ffffL; }
}
