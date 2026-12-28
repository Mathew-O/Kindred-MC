package dev.kindred.core.route;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * In plain terms: the lava a player knows that is one pool with the block it was on its way to.
 *
 * Technical: F-25c4eo7. By what it has seen alone: sources that touch, by a side, an edge or a corner, from one to the next.
 */
public final class LavaPool {
    /** How far from the source it was on its way to a pool goes, in blocks. */
    public static final int WITHIN = 12;

    private LavaPool() { }

    /** {@code source} and every one of {@code known} joined to it, none farther than {@link #WITHIN} from it. */
    public static Set<Cell> of(Cell source, Collection<Cell> known) {
        var left = new HashSet<>(known);
        var pool = new LinkedHashSet<Cell>();
        var next = new ArrayDeque<Cell>();
        pool.add(source);
        next.add(source);
        while (!next.isEmpty()) {
            Cell at = next.poll();
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                Cell beside = new Cell(at.x() + x, at.y() + y, at.z() + z);
                if (!left.remove(beside) || beside.squaredDistance(source) > WITHIN * WITHIN) continue;
                if (pool.add(beside)) next.add(beside);
            }
        }
        return pool;
    }
}
