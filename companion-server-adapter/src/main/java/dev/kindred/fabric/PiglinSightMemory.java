package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * In plain terms (F-25c6p2 (ii)): a piglin it has seen and lost sight of is remembered where it last saw it. It forgets that
 * piglin once it can see the spot and every block around it with no piglin there, once it sees the piglin dead, or once it
 * has gone {@link #CAP} ticks without seeing it. Only what it saw: a piglin it never looked at is never remembered.
 *
 * Technical: pure, one per player body. The world's side, which piglins its eyes see and whether a spot's patch is in
 * sight and empty, is {@link PiglinSight}'s. A sighting keeps the follow range the piglin had when last seen.
 */
final class PiglinSightMemory {
    /** Ticks unseen before a remembered piglin is forgotten in any case. */
    static final int CAP = 600;

    /** Where it last saw one piglin, with its follow range, and when. */
    record Sighting(UUID id, double x, double y, double z, double range, long seenAt) {
        double[] asPerceived() { return new double[] {x, y, z, range}; }
    }

    /** One piglin let go, and why: its patch seen empty, seen dead, or unseen {@link #CAP} ticks. */
    record Forgotten(Sighting sighting, String why) { }

    private final Map<UUID, Sighting> sightings = new LinkedHashMap<>();
    /** The tick the memory was last brought up to date. */
    long updatedAt = -1_000;

    /** It sees {@code id} now, at x, y, z, with this follow range. */
    void seen(UUID id, double x, double y, double z, double range, long now) {
        sightings.put(id, new Sighting(id, x, y, z, range, now));
    }

    /** It sees {@code id} dead: nothing more to keep clear of. */
    Forgotten seenDead(UUID id) {
        Sighting gone = sightings.remove(id);
        return gone == null ? null : new Forgotten(gone, "seen dead");
    }

    /**
     * Lets go of the piglins not seen now ({@code seenNow}): one whose spot's patch {@code patchSeenEmpty} reads as all in
     * sight with no piglin there, and any unseen for {@link #CAP} ticks.
     */
    List<Forgotten> refresh(long now, Set<UUID> seenNow, Predicate<Sighting> patchSeenEmpty) {
        var out = new ArrayList<Forgotten>();
        for (var it = sightings.values().iterator(); it.hasNext(); ) {
            Sighting s = it.next();
            if (seenNow.contains(s.id())) continue;
            if (now - s.seenAt() >= CAP) {
                it.remove();
                out.add(new Forgotten(s, "unseen " + CAP + " ticks"));
            } else if (patchSeenEmpty.test(s)) {
                it.remove();
                out.add(new Forgotten(s, "its spot seen empty"));
            }
        }
        return out;
    }

    /** The piglins remembered and not seen now, as {x, y, z, follow range}. */
    List<double[]> rememberedUnseen(Set<UUID> seenNow) {
        var out = new ArrayList<double[]>();
        for (Sighting s : sightings.values()) if (!seenNow.contains(s.id())) out.add(s.asPerceived());
        return out;
    }

    /** Every piglin it holds, seen now or remembered. */
    List<Sighting> all() { return List.copyOf(sightings.values()); }

    void clear() { sightings.clear(); }

    /** The world about a remembered spot, as its eyes read it. */
    interface Patch {
        /** Room for a piglin in the cell: no block fills it. */
        boolean room(int x, int y, int z);
        /** The cell's middle in sight from its eyes. */
        boolean inSight(int x, int y, int z);
        /** A piglin it sees in the cell, or a block up or down. */
        boolean piglinAt(int x, int y, int z);
    }

    /**
     * The spot at x, y, z and the eight cells around it at its height all seen empty: each with room for a piglin in
     * sight with no piglin there; a cell with no room counts as seen. One out of sight (under a rim, round a corner) keeps
     * the piglin remembered.
     */
    static boolean patchSeenEmpty(int x, int y, int z, Patch patch) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!patch.room(x + dx, y, z + dz)) continue;
            if (!patch.inSight(x + dx, y, z + dz) || patch.piglinAt(x + dx, y, z + dz)) return false;
        }
        return true;
    }
}
