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

    /** Misses after which an unseen chunk is left out: it went for it twice, and its way ended with it still unseen. */
    static final int MISSES = 2;
    /** How long a chunk is left out: two of the watchdog's clocks. */
    static final long LEFT_OUT = 7_200;
    /** Two ways that end this soon after each other are one try: a pass can try every way from one spot. */
    static final long ONE_TRY = 100;

    /** An unseen chunk's misses, when the last was, and until when it is left out (0: it is not). */
    private record Miss(int count, long last, long until) { }
    private final java.util.Map<Long, Miss> missed = new java.util.HashMap<>();
    /** {@link #missed} as this pass began, for {@link #boxedIn}. */
    private final java.util.Map<Long, Miss> before = new java.util.HashMap<>();
    /** The unseen chunks it took its present way for. */
    private final Set<Long> wanted = new HashSet<>();
    /** Of those, the one it was only on its way toward, past its reach: with none counted that way, the nearest it knows of. */
    private Long nearing;
    /** How far off that one was when it took the way. */
    private double nearingOff;
    /** The chunks the last {@link #leave} left out, for its line. */
    private final java.util.List<Long> justLeftOut = new java.util.ArrayList<>();
    private long now;

    void clear() {
        seen.clear();
        frontier.clear();
        missed.clear();
        before.clear();
        wanted.clear();
        nearing = null;
    }

    /** A pass at {@code tick}: the chunks whose time is up count again. */
    void pass(long tick) {
        now = tick;
        missed.values().removeIf(m -> m.until() != 0 && now >= m.until());
        neverNone();
        before.clear();
        before.putAll(missed);
    }

    /**
     * This pass found no way on in any direction: the misses it counted are taken back. It says the place is tight, nothing
     * of the ground beyond: boxed in, it passes once a second, and five seconds of it would leave out all it knows of near.
     */
    void boxedIn() {
        missed.clear();
        missed.putAll(before);
    }

    /** With every unseen chunk left out, the one missed longest ago counts again, so there is always one to go for. */
    private void neverNone() {
        if (frontier.isEmpty() || frontier.stream().anyMatch(this::counts)) return;
        frontier.stream().min(java.util.Comparator.comparingLong((Long k) -> missed.get(k).last()).thenComparing(k -> k)).ifPresent(k -> {
            Miss m = missed.get(k);
            missed.put(k, new Miss(MISSES - 1, m.last(), 0));
        });
    }

    private boolean counts(long k) {
        Miss m = missed.get(k);
        return m == null || m.until() == 0;
    }

    /**
     * It takes the way {@code (ox, oz)} from the block {@code (fx, fz)}: for the unseen chunks counted that way, or with none, the
     * nearest, if that lies that way at all: a way tried at a dead end, off to the side of it, does not go for it.
     */
    void take(int fx, int fz, int ox, int oz, double reach) {
        wanted.clear();
        nearing = null;
        for (long k : frontier) if (counts(k) && isToward(k, fx, fz, ox, oz, reach)) wanted.add(k);
        if (wanted.isEmpty()) {
            int[] nearest = nearest(fx, fz);
            long k = nearest == null ? 0 : key(chunk(nearest[0]), chunk(nearest[1]));
            if (nearest != null && isToward(k, fx, fz, ox, oz, Double.MAX_VALUE)) {
                wanted.add(k);
                nearing = k;
                nearingOff = Math.hypot(nearest[0] - fx, nearest[1] - fz);
            }
        }
    }

    /**
     * From the block {@code (fx, fz)} it turns to {@code (ox, oz)}, toward the very ground it was nearing: got nearer, not
     * missed. Only if it is nearer than when it took the way: else the way did not serve, and it is a miss as any other.
     */
    void turnsToward(int fx, int fz, int ox, int oz) {
        if (nearing != null && isToward(nearing, fx, fz, ox, oz, Double.MAX_VALUE)
                && Math.hypot(centre(chunkX(nearing)) - fx, centre(chunkZ(nearing)) - fz) < nearingOff) wanted.remove(nearing);
    }

    /**
     * It leaves the way it took. {@code ended}: the way ended by itself (no way on, seen out, its patience up), and each
     * chunk it was taken for and has still not seen is a miss; left for anything else (a fight, a meal, the night, a rescue,
     * the lava sea), none is. Returns how many chunks are left out from now on that were not.
     */
    int leave(boolean ended) {
        int out = 0;
        justLeftOut.clear();
        if (ended) for (long k : wanted) {
            if (!frontier.contains(k) || !counts(k)) continue;
            Miss m = missed.get(k);
            if (m != null && now - m.last() < ONE_TRY) continue;
            int count = m == null ? 1 : m.count() + 1;
            missed.put(k, new Miss(count, now, count >= MISSES ? now + LEFT_OUT : 0));
            if (count >= MISSES) {
                out++;
                justLeftOut.add(k);
            }
        }
        wanted.clear();
        nearing = null;
        neverNone();
        return out;
    }

    /** Where the chunks the last {@link #leave} left out lie, their centres. */
    String justLeftOutText() {
        return justLeftOut.stream().sorted().map(k -> centre(chunkX(k)) + " " + centre(chunkZ(k))).collect(java.util.stream.Collectors.joining(", "));
    }

    /** How many unseen chunks are left out now. */
    int leftOut() { return (int) frontier.stream().filter(k -> !counts(k)).count(); }

    int seenCount() { return seen.size(); }

    Set<Long> frontier() { return java.util.Collections.unmodifiableSet(frontier); }

    boolean isFrontier(int chunkX, int chunkZ) { return frontier.contains(key(chunkX, chunkZ)); }

    /** The chunk holding the block {@code (x, z)} marked unseen, for the unit test's real cases. */
    void unseenForTest(int x, int z) { frontier.add(key(chunk(x), chunk(z))); }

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
        if (seen.add(k)) {
            frontier.remove(k);
            missed.remove(k);
            before.remove(k);
        }
    }

    /**
     * How many frontier chunks lie in the quarter round the way {@code (ox, oz)} (a unit step along one of the four ways) from
     * the block {@code (fx, fz)}, within {@code reach} blocks of it; those left out ({@link #leave}) aside.
     */
    int toward(int fx, int fz, int ox, int oz, double reach) {
        int n = 0;
        for (long k : frontier) if (counts(k) && isToward(k, fx, fz, ox, oz, reach)) n++;
        return n;
    }

    private static boolean isToward(long k, int fx, int fz, int ox, int oz, double reach) {
        int dx = centre(chunkX(k)) - fx, dz = centre(chunkZ(k)) - fz;
        int along = dx * ox + dz * oz;
        // Across: the way turned a quarter clockwise (east to south, as Minecraft's Direction turns).
        int aside = dx * -oz + dz * ox;
        return along > 0 && Math.abs(aside) <= along && Math.hypot(dx, dz) <= reach;
    }

    /** The frontier chunk nearest the block {@code (fx, fz)}, as its centre {x, z}, those left out aside; null with none. */
    int[] nearest(int fx, int fz) {
        int[] best = null;
        double bestOff = Double.MAX_VALUE;
        for (long k : frontier) {
            if (!counts(k)) continue;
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
