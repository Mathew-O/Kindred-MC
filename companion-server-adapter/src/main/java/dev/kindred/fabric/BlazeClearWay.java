package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.function.Predicate;

/**
 * In plain terms: the nearest place to hide from a blaze that can be walked to without going close to it.
 *
 * Technical: F-25c6i3f4. A search outward from the feet over cells the caller says it can walk, nearest by the way walked, that
 * never enters a cell within {@value #CLEAR} of the blaze; begun nearer than that already, it never comes nearer than it was. A
 * blaze strikes within two blocks, and one strike kills at the health this is asked at. At most {@value #CELLS} cells. Pure.
 */
final class BlazeClearWay {
    /** How near the blaze the way may come, in blocks across the ground. */
    static final double CLEAR = 2.5;
    static final int CELLS = 400;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private BlazeClearWay() {
    }

    /** A cell found, and where to walk first: the farthest cell of the way that a straight walk reaches with all of it as clear. */
    record Way(BlockPos cell, BlockPos next, int steps) { }

    /** The first cell reached from {@code feet} that {@code wanted} takes, {@code (px, pz)} where the player stands and {@code (bx, bz)} the blaze, or null. */
    static Way first(BlockPos feet, double px, double pz, double bx, double bz, Predicate<BlockPos> walkable, Predicate<BlockPos> wanted) {
        double start = Math.hypot(px - bx, pz - bz), least = Math.min(CLEAR, start);
        var from = new HashMap<BlockPos, BlockPos>();
        var next = new ArrayDeque<BlockPos>();
        from.put(feet, feet);
        next.add(feet);
        while (!next.isEmpty() && from.size() < CELLS) {
            BlockPos at = next.poll();
            for (int[] side : SIDES) for (int dy : new int[] {0, 1, -1}) {
                BlockPos cell = at.add(side[0], dy, side[1]);
                if (from.containsKey(cell) || Math.hypot(cell.getX() + 0.5 - bx, cell.getZ() + 0.5 - bz) < least || !walkable.test(cell)) continue;
                from.put(cell, at);
                if (wanted.test(cell)) return new Way(cell, leg(from, feet, cell, px, pz, bx, bz, least), steps(from, feet, cell));
                next.add(cell);
                break;
            }
        }
        return null;
    }

    /** How many cells the way to {@code cell} is long. */
    private static int steps(HashMap<BlockPos, BlockPos> from, BlockPos feet, BlockPos cell) {
        int n = 0;
        for (BlockPos at = cell; !at.equals(feet); at = from.get(at)) n++;
        return n;
    }

    /**
     * The farthest cell back along the way to {@code cell} that a straight walk from {@code (px, pz)} reaches over cells the search
     * took, never nearer the blaze than {@code least}; else the way's first. The walk plans its own route, and to the last cell it
     * cut a corner the way goes round: 2.49 off, where 2.5 was the limit.
     */
    private static BlockPos leg(HashMap<BlockPos, BlockPos> from, BlockPos feet, BlockPos cell, double px, double pz, double bx, double bz, double least) {
        BlockPos first = cell;
        for (BlockPos at = cell; !at.equals(feet); at = from.get(at)) {
            if (straight(from, at, px, pz, bx, bz, least)) return at;
            first = at;
        }
        return first;
    }

    private static boolean straight(HashMap<BlockPos, BlockPos> from, BlockPos to, double px, double pz, double bx, double bz, double least) {
        double dx = to.getX() + 0.5 - px, dz = to.getZ() + 0.5 - pz;
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(dx, dz) / 0.2));
        for (int i = 0; i <= steps; i++) {
            double x = px + dx * i / steps, z = pz + dz * i / steps;
            if (Math.hypot(x - bx, z - bz) < least - 1e-6) return false;
            int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
            if (from.keySet().stream().noneMatch(c -> c.getX() == cx && c.getZ() == cz)) return false;
        }
        return true;
    }
}
