package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: a tally of how often a player goes to gather something it has never had in sight. It decides nothing.
 *
 * Technical: F-22c215, log only. It leans on nothing of {@link Sight}'s rule: told where the eyes were as a place came into memory, it looks for itself as
 * a walk to it or a break of it begins, once from where the player stands and, that failing, once from there. One target is one, however many of its steps
 * begin in a row. In memory alone, {@value #KEPT} places of each kind, the oldest out first; one no longer noted and not in sight now isn't judged.
 */
public final class SeenWatch {
    static final int KEPT = 32_768;
    /** So many places never in sight are told by name. */
    static final int NAMED = 3;

    /** Whether eyes at {@code eye} have an open face of the block in a straight line, or for a log one of its tree. */
    public interface Look {
        boolean sees(double[] eye, Sight.Kind kind, Cell at);
    }

    /** What came of one: in sight now or as it became known; laid bare or set by its own hand; from a teammate or an earlier start; none of it; or no longer noted. */
    public enum Verdict { SEEN, OWN, TOLD, NEVER, UNJUDGED }

    /** {@code eye} null: not by its own eyes. */
    private record Note(double[] eye, boolean own) { }

    private final Map<Sight.Kind, Map<Long, Note>> notes = new java.util.EnumMap<>(Sight.Kind.class);
    private final List<String> named = new ArrayList<>();
    private int walks, never, own, told, unjudged;
    private Cell last;
    private String saidAs = "";
    private int saidWalks;

    /** The four kinds watched. */
    public static boolean watches(Sight.Kind kind) {
        return kind == Sight.Kind.GRAVEL || kind == Sight.Kind.OBSIDIAN || kind == Sight.Kind.STONE || kind == Sight.Kind.LOG;
    }

    /** A place come into memory with the eyes at {@code eye}, or by its own hand; {@code eye} null, by neither: told, or kept from before. */
    public void noted(Sight.Kind kind, Cell at, double[] eye, boolean ownHand) {
        if (!watches(kind)) return;
        var places = notes.computeIfAbsent(kind, k -> new LinkedHashMap<>() {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, Note> eldest) { return size() > KEPT; }
        });
        places.remove(at.asLong());
        places.put(at.asLong(), new Note(eye, ownHand));
    }

    /** Another world: nothing noted holds there. */
    public void forgetPlaces() {
        notes.clear();
        last = null;
    }

    /** A walk to a teammate's find begun. */
    public void told(Cell at) {
        if (at.equals(last)) return;
        last = at;
        walks++;
        told++;
    }

    /** A step toward {@code at}, or its break, begun with the eyes at {@code eye}; empty for one already counted. */
    public java.util.Optional<Verdict> begun(Sight.Kind kind, Cell at, double[] eye, Look look) {
        if (!watches(kind) || at.equals(last)) return java.util.Optional.empty();
        last = at;
        walks++;
        Note note = notes.getOrDefault(kind, Map.of()).get(at.asLong());
        if (look.sees(eye, kind, at) || note != null && note.eye != null && look.sees(note.eye, kind, at)) return java.util.Optional.of(Verdict.SEEN);
        if (note == null) {
            unjudged++;
            return java.util.Optional.of(Verdict.UNJUDGED);
        }
        if (note.own) {
            own++;
            return java.util.Optional.of(Verdict.OWN);
        }
        if (note.eye == null) {
            told++;
            return java.util.Optional.of(Verdict.TOLD);
        }
        never++;
        if (named.size() < NAMED) {
            named.add(kind.name().toLowerCase(java.util.Locale.ROOT) + " " + at.x() + ", " + at.y() + ", " + at.z()
                    + String.format(java.util.Locale.ROOT, " (known from %.0f, %.0f, %.0f)", Math.floor(note.eye[0]), Math.floor(note.eye[1]), Math.floor(note.eye[2])));
        }
        return java.util.Optional.of(Verdict.NEVER);
    }

    /** The sums so far, as {@code goal} becomes what the player is about: empty while it is the same, or nothing was begun since they were last said. */
    public java.util.Optional<String> sums(String goal) {
        if (goal.equals(saidAs)) return java.util.Optional.empty();
        saidAs = goal;
        if (walks == saidWalks) return java.util.Optional.empty();
        saidWalks = walks;
        return java.util.Optional.of(walks + " begun to gravel, obsidian, stone or logs, " + never + " of them to a place never in its sight" + (named.isEmpty() ? "" : ": " + String.join("; ", named))
                + "; " + own + " by its own hand, " + told + " told or kept from before, " + unjudged + " not judged");
    }
}
