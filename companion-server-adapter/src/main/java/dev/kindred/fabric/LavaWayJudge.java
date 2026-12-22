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
 * below, withholds the way; but not a step no nearer that lava than the way's start (F-25c6w2): the cells it is leaving
 * do not count against it. A lava top is looked at (its sight lines cast) only when a step is that near it, so the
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
        return judge(steps, feet, lava, sees, cutShort, by, true);
    }

    /**
     * As {@link #judge}, with {@code leaving} false the verdict before F-25c6w2 (the cells a way leaves counted against
     * it): its caller says when a way is freed by the rule, to read what the freed ways led to.
     */
    static Verdict judge(List<BlockPos> steps, BlockPos feet, List<BlockPos> lava, Predicate<BlockPos> sees, boolean cutShort, int by,
                         boolean leaving) {
        if (lava.isEmpty()) return null;
        var looked = new HashMap<BlockPos, Boolean>();
        Predicate<BlockPos> seen = cell -> looked.computeIfAbsent(cell, sees::test);
        // The cells it is leaving do not count against the way (F-25c6w2): a way whose steps never come nearer the seen lava
        // than its start is not withheld. From the row beside a rim every way off began within two of the lava, so every way
        // was withheld, the way inward too, and the fight it forced was lost (4 of Hurt9's 6 fight deaths). A step nearer
        // than the start is withheld, as before; a start not near any seen lava is as before (every near step withheld).
        int start = steps.isEmpty() || !leaving ? Integer.MAX_VALUE : nearest(feet, lava, seen, by, Integer.MAX_VALUE).across;
        for (BlockPos step : steps.isEmpty() ? List.of(feet) : steps) {
            Near near = nearest(step, lava, seen, by, start);
            if (near.cell != null) return new Verdict(near.cell, false);
        }
        if (cutShort) for (BlockPos cell : lava) if (seen.test(cell)) return new Verdict(cell, true);
        return null;
    }

    /** The nearest seen lava top within {@code by} across of a cell, at its level or up to two below, and how far across. */
    private record Near(BlockPos cell, int across) { }

    /**
     * The nearest seen lava top near {@code step} ({@code by} across, its level down to two under) that is nearer than
     * {@code below} across; none ({@code cell} null, {@code across} MAX) otherwise. Sight lines are cast nearest first and
     * only until one is seen.
     */
    private static Near nearest(BlockPos step, List<BlockPos> lava, Predicate<BlockPos> seen, int by, int below) {
        BlockPos best = null;
        int bestAcross = Integer.MAX_VALUE;
        for (int across = 0; across <= by && across < below && best == null; across++) {
            for (BlockPos cell : lava) {
                if (cell.getY() > step.getY() || cell.getY() < step.getY() - 2) continue;
                if (Math.max(Math.abs(cell.getX() - step.getX()), Math.abs(cell.getZ() - step.getZ())) != across) continue;
                if (seen.test(cell)) {
                    best = cell;
                    bestAcross = across;
                    break;
                }
            }
        }
        return new Near(best, bestAcross);
    }
}
