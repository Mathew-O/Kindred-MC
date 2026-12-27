package dev.kindred.core.route;

import java.util.Collection;
import java.util.Optional;

/**
 * In plain terms: on its way down to its portal a player may not go nearer a place where mobs beat it. It tunnels aside through
 * its own rock until it is clear of every such place, the shortest way there is, and goes on down from there.
 *
 * Technical: F-25c6k20. Straight along one of the four ways, by columns only. Its own marks as given, nothing of the world.
 */
public final class DangerAside {
    /** Across from a mark that bars a step down. */
    public static final int REACH = 24;
    /** The most cells it goes aside at a time; and how often a dig. */
    public static final int MOST = 26, TIMES = 2;

    /** Along {@code side} for {@code cells}. */
    public record Way(Side side, int cells) { }

    private DangerAside() { }

    /**
     * The fewest cells along one way from {@code feet} to a column more than {@link #REACH} and a cell from every one of
     * {@code marks}, so that a step to any side of it is clear too; none along a way in {@code refused}, or beyond {@link #MOST}.
     */
    public static Optional<Way> soonest(Cell feet, Collection<Cell> marks, Collection<Side> refused) {
        Way best = null;
        for (Side side : Side.HORIZONTAL) {
            if (refused.contains(side)) continue;
            Cell at = feet;
            for (int cells = 1; cells <= MOST && (best == null || cells < best.cells()); cells++) {
                at = at.offset(side);
                if (clear(at, marks)) best = new Way(side, cells);
            }
        }
        return Optional.ofNullable(best);
    }

    private static boolean clear(Cell at, Collection<Cell> marks) {
        for (Cell mark : marks) {
            if (Math.hypot(at.x() - mark.x(), at.z() - mark.z()) < REACH + 1) return false;
        }
        return true;
    }
}
