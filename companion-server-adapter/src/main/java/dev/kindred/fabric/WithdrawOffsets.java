package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

/**
 * The cells a withdraw from a blaze looks at, as offsets from its feet (F-25c6i3c): within {@value #REACH} across and three
 * up or down, nearest first, ties in {@link BlockPos#iterate}'s order. Built once: built and sorted at every look, about
 * twelve thousand cells, a look took about 3 ms of a tick before it tried one.
 */
final class WithdrawOffsets {
    /** How far it looks for ground out of the blaze's sight, across. */
    static final int REACH = 24;
    /** How far up or down. */
    static final int UP = 3;

    /** The offsets, nearest first. */
    static final List<BlockPos> NEAREST_FIRST = build();

    private WithdrawOffsets() {
    }

    /** The cells round {@code feet}, nearest first, as a view: nothing built. */
    static List<BlockPos> round(BlockPos feet) {
        return new java.util.AbstractList<>() {
            @Override
            public BlockPos get(int index) {
                return feet.add(NEAREST_FIRST.get(index));
            }

            @Override
            public int size() {
                return NEAREST_FIRST.size();
            }
        };
    }

    private static List<BlockPos> build() {
        var cells = new ArrayList<BlockPos>();
        for (BlockPos at : BlockPos.iterate(-REACH, -UP, -REACH, REACH, UP, REACH)) {
            if (at.getSquaredDistance(BlockPos.ORIGIN) <= REACH * REACH) cells.add(at.toImmutable());
        }
        // A stable sort: cells as far keep BlockPos.iterate's order, as the look built at its feet had them.
        cells.sort(Comparator.comparingDouble(c -> c.getSquaredDistance(BlockPos.ORIGIN)));
        return List.copyOf(cells);
    }
}
