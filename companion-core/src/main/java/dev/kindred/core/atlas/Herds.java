package dev.kindred.core.atlas;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * In plain terms: where a player saw animals it could eat, so that it can go back there when it is hungry, as a person
 * would. It remembers the place, what kind, how many and when; never the animals themselves, so it cannot know where they
 * have gone since. A place it finds bare is struck off.
 *
 * Technical: F-25c4ey. Pure, and part of the {@link Atlas}, saved with it. On e40c14 84 of 91 errands hurt and out of food
 * began within 200 blocks of a place the player had walked up to an animal earlier, all 23 that ended in its death among
 * them, and none knew of one: a sighting was kept a minute. Sightings within {@link #TOGETHER} blocks of each other are one
 * place, the latest one's; at most {@link #MAX}, the longest unseen dropped first.
 */
public final class Herds {
    public static final int TOGETHER = 16, MAX = 64;

    /** A place it saw animals at: where, the kind it saw most of, how many grown ones, and when. */
    public record Herd(Atlas.Place at, String kind, int grown, long seen) { }

    private final List<Herd> herds = new ArrayList<>();

    /** It saw {@code grown} grown {@code kind} at a place: one place with any near it, as it saw it last. */
    public void saw(Atlas.Place at, String kind, int grown, long time) {
        Objects.requireNonNull(at);
        Objects.requireNonNull(kind);
        if (grown <= 0) return;
        herds.removeIf(herd -> together(herd.at(), at));
        herds.add(new Herd(at, kind, grown, time));
        while (herds.size() > MAX) herds.remove(herds.stream().min(java.util.Comparator.comparingLong(Herd::seen)).orElseThrow());
    }

    /** It stood at the place with the ground round it in view and saw none, or ate the last of them. */
    public boolean bare(Herd herd) { return herds.remove(herd); }

    /** The nearest place in {@code from}'s dimension within {@code within} blocks across that {@code wanted} takes. */
    public Optional<Herd> nearest(Atlas.Place from, int within, Predicate<Herd> wanted) {
        Herd best = null;
        for (Herd herd : herds) {
            if (!herd.at().dimension().equals(from.dimension()) || herd.at().flatDistance(from) > within || !wanted.test(herd)) continue;
            if (best == null || herd.at().flatDistance(from) < best.at().flatDistance(from)) best = herd;
        }
        return Optional.ofNullable(best);
    }

    /** Every place, the oldest entry first. */
    public List<Herd> all() { return List.copyOf(herds); }

    private static boolean together(Atlas.Place a, Atlas.Place b) {
        return a.dimension().equals(b.dimension()) && a.flatDistance(b) <= TOGETHER;
    }

    /** Places as a save kept them; none in an older save, and rows it cannot read left out. */
    void restore(List<Herd> kept) {
        if (kept == null) return;
        for (Herd herd : kept) {
            if (herd != null && herd.at() != null && herd.kind() != null && herd.at().dimension() != null) saw(herd.at(), herd.kind(), herd.grown(), herd.seen());
        }
    }
}
