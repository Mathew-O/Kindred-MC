package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: the few beds a player set down itself for a night and has not taken back up. Waking at one of these it may
 * take it along; at any other bed, a person's or a base's, it does nothing.
 *
 * Technical: F-25c6k8, part b. Pure, on the game thread. Kept in the player's memory of the world, so nothing is known of a
 * bed until that has been read ({@link #loaded}); beds noted before then are kept with those read. At most {@value #MOST},
 * the oldest out first. A bed is known by its dimension, its head's cell and its kind (its colour).
 */
public final class NightBeds {
    public static final int MOST = 8;

    public record Bed(String dimension, Cell head, String kind) { }

    private final List<Bed> beds = new ArrayList<>();
    private boolean loaded;
    private int revision;

    public void noted(Bed bed) {
        if (!beds.isEmpty() && beds.getLast().equals(bed)) return;
        beds.removeIf(old -> at(old, bed.dimension(), bed.head()));
        beds.add(bed);
        trim();
        revision++;
    }

    /** Taken back up, or no bed there any more. */
    public void struck(String dimension, Cell head) {
        if (beds.removeIf(old -> at(old, dimension, head))) revision++;
    }

    /** What was kept from before, read: older than any noted since. */
    public void loaded(List<Bed> kept) {
        var since = List.copyOf(beds);
        beds.clear();
        for (var bed : kept) {
            if (bed == null || bed.dimension() == null || bed.head() == null || bed.kind() == null) continue;
            if (since.stream().noneMatch(now -> at(now, bed.dimension(), bed.head()))) beds.add(bed);
        }
        beds.addAll(since);
        trim();
        loaded = true;
        if (!since.isEmpty()) revision++;
    }

    public boolean isLoaded() { return loaded; }

    /** Whether the bed of this kind standing there is one it set down for a night. Never before its notes are read. */
    public boolean knows(String dimension, Cell head, String kind) {
        return loaded && beds.contains(new Bed(dimension, head, kind));
    }

    public List<Bed> kept() { return List.copyOf(beds); }

    /** Goes up with every change, for its keeper to save by. */
    public int revision() { return revision; }

    private void trim() { while (beds.size() > MOST) beds.removeFirst(); }

    private static boolean at(Bed bed, String dimension, Cell head) { return bed.dimension().equals(dimension) && bed.head().equals(head); }
}
