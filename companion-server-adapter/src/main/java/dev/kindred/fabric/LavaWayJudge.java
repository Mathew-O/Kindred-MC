package dev.kindred.fabric;

import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.function.Predicate;

/**
 * Whether a back-off's way passes lava the player sees (F-25c6h1), judged from the route's steps, the lava tops within
 * reach and a sight test; bounded as F-25c6h1c bounds it.
 *
 * The verdict is F-25c6h1's: a step of the route within {@code by} across of a seen lava top, at its level or up to two
 * below, withholds the way. A lava top is looked at (its sight lines cast) only when a step is that near it, so the
 * lava the route never comes near costs nothing, and each top is looked at once. A route cut short by the search's node
 * cap leaves ground past its end unknown: then any lava top the player sees withholds the way, never "no lava" because
 * the search stopped (the lead, on F-25c6h1c).
 */
final class LavaWayJudge {
    /** Why a way was withheld: the seen lava top, and whether only because the search was cut short. */
    record Verdict(BlockPos lava, boolean cutShort) { }

    private LavaWayJudge() { }

    /**
     * The verdict on a way whose route is {@code steps} (empty: the player's own feet, {@code feet}), with {@code lava}
     * the lava tops with an open top within reach, in scan order, and {@code sees} the sight test; null when the way is
     * clear. {@code cutShort}: the route search stopped at its node cap before it reached the way's end.
     */
    static Verdict judge(List<BlockPos> steps, BlockPos feet, List<BlockPos> lava, Predicate<BlockPos> sees, boolean cutShort, int by) {
        if (lava.isEmpty()) return null;
        var looked = new HashMap<BlockPos, Boolean>();
        Predicate<BlockPos> seen = cell -> looked.computeIfAbsent(cell, sees::test);
        for (BlockPos step : steps.isEmpty() ? List.of(feet) : steps) {
            for (BlockPos cell : lava) {
                if (Math.abs(cell.getX() - step.getX()) > by || Math.abs(cell.getZ() - step.getZ()) > by
                        || cell.getY() > step.getY() || cell.getY() < step.getY() - 2) continue;
                if (seen.test(cell)) return new Verdict(cell, false);
            }
        }
        if (cutShort) for (BlockPos cell : lava) if (seen.test(cell)) return new Verdict(cell, true);
        return null;
    }
}
