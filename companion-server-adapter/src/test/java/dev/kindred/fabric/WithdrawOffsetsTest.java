package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * The withdraw's cells, built once as offsets (F-25c6i3c), are the cells the look built and sorted at its feet each time,
 * in the same order, ties included, wherever its feet are.
 */
class WithdrawOffsetsTest {
    /** The look as it was built at every call before the offsets: iterate round the feet, keep the disc, sort by distance. */
    private static List<BlockPos> asBuiltAt(BlockPos feet) {
        int reach = 24;
        var cells = new ArrayList<BlockPos>();
        for (BlockPos at : BlockPos.iterate(feet.add(-reach, -3, -reach), feet.add(reach, 3, reach))) {
            if (at.getSquaredDistance(feet) <= reach * reach) cells.add(at.toImmutable());
        }
        cells.sort(Comparator.comparingDouble(c -> c.getSquaredDistance(feet)));
        return cells;
    }

    @Test
    void theOffsetsAtItsFeetAreTheCellsTheLookBuiltInTheSameOrder() {
        for (BlockPos feet : List.of(BlockPos.ORIGIN, new BlockPos(1558758, 84, 403720), new BlockPos(-297253, 85, 850109),
                new BlockPos(-30000000 + 100, -60, 29999900))) {
            List<BlockPos> built = asBuiltAt(feet);
            assertEquals(built.size(), WithdrawOffsets.round(feet).size(), "count at " + feet);
            assertEquals(built, new ArrayList<>(WithdrawOffsets.round(feet)), "order at " + feet);
        }
    }
}
