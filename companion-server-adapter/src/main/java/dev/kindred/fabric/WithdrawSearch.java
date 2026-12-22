package dev.kindred.fabric;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;

/**
 * The withdraw's look for a cell out of the blaze's sight (F-25c6i3c), apart from the world: the first cell, nearest first,
 * that it can stand on and that passes, at most {@value #TRIES} standable cells tried. The cap is its cost: a look of 600
 * cells took 3 to 9 ms of a tick and up to 36, and a hidden cell farther than the nearest {@value #TRIES} standable ones,
 * about seven blocks on flat ground, is a long walk under fire anyway.
 */
final class WithdrawSearch {
    /** How many standable cells a look tries. */
    static final int TRIES = 150;

    private WithdrawSearch() {
    }

    /** The first of {@code nearestFirst} that is {@code standable} and {@code passes}, within {@value #TRIES} standable tries, or null. */
    static BlockPos first(List<BlockPos> nearestFirst, Predicate<BlockPos> standable, Predicate<BlockPos> passes) {
        int tries = 0;
        for (BlockPos cell : nearestFirst) {
            if (!standable.test(cell)) continue;
            if (++tries > TRIES) return null;
            if (passes.test(cell)) return cell;
        }
        return null;
    }

    /** A look's cell, and whether it is hidden past the occluder's ends too (F-25c6i3f1); {@code cell} null when none passed. */
    record Found(BlockPos cell, boolean deep) {}

    /**
     * As {@link #first}, preferring a cell that also {@code passesDeep} (F-25c6i3f1): the first standable cell, nearest first,
     * that {@code passes} and {@code passesDeep}; with none such within {@value #TRIES} standable tries, the first that
     * {@code passes}, as before. {@code passesDeep} is asked only of a cell that {@code passes}.
     */
    static Found firstDeep(List<BlockPos> nearestFirst, Predicate<BlockPos> standable, Predicate<BlockPos> passes, Predicate<BlockPos> passesDeep) {
        int tries = 0;
        BlockPos fallback = null;
        for (BlockPos cell : nearestFirst) {
            if (!standable.test(cell)) continue;
            if (++tries > TRIES) break;
            if (!passes.test(cell)) continue;
            if (passesDeep.test(cell)) return new Found(cell, true);
            if (fallback == null) fallback = cell;
        }
        return new Found(fallback, false);
    }
}
