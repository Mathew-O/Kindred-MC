package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * In plain terms: a player that has been at a portal deep down remembers the way it came by and the way it left by, and can go back
 * down either, rather than dig a new one.
 *
 * Technical: pure (F-25c6k50). For each of the last {@value #PORTALS} portals, two ways of at most {@value #CELLS} cells it stood in, each from its far end down to
 * the portal's foot, as {@link WayBack} finds the shortest over what it walked. A fall of more than {@value WayBack#STEP_DOWN} blocks on it, or a rise no step takes, is no part of
 * one. Kept past a death, not saved. A way found cut is dropped for good. Not safe for more than one thread.
 */
public final class KnownWays {
    public static final int PORTALS = 4, CELLS = 600;
    /** A way is offered from no further than this from one of its cells. */
    public static final int WITHIN = 64;
    /** Or from no further than this from its far end, where it came out or went in, and no further along x or z than a walk is looked for (F-25c6k53). */
    public static final int FAR_END = 128, LOOKED = 96;
    /** Two feet cells of one portal lie no further apart than this. */
    private static final int SAME = 3;
    /** So many joins are closed in looking for a way without a fall or a rise too steep. */
    private static final int ROUND = 8;
    /** Two cells one after the other further apart than this were not walked between: it was set elsewhere, or came through a portal. */
    private static final int GAP = 6;

    /** The way it came to the portal by, or the one it left by. */
    public enum End { CAME, LEFT }

    /** A way to {@code portal}: its cells from the far end to the portal's foot. */
    public record Way(Cell portal, End end, List<Cell> cells) { }

    private final LinkedHashMap<Cell, Map<End, Way>> ways = new LinkedHashMap<>();

    /**
     * The way down over {@code walked}, whose first cell is the portal's foot and whose last is the far end: each cell one it stood in. Empty with none that can be walked, or a longer one
     * than is kept.
     */
    public static List<Cell> down(List<Cell> walked, Map<Cell, WayBack.Footing> footing) {
        if (walked.size() < 2) return List.of();
        // What bore it at the far end is known: a cell it was only in the air in begins no way.
        int far = walked.size();
        while (far > 1 && footing.get(walked.get(far - 1)) == null) far--;
        if (far < 2) return List.of();
        walked = walked.subList(0, far);
        var closed = new HashSet<WayBack.Join>();
        for (int i = 1; i < far; i++) if (walked.get(i - 1).squaredDistance(walked.get(i)) > GAP * GAP) closed.add(new WayBack.Join(walked.get(i - 1), walked.get(i)));
        for (int i = 0; i <= ROUND; i++) {
            List<Cell> way = WayBack.shortest(walked, closed);
            if (way.size() < 2) return List.of();
            int bad = WayBack.tooDeep(way, footing);
            var rise = bad < 0 ? WayBack.tooSteep(way, footing) : null;
            if (rise != null) bad = rise.at();
            if (bad < 0) return way.size() > CELLS ? List.of() : way;
            closed.add(new WayBack.Join(way.get(bad), way.get(bad + 1)));
        }
        return List.of();
    }

    /** Keeps {@code cells} as the way to {@code portal}, in place of the one of its kind; the portal longest not kept for is let go. */
    public Way keep(Cell portal, End end, List<Cell> cells) {
        Cell key = keyOf(portal).orElse(portal);
        var of = ways.remove(key);
        if (of == null) of = new EnumMap<>(End.class);
        Way way = new Way(key, end, List.copyOf(cells));
        of.put(end, way);
        ways.put(key, of);
        if (ways.size() > PORTALS) ways.remove(ways.keySet().iterator().next());
        return way;
    }

    /** {@code way} was found cut: gone for good. */
    public void drop(Way way) {
        var of = ways.get(way.portal());
        if (of != null && way.equals(of.get(way.end()))) of.remove(way.end());
    }

    public Collection<Way> to(Cell portal) { return keyOf(portal).map(key -> List.copyOf(ways.get(key).values())).orElse(List.of()); }

    /** Of the ways to {@code portal} that may be taken, the one soonest at it from {@code feet}: over the land to its nearest cell, and down it. */
    public Optional<Way> nearest(Cell portal, Cell feet, Predicate<Way> may) {
        Way best = null;
        double least = Double.MAX_VALUE;
        for (Way way : to(portal)) {
            int at = nearestCell(way.cells(), feet);
            double off = Math.sqrt(way.cells().get(at).squaredDistance(feet)), all = off * 1.5 + way.cells().size() - at;
            if (off <= WITHIN && all < least && may.test(way)) {
                best = way;
                least = all;
            }
        }
        return Optional.ofNullable(best);
    }

    /** The ways to {@code portal} that a walk from {@code feet} may be looked for to (F-25c6k53): near enough to one of its cells, or to its far end. */
    public List<Way> around(Cell portal, Cell feet, Predicate<Way> may) {
        return to(portal).stream().filter(way -> way.cells().get(nearestCell(way.cells(), feet)).squaredDistance(feet) <= (long) WITHIN * WITHIN
                || farEndWithin(way, feet)).filter(may).toList();
    }

    public static boolean farEndWithin(Way way, Cell feet) {
        Cell end = way.cells().getFirst();
        return end.squaredDistance(feet) <= (long) FAR_END * FAR_END && Math.abs(end.x() - feet.x()) <= LOOKED && Math.abs(end.z() - feet.z()) <= LOOKED;
    }

    /** Where along {@code way} it is nearest {@code feet}; of two as near, the further along. */
    public static int nearestCell(List<Cell> way, Cell feet) {
        int at = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < way.size(); i++) {
            double d = way.get(i).squaredDistance(feet);
            if (d <= least) {
                least = d;
                at = i;
            }
        }
        return at;
    }

    private Optional<Cell> keyOf(Cell portal) {
        return ways.keySet().stream().filter(key -> key.squaredDistance(portal) <= (long) SAME * SAME).findFirst();
    }
}
