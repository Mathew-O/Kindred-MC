package dev.kindred.core.route;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * In plain terms: which side of which block a player sets its own against: one it can see, if there is one.
 *
 * Technical: F-22c242. The faces come in the order they were always tried in; the first in sight is taken, and with none in sight the first of all, as
 * before, so that no hole is left open for want of one. Beside the choice, a tally for the row's mark, which decides nothing: of the blocks set against
 * another face than before, how many were refused, went in elsewhere than asked, or were gone {@value #LOOKED_AT_AFTER} ticks later.
 */
public final class SeenFaces<F> {
    static final int LOOKED_AT_AFTER = 100;
    private static final int OFFERS_KEPT = 32;

    /** The face taken; {@code before} the one that would have been, out of sight, or null where they are the same. */
    public record Choice<F>(F face, F before) { }

    public static <F> Optional<Choice<F>> choose(List<F> faces, Predicate<F> inSight) {
        if (faces.isEmpty()) return Optional.empty();
        F first = faces.getFirst();
        if (inSight.test(first)) return Optional.of(new Choice<>(first, null));
        for (F face : faces.subList(1, faces.size())) if (inSight.test(face)) return Optional.of(new Choice<>(face, first));
        return Optional.of(new Choice<>(first, null));
    }

    private final Map<Cell, Choice<F>> offered = new LinkedHashMap<>() {
        @Override protected boolean removeEldestEntry(Map.Entry<Cell, Choice<F>> eldest) { return size() > OFFERS_KEPT; }
    };
    /** Those set, each with when it is looked at again. */
    private final Map<Cell, Long> standing = new LinkedHashMap<>();
    private final Set<String> said = new HashSet<>();
    private Cell begun;
    private int set, refused, elsewhere, gone, toldAt;
    private String toldAs = "";

    /** A block for {@code cell} given out so: remembered if its face is another than before. */
    public void offered(Cell cell, Choice<F> choice) {
        offered.remove(cell);
        if (choice.before() != null) offered.put(cell, choice);
    }

    /** A block begun for {@code cell} against {@code face}: that choice, if it is one of these and the first of {@code kind} in this game. */
    public Optional<Choice<F>> begun(Cell cell, F face, String kind) {
        begun = null;
        Choice<F> choice = offered.get(cell);
        if (choice == null || !choice.face().equals(face)) return Optional.empty();
        begun = cell;
        return said.add(kind) ? Optional.of(choice) : Optional.empty();
    }

    /** That block ended at {@code now}: set or refused, and whether a block stands in its cell. */
    public void ended(Cell cell, boolean completed, boolean stands, long now) {
        if (!cell.equals(begun)) return;
        begun = null;
        set++;
        if (!completed) refused++;
        else if (!stands) elsewhere++;
        else standing.put(cell, now + LOOKED_AT_AFTER);
    }

    /** Broken off, by a mob say: neither set nor refused. */
    public void brokenOff() { begun = null; }

    /** Its own break of {@code cell} begun: what is gone there is its own doing. */
    public void opened(Cell cell) { standing.remove(cell); }

    /** The blocks due looked at again; {@code stands} empty where the ground isn't there to look at. */
    public void look(long now, java.util.function.Function<Cell, Optional<Boolean>> stands) {
        if (standing.isEmpty()) return;
        standing.entrySet().removeIf(due -> {
            if (now < due.getValue()) return false;
            if (!stands.apply(due.getKey()).orElse(true)) gone++;
            return true;
        });
    }

    /** The sums as {@code goal} becomes what the player is about: empty while it is the same, or none was set since. */
    public Optional<String> sums(String goal) {
        if (goal.equals(toldAs)) return Optional.empty();
        toldAs = goal;
        if (set == toldAt) return Optional.empty();
        toldAt = set;
        return Optional.of(set + " blocks set against a face in sight in place of one it couldn't see: " + refused + " refused, " + elsewhere + " set elsewhere than asked, "
                + gone + " gone " + LOOKED_AT_AFTER + " ticks later");
    }
}
