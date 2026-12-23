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

    /** The first cell reached from {@code feet} that {@code wanted} takes, {@code (px, pz)} where the player stands and {@code (bx, bz)} the blaze, or null. */
    static BlockPos first(BlockPos feet, double px, double pz, double bx, double bz, Predicate<BlockPos> walkable, Predicate<BlockPos> wanted) {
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
                if (wanted.test(cell)) return cell;
                next.add(cell);
                break;
            }
        }
        return null;
    }
}
