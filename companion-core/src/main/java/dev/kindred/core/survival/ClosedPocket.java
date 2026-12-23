package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Side;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * In plain terms: whether the small room a player slept in is still shut all round, and which cells it is made of.
 *
 * Technical: F-25c6k8. The open cells reached from {@code from} through faces, {@code from} counted open. A room of more
 * than {@code limit} cells, or one that leads out, has no end within the limit and is no closed pocket: empty.
 */
public final class ClosedPocket {
    /** A pocket and its bed's room are six cells; as much again for what it opened in it without breaking out. */
    public static final int LIMIT = 12;

    private ClosedPocket() { }

    public static Set<Cell> cells(Cell from, Predicate<Cell> open, int limit) {
        var found = new LinkedHashSet<Cell>();
        var next = new ArrayDeque<Cell>();
        found.add(from);
        next.add(from);
        while (!next.isEmpty()) {
            Cell cell = next.remove();
            for (Side side : Side.values()) {
                Cell beside = cell.offset(side);
                if (found.contains(beside) || !open.test(beside)) continue;
                if (found.size() >= limit) return Set.of();
                found.add(beside);
                next.add(beside);
            }
        }
        return found;
    }
}
