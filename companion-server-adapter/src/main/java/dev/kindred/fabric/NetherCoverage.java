package dev.kindred.fabric;

import java.util.HashSet;
import java.util.Set;

/**
 * What the fortress search has seen of the Nether, by chunk (F-25c6v): the chunks its sight lines passed through, and
 * its frontier, the unseen chunks just past seen open air. Built only from its own sight lines; no world access here,
 * so the bookkeeping is testable on its own.
 */
final class NetherCoverage {
    /** The step along a line at which chunks passed through are marked: half a chunk, so no chunk crossed is missed. */
    private static final double STEP = 8;
    /** How far past a line's end the frontier chunk is taken: the next chunk on. */
    static final double PAST = 16;

    private final Set<Long> seen = new HashSet<>();
    private final Set<Long> frontier = new HashSet<>();

    void clear() {
        seen.clear();
        frontier.clear();
    }

    int seenCount() { return seen.size(); }

    Set<Long> frontier() { return java.util.Collections.unmodifiableSet(frontier); }

    boolean isFrontier(int chunkX, int chunkZ) { return frontier.contains(key(chunkX, chunkZ)); }

    boolean isSeen(int chunkX, int chunkZ) { return seen.contains(key(chunkX, chunkZ)); }

    /**
     * One sight line from {@code (ex, ez)} along the unit {@code (wx, wz)} to {@code (tx, tz)}, where it stopped: at the first
     * block it met, or at its full length. Each chunk it passed through is seen (and so no longer frontier). Only a line that
     * ran its full length in open air ({@code fullLength}) and whose open air carries on {@link #PAST} blocks more
     * ({@code openPast}) marks the chunk that far past its end as frontier, if not yet seen: a line that met a block, or
     * ended short of one, marks nothing beyond. What it saw as rock bounds what it knows.
     */
    void line(double ex, double ez, double tx, double tz, double wx, double wz, boolean fullLength, boolean openPast) {
        double length = Math.hypot(tx - ex, tz - ez);
        double norm = Math.hypot(wx, wz);
        double ux = norm == 0 ? 0 : wx / norm, uz = norm == 0 ? 0 : wz / norm;
        for (double d = 0; d <= length; d += STEP) see(chunk(ex + ux * d), chunk(ez + uz * d));
        see(chunk(tx), chunk(tz));
        if (!fullLength || !openPast) return;
        long beyond = key(chunk(tx + ux * PAST), chunk(tz + uz * PAST));
        if (!seen.contains(beyond)) frontier.add(beyond);
    }

    private void see(int chunkX, int chunkZ) {
        long k = key(chunkX, chunkZ);
        if (seen.add(k)) frontier.remove(k);
    }

    /**
     * How many frontier chunks lie in the quarter round the way {@code (ox, oz)} (a unit step along one of the four ways) from
     * the block {@code (fx, fz)}, within {@code reach} blocks of it.
     */
    int toward(int fx, int fz, int ox, int oz, double reach) {
        int n = 0;
        for (long k : frontier) {
            int dx = centre(chunkX(k)) - fx, dz = centre(chunkZ(k)) - fz;
            int along = dx * ox + dz * oz;
            // Across: the way turned a quarter clockwise (east to south, as Minecraft's Direction turns).
            int aside = dx * -oz + dz * ox;
            if (along > 0 && Math.abs(aside) <= along && Math.hypot(dx, dz) <= reach) n++;
        }
        return n;
    }

    /** The frontier chunk nearest the block {@code (fx, fz)}, as its centre {x, z}, or null with none. */
    int[] nearest(int fx, int fz) {
        int[] best = null;
        double bestOff = Double.MAX_VALUE;
        for (long k : frontier) {
            int x = centre(chunkX(k)), z = centre(chunkZ(k));
            double off = Math.hypot(x - fx, z - fz);
            if (off < bestOff) {
                bestOff = off;
                best = new int[] {x, z};
            }
        }
        return best;
    }

    boolean noFrontier() { return frontier.isEmpty(); }

    /** Whether the frontier chunk nearest the block {@code (fx, fz)} lies ahead along the way {@code (ox, oz)} (F-25c6v1). */
    boolean nearestAhead(int fx, int fz, int ox, int oz) {
        int[] nearest = nearest(fx, fz);
        return nearest != null && (nearest[0] - fx) * ox + (nearest[1] - fz) * oz > 0;
    }

    static int chunk(double block) { return (int) Math.floor(block) >> 4; }

    private static int centre(int chunk) { return (chunk << 4) + 8; }

    static long key(int chunkX, int chunkZ) { return (long) chunkX & 0xFFFFFFFFL | ((long) chunkZ & 0xFFFFFFFFL) << 32; }

    private static int chunkX(long key) { return (int) key; }

    private static int chunkZ(long key) { return (int) (key >>> 32); }
}
