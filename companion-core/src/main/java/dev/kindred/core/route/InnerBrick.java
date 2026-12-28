package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * In plain terms: of the bricks of a fortress near the one a player means to walk to, the nearest that is not at the side of the deck.
 *
 * Technical: F-25c6n45. A brick's row is how near an open side it has: 0 beside it, 1 a block further, 2 none within two. A side the caller does not know to be open is none, so where
 * nothing is known the brick stays the one picked. Bricks on its level and one under it (a parapet's top is an outer row, the deck a block lower) within {@link #REACH}. Pure: what is
 * known and seen is the caller's.
 */
public final class InnerBrick {
    private InnerBrick() { }

    /** How far from the brick picked another is looked for: across half the widest deck. */
    public static final int REACH = 4;

    /**
     * {@code picked}, or the nearest brick {@code taken} in a row further from the side; the innermost row first. {@code open}: the cell beside, on the bricks' own level, is known to be open over a drop.
     */
    public static Cell inward(Cell picked, Predicate<Cell> taken, Predicate<Cell> open) {
        Map<Cell, Boolean> asked = new HashMap<>();
        Predicate<Cell> side = cell -> asked.computeIfAbsent(cell, open::test);
        int best = row(picked, side);
        if (best == 2) return picked;
        Cell inner = picked;
        List<Cell> near = new ArrayList<>();
        for (int dy = 0; dy >= -1; dy--) for (int dx = -REACH; dx <= REACH; dx++) for (int dz = -REACH; dz <= REACH; dz++) {
            if ((dx != 0 || dz != 0) && dx * dx + dz * dz <= REACH * REACH) near.add(picked.add(dx, dy, dz));
        }
        near.sort(Comparator.comparingDouble(cell -> cell.squaredDistance(picked)));
        for (Cell cell : near) {
            if (!taken.test(cell)) continue;
            int row = row(cell, side);
            if (row <= best) continue;
            best = row;
            inner = cell;
            if (row == 2) break;
        }
        return inner;
    }

    private static int row(Cell brick, Predicate<Cell> open) {
        for (int ring = 1; ring <= 2; ring++) for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) == ring && open.test(brick.add(dx, 0, dz))) return ring - 1;
        }
        return 2;
    }
}
