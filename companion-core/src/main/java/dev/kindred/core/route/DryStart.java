package dev.kindred.core.route;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * In plain terms: where to begin a dig down to a portal that lies deep under water: the dry ground the player has stood on
 * nearest to it, near enough that a staircase from there still reaches the portal.
 *
 * Technical: F-25c6k4. Asked where a dig down to its portal would be begun anyway. The player's own knowledge only: the cells
 * it has stood in this life, and the columns it has seen as water; nothing is read of what is there now. Dry is a cell stood
 * in whose column is not one seen as water. None is offered with its feet off seen water, or with any dry cell within the
 * dig's own ring of the portal's column: there the dig is begun as before. A cell further across than the portal is below it
 * is never offered: the descent is a staircase, one down for each block on, and from further out it is at the portal's depth
 * before it is over the column.
 */
public final class DryStart {
    private DryStart() { }

    /**
     * The dry cell to begin from: the nearest to {@code portal}'s column of those {@code stood} in, ties by the nearest to
     * {@code feet}; or empty. {@code ring}: how far across the dig is begun without it. {@code spent}: the starts already tried
     * for this portal, never offered again.
     */
    public static Optional<Cell> choose(Collection<Cell> stood, Predicate<Cell> seenWater, Cell feet, Cell portal, int ring,
            Collection<Cell> spent) {
        Objects.requireNonNull(stood, "stood");
        if (!seenWater.test(feet)) return Optional.empty();
        Cell best = null;
        long bestAcross = Long.MAX_VALUE;
        for (Cell cell : stood) {
            if (seenWater.test(cell)) continue;
            long across = across(cell, portal);
            if (across <= (long) ring * ring) return Optional.empty();
            if (!reaches(cell, portal) || spent.contains(cell)) continue;
            if (best == null || across < bestAcross || across == bestAcross && cell.squaredDistance(feet) < best.squaredDistance(feet)) {
                best = cell;
                bestAcross = across;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Whether a staircase from {@code from} can be over {@code portal}'s column by the time it is at its depth. */
    public static boolean reaches(Cell from, Cell portal) {
        long below = from.y() - portal.y();
        return below > 0 && across(from, portal) <= below * below;
    }

    /**
     * Whether a descent begun from a dry start, {@code across} from its portal's column with the portal {@code below} it, goes
     * on: no further across than what is still below it, the start's own rule at every step, or than {@code ring}.
     */
    public static boolean goesOn(double across, int below, int ring) {
        return across <= Math.max(ring, below);
    }

    private static long across(Cell a, Cell b) {
        long dx = a.x() - b.x(), dz = a.z() - b.z();
        return dx * dx + dz * dz;
    }
}
