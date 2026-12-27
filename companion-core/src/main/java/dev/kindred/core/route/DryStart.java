package dev.kindred.core.route;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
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
 *
 * <p>Nor is one offered right over another it stood in (F-25c6k24): e40c14's 505 Sol was sent back to a cell it had jumped through,
 * stood under it, and lost one of its two tries to "not got back to". Nor one it was never on the ground in (F-25c6k4c): over a
 * cell it passed between two of its plans, the hop alone is in its trail.
 *
 * <p>A cell with no seen water within {@value #BACK} of it goes before any nearer one (F-25c6k4b): at the waterline every step
 * down has the sea under it or by its landing, and no dig was begun from any of e40c13's 13 starts. With none such, the
 * nearest as before.
 */
public final class DryStart {
    /** How far back from seen water a start is looked for first, either way. */
    static final int BACK = 3;

    private DryStart() { }

    /**
     * The dry cell to begin from: the nearest to {@code portal}'s column of those {@code stood} in, those back from the water
     * before those by it, ties by the nearest to {@code feet}; or empty. {@code ring}: how far across the dig is begun without it. {@code spent}: the starts already tried
     * for this portal, never offered again. {@code stoodOn}: whether it was on the ground in a cell; only such a one is offered,
     * while the others still count as dry ground in the ring.
     */
    public static Optional<Cell> choose(Collection<Cell> stood, Predicate<Cell> seenWater, Cell feet, Cell portal, int ring,
            Collection<Cell> spent, Predicate<Cell> stoodOn) {
        Objects.requireNonNull(stood, "stood");
        if (!seenWater.test(feet)) return Optional.empty();
        Cell best = null;
        long bestAcross = Long.MAX_VALUE;
        boolean bestBack = false;
        Set<Cell> cells = stood instanceof Set<Cell> set ? set : new HashSet<>(stood);
        for (Cell cell : stood) {
            if (seenWater.test(cell)) continue;
            long across = across(cell, portal);
            if (across <= (long) ring * ring) return Optional.empty();
            // Over another it stood in, it only jumped through it, or has dug the ground from under it since: no start (F-25c6k24).
            if (!reaches(cell, portal) || spent.contains(cell) || cells.contains(cell.down()) || !stoodOn.test(cell)) continue;
            boolean nearer = best == null || across < bestAcross || across == bestAcross && cell.squaredDistance(feet) < best.squaredDistance(feet);
            if (!nearer && bestBack) continue;
            boolean back = backFromWater(cell, seenWater);
            if (back && !bestBack || nearer && back == bestBack) {
                best = cell;
                bestAcross = across;
                bestBack = back;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Whether no column within {@link #BACK} of {@code cell}'s is one seen as water. */
    public static boolean backFromWater(Cell cell, Predicate<Cell> seenWater) {
        for (int dx = -BACK; dx <= BACK; dx++) for (int dz = -BACK; dz <= BACK; dz++) {
            if (seenWater.test(new Cell(cell.x() + dx, cell.y(), cell.z() + dz))) return false;
        }
        return true;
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
