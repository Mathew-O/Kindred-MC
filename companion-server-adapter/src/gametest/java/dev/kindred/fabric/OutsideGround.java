package dev.kindred.fabric;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTestState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

/**
 * What each test's own steps set outside its plot, in its own world and not in ground it keeps, put back as it ends (F-22c270).
 *
 * Where a plot stands follows from the class list, so ground left beside one lies, after any new class, on whichever test is put there next (#1233). A
 * cell goes back to what stood there before any test's step or player first set it: not to what this test found, which may be a neighbour's, gone since. A
 * cell in the plot or the kept ground of a test still running, or set by one, is that one's: it is left, and looked at again as each later test ends.
 * What a test's players set is not put back here; only what stood there before it is noted.
 */
final class OutsideGround {
    /** Each cell's state before any test set it, until it is put back. By the million where a test lays a whole countryside, so in plain longs. */
    private static final Long2ObjectOpenHashMap<BlockState> BEFORE = new Long2ObjectOpenHashMap<>();
    /** The cells each running test's steps set. */
    private static final Map<GameTestState, LongOpenHashSet> LAID = new IdentityHashMap<>();
    /** Cells of ended tests, left as they were in a running one's ground. */
    private static LongOpenHashSet left = new LongOpenHashSet();
    /** How far from a spring laid outside a plot what ran out of it is looked for: water runs seven, and falls. */
    private static final int RAN = 12;

    private static GameTestState askedFor;
    private static long askedAt = Long.MIN_VALUE;
    private static List<Box> plots = List.of(), kept = List.of();

    private OutsideGround() { }

    /** {@code test}, or a player of its, is about to set the cell at {@code pos}, outside its plot and the ground it keeps. */
    static void setting(GameTestState test, ServerWorld world, BlockPos pos, BlockState state, boolean byPlayer) {
        if (test.isCompleted()) return; // Putting its own ground back.
        long key = pos.asLong();
        var laid = LAID.get(test);
        if (laid != null && laid.contains(key)) return;
        if (!BEFORE.containsKey(key)) {
            if (askedFor != test || askedAt != world.getTime()) {
                askedFor = test;
                askedAt = world.getTime();
                plots = FixtureBounds.othersPlots(test);
                kept = FixtureBounds.othersKept(test);
            }
            var was = world.getBlockState(pos);
            if (was == state || theirs(pos)) return; // Nothing changed; or the running one's own to put back.
            // No fluid stands on the test grid but what a test laid or what ran out of it.
            BEFORE.put(key, was.getBlock() instanceof FluidBlock ? Blocks.AIR.getDefaultState() : was);
        }
        if (!byPlayer) LAID.computeIfAbsent(test, t -> new LongOpenHashSet()).add(key);
    }

    /** {@code test} has ended, and what it kept is put back: what it set outside goes back too, and what earlier tests' ends had to leave. */
    static void ended(GameTestState test) {
        var laid = LAID.remove(test);
        if (laid == null && left.isEmpty()) return;
        long start = System.nanoTime();
        var world = test.getWorld();
        plots = FixtureBounds.othersPlots(test);
        kept = FixtureBounds.othersKept(test);
        askedFor = null;
        var cells = left;
        left = new LongOpenHashSet();
        if (laid != null) cells.addAll(laid);
        var springs = new ArrayDeque<BlockPos>();
        int put = 0;
        for (var each = cells.iterator(); each.hasNext(); ) {
            long key = each.nextLong();
            var at = BlockPos.fromLong(key);
            if (theirs(at)) {
                left.add(key);
                continue;
            }
            if (setByRunning(key)) continue; // Its own end puts it back.
            var is = world.getBlockState(at);
            var was = BEFORE.remove(key); // Put back now: the next to set it finds it so.
            if (!is.getFluidState().isEmpty()) springs.add(at);
            if (was == null || is == was) continue;
            world.removeBlockEntity(at); // First, or what a chest holds is scattered as it goes.
            world.setBlockState(at, was, Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
            put++;
        }
        int dried = springs.isEmpty() ? 0 : dried(world, springs);
        if (laid != null && put + dried > 0) {
            KindredMod.LOGGER.info("Outside ground put back (F-22c270): {}: {} of {} cell(s) it set, {} it ran wet, {} left to running tests; {} us", test.getTemplatePath(), put,
                    laid.size(), dried, left.size(), (System.nanoTime() - start) / 1000);
        }
    }

    /** What ran out of {@code springs}, dry again, without updates: a fluid put back so never tells what ran from it to drain. */
    private static int dried(ServerWorld world, ArrayDeque<BlockPos> springs) {
        var from = List.copyOf(springs);
        var seen = new LongOpenHashSet();
        for (var at : from) seen.add(at.asLong());
        int dried = 0;
        while (!springs.isEmpty()) {
            var at = springs.poll();
            for (var side : Direction.values()) {
                var next = at.offset(side);
                if (!seen.add(next.asLong()) || world.isOutOfHeightLimit(next)) continue;
                if (from.stream().noneMatch(s -> Math.abs(s.getX() - next.getX()) <= RAN && Math.abs(s.getZ() - next.getZ()) <= RAN)) continue;
                var is = world.getBlockState(next);
                if (is.getFluidState().isEmpty() || theirs(next) || setByRunning(next.asLong())) continue;
                world.setBlockState(next, is.contains(Properties.WATERLOGGED) ? is.with(Properties.WATERLOGGED, false) : Blocks.AIR.getDefaultState(),
                        Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS);
                dried++;
                springs.add(next);
            }
        }
        return dried;
    }

    private static boolean setByRunning(long key) {
        for (var set : LAID.values()) if (set.contains(key)) return true;
        return false;
    }

    private static boolean theirs(BlockPos at) {
        double x = at.getX() + 0.5, y = at.getY() + 0.5, z = at.getZ() + 0.5;
        for (var box : plots) if (box.contains(x, y, z)) return true;
        for (var box : kept) if (box.contains(x, y, z)) return true;
        return false;
    }
}
