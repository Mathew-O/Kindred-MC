package dev.kindred.core.route;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * In plain terms: the places a player has given up on for now, as a person gives up on ore it cannot get to: the
 * exact block for a while, and, when a walk to it found no way, the column round it too, until the player has moved
 * well away. Each failure at the same place gives it up for longer.
 *
 * Technical: The campaign's set-aside ledger (F-35e, ported from {@code PortalRunCampaign}'s {@code avoid},
 * {@code unreachable} and {@code blocked}): cells keyed by {@link Cell#asLong()}, each with the tick its setting aside
 * ends, and, for the column round an unreachable target, the feet it was given up from. Not thread-safe: one player's
 * decisions use it, on one thread.
 */
public final class SetAside {
    private final Map<Long, Long> blockedUntil = new HashMap<>();
    /**
     * Those of them set aside for a refusal, and until when; the rest were only climbed from ({@link #leftBehind}), not to be
     * stepped back down into (F-25c6k23).
     */
    private final Map<Long, Long> refusedUntil = new HashMap<>();
    /** Columns round a target no walk reached: skipped until the back-off ends and the player has moved off. */
    private final Map<Long, Long> unreachableUntil = new HashMap<>();
    /** Where the player stood when each column was given up. */
    private final Map<Long, Cell> unreachableFrom = new HashMap<>();
    private final Map<Long, Integer> failures = new HashMap<>();

    /**
     * Skips a target that failed. Repeat failures at the same place back off longer, so a fast-ticking server
     * cannot make the player cycle through the same few unreachable targets: 2,400 ticks, doubled for each failure
     * there up to the sixth. With {@code column}, the cells round it too (a block each way and six up and down; with
     * {@code pool}, six each way and two up and down, the part of a pool round it), until the player at {@code feet}
     * has moved well away.
     */
    public void avoid(Cell pos, boolean column, boolean pool, long tick, Cell feet) {
        int count = failures.merge(pos.asLong(), 1, Integer::sum);
        long until = tick + (2400L << Math.min(count - 1, 5));
        blockedUntil.merge(pos.asLong(), until, Math::max); // The exact target, whatever kind it was.
        refusedUntil.merge(pos.asLong(), until, Math::max);
        told(pos.asLong(), until, "avoid (failure " + count + ")");
        if (!column) return;
        int across = pool ? 6 : 1, up = pool ? 2 : 6;
        for (int dy = -up; dy <= up; dy++) for (int dx = -across; dx <= across; dx++) for (int dz = -across; dz <= across; dz++) {
            long key = pos.add(dx, dy, dz).asLong();
            unreachableUntil.merge(key, until, Math::max);
            unreachableFrom.put(key, feet);
        }
    }

    /** Skipped until its back-off ends and the player at {@code feet} has moved well away from where the walk failed. */
    public boolean unreachable(Cell pos, long now, Cell feet) {
        Long until = unreachableUntil.get(pos.asLong());
        if (until == null) return false;
        Cell from = unreachableFrom.get(pos.asLong());
        return until > now || from != null && from.squaredDistance(feet) < 8 * 8;
    }

    /**
     * Forgets every column given up from where {@code from} holds, and the target set aside with it at the same cell: walks
     * refused against ground since changed by the player's own hand (F-25c6q2: the stair it cut out of its own pit). The
     * failure counts are kept, so a walk refused again backs off as long as before. Returns how many cells it forgot.
     */
    public int forgetFrom(Predicate<Cell> from) {
        int forgotten = 0;
        var keys = unreachableFrom.entrySet().iterator();
        while (keys.hasNext()) {
            var entry = keys.next();
            if (entry.getValue() == null || !from.test(entry.getValue())) continue;
            keys.remove();
            unreachableUntil.remove(entry.getKey());
            blockedUntil.remove(entry.getKey());
            refusedUntil.remove(entry.getKey());
            forgotten++;
        }
        return forgotten;
    }

    /** Whether the cell with key {@code key} is set aside at {@code now}. */
    public boolean blocked(long key, long now) {
        Long until = blockedUntil.get(key);
        return until != null && until > now;
    }

    /**
     * Whether the cell with key {@code key} is set aside at {@code now} for a refusal, a walk or a step there that did not go,
     * and not only as one climbed from (F-25c6k23): what a step up to it, or a walk along its level, asks.
     */
    public boolean refused(long key, long now) {
        Long until = refusedUntil.get(key);
        return until != null && until > now && blocked(key, now);
    }

    /** The cell with key {@code key} set aside until {@code until} at least. */
    public void until(long key, long until) {
        blockedUntil.merge(key, until, Math::max);
        refusedUntil.merge(key, until, Math::max);
        told(key, until, "until");
    }

    /**
     * The cell with key {@code key}, stood in and climbed on from, set aside until {@code until} at least so that it is not stepped
     * back down into; not {@link #refused} for it. In e40c14 505 Echo, walked back down its pit again and again, was refused every
     * step up out of it for having climbed them: 104 minutes at its foot (F-25c6k23).
     */
    public void leftBehind(long key, long until) {
        blockedUntil.merge(key, until, Math::max);
        told(key, until, "left behind");
    }

    /** The cell with key {@code key} set aside until {@code until}, whatever it was set aside until before. */
    public void put(long key, long until) {
        blockedUntil.put(key, until);
        refusedUntil.put(key, until);
        told(key, until, "put");
    }

    /**
     * The cell with key {@code key} no longer set aside, its failures counted as {@code failed}: what a walk of the player's
     * own early move left there, taken back as that move ends (F-25c4fp).
     */
    public void reopen(long key, int failed) {
        blockedUntil.remove(key);
        if (failed > 0) failures.put(key, failed);
        else failures.remove(key);
    }

    /** Told of each cell set aside, its key, until when and by which call (F-22c135i1, log only). */
    public interface Written {
        void wrote(long key, long until, String how);
    }

    private Written written;

    /** Listens for each cell set aside (F-22c135i1, log only); none by default. */
    public void onWrite(Written listener) { written = listener; }

    private void told(long key, long until, String how) {
        if (written != null) written.wrote(key, until, how);
    }

    /** The cells set aside and until when, read-only: for a replay's copy of the goal's memory (F-27a). */
    public Map<Long, Long> blockedUntil() { return Collections.unmodifiableMap(blockedUntil); }

    /** The failures counted at each cell, read-only (F-27a). */
    public Map<Long, Integer> failures() { return Collections.unmodifiableMap(failures); }

    /** The columns' cells given up as unreachable and until when, read-only (F-27a). */
    public Map<Long, Long> unreachableUntil() { return Collections.unmodifiableMap(unreachableUntil); }

    /** Where the player stood when the cell with key {@code key} was given up as unreachable, or null (F-27a). */
    public Cell unreachableFrom(long key) { return unreachableFrom.get(key); }

    /** A replay's count of failures at the cell with key {@code key}, restored (F-27a). */
    public void failures(long key, int count) { failures.put(key, count); }

    /** A replay's unreachable cell restored (F-27a): until {@code until} at least, given up from {@code from} if known. */
    public void unreachable(long key, long until, Cell from) {
        unreachableUntil.merge(key, until, Math::max);
        if (from != null) unreachableFrom.put(key, from);
    }

    /** Everything set aside looked at afresh: the cells, the columns and the failure counts. */
    public void clear() {
        blockedUntil.clear();
        refusedUntil.clear();
        unreachableUntil.clear();
        unreachableFrom.clear();
        failures.clear();
    }
}
