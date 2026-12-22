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
 * below, withholds the way; deeper, to {@link #DEPTH}, within one across (F-25c6w (A2), {@link #near}). A lava top is looked at (its sight lines cast) only when a step is that near it, so the
 * lava the route never comes near costs nothing, and each top is looked at once. A route cut short by the search's node
 * cap leaves ground past its end unknown: then any lava top the player sees withholds the way, never "no lava" because
 * the search stopped (the lead, on F-25c6h1c).
 */
final class LavaWayJudge {
    /** Why a way was withheld: the seen lava top, and whether only because the search was cut short. */
    record Verdict(BlockPos lava, boolean cutShort) { }

    private LavaWayJudge() { }

    /**
     * How deep under a step lava counts (F-25c6w (A2)): the deepest drop a route takes ({@code Navigator.MAX_SAFE_DROP})
     * and the floor under it, as {@code Navigator.safeStand} counts an open side's drop. e40c11 101 Sol backed off from
     * Y 42 and was in lava at Y 38, four under its feet, which the window of two did not count.
     */
    static final int DEPTH = dev.kindred.core.route.Navigator.MAX_SAFE_DROP + 1;

    /** How far under the player's feet the lava tops are scanned for a way off: {@link #DEPTH} and two for the way's steps down. */
    static final int SCAN_BELOW = DEPTH + 2;

    /**
     * A lava top near a step (F-25c6h1, F-25c6w (A2)): within {@code by} across at the step's level down to two under it,
     * as before; deeper, to {@link #DEPTH}, only within one across, a cell beside the step's: falling, not walking past,
     * puts a player in there. A ledge three wide over lava three down is walked along its middle.
     */
    static boolean near(BlockPos step, BlockPos cell, int by) {
        int down = step.getY() - cell.getY();
        if (down < 0 || down > DEPTH) return false;
        int across = Math.max(Math.abs(cell.getX() - step.getX()), Math.abs(cell.getZ() - step.getZ()));
        return across <= (down <= 2 ? by : 1);
    }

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
                if (!near(step, cell, by)) continue;
                if (seen.test(cell)) return new Verdict(cell, false);
            }
        }
        if (cutShort) for (BlockPos cell : lava) if (seen.test(cell)) return new Verdict(cell, true);
        return null;
    }
}
