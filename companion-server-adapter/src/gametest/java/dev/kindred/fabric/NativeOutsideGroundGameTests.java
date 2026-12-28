package dev.kindred.fabric;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: ground a test lays outside its own plot is as it was before, once that test is over; but not while it is the ground of a test still
 * running.
 *
 * Technical: F-22c270. STAGED: two cases, each in a batch of its own, the same: each lays a floor of lapis round its plot, up to nine blocks past it, a
 * chest on it, a spring on a floor of its own ten blocks off, and digs a hole; it keeps none of it and ends, and asks what the other left. Whichever runs second finds
 * it. The edge fight's floor lay so in the next test's plot (#1233, F-22c269). The guard: a block that a test lays in the plot of one still running is that
 * one's to clear, and stays till it ends.
 */
public final class NativeOutsideGroundGameTests implements FabricGameTest {
    /** What the first of the pair laid: each cell, as it was before and as it was laid. */
    private static Map<BlockPos, BlockState[]> left;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "outsideGroundOne", tickLimit = 200)
    public void whatATestLaysOutsideItsPlotIsGoneAsItEnds(TestContext context) { asksThenLays(context); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "outsideGroundTwo", tickLimit = 200)
    public void andWhatTheOtherLaidOutsideIsGoneToo(TestContext context) { asksThenLays(context); }

    private static void asksThenLays(TestContext context) {
        var world = context.getWorld();
        if (left != null) {
            int asked = 0, still = 0;
            String first = null;
            for (var cell : left.entrySet()) {
                BlockPos at = cell.getKey();
                if (live(at)) continue;
                world.getChunk(at.getX() >> 4, at.getZ() >> 4);
                asked++;
                var now = world.getBlockState(at);
                // Laid as it was before: nothing to put back. Any fluid beside the spring is what ran out of it.
                boolean ran = cell.getValue()[1] == null && !now.getFluidState().isEmpty();
                if (!ran && (now != cell.getValue()[1] || cell.getValue()[0] == cell.getValue()[1])) continue;
                still++;
                if (first == null) first = now + " at " + at.toShortString() + ", before it " + cell.getValue()[0];
            }
            context.assertTrue(asked >= 60, "STAGING: ground of the other's to ask about, outside a running test's: " + asked + " cells");
            KindredMod.LOGGER.info("Outside ground: {} of {} cells as the other laid them", still, asked);
            context.assertTrue(still == 0, "Nothing of what the last test laid outside its plot: " + still + " of " + asked + " cells still so, the first " + first);
        }
        var laid = new LinkedHashMap<BlockPos, BlockState[]>();
        for (int x = -6; x <= 16; x++) for (int z = -6; z <= 16; z++) {
            if (x >= -1 && x <= 8 && z >= -1 && z <= 8) continue; // Its own plot and the barriers round it.
            lay(context, laid, new BlockPos(x, 1, z), Blocks.LAPIS_BLOCK.getDefaultState());
        }
        lay(context, laid, new BlockPos(3, -1, -3), Blocks.AIR.getDefaultState());
        // Past the eight blocks round a plot in which what ran out of it is cleared already (F-22c240).
        for (int x = -13; x <= -9; x++) for (int z = 1; z <= 5; z++) {
            lay(context, laid, new BlockPos(x, 1, z), Blocks.LAPIS_BLOCK.getDefaultState());
            lay(context, laid, new BlockPos(x, 2, z), null);
        }
        lay(context, laid, new BlockPos(-11, 2, 3), Blocks.WATER.getDefaultState());
        lay(context, laid, new BlockPos(5, 2, -4), Blocks.CHEST.getDefaultState());
        if (world.getBlockEntity(context.getAbsolutePos(new BlockPos(5, 2, -4))) instanceof ChestBlockEntity chest) chest.setStack(0, new ItemStack(Items.DIAMOND, 3));
        context.waitAndRun(40, () -> {
            left = laid;
            context.complete();
        });
    }

    /** {@code at}, of the test's own, noted as it is and set to {@code state} ({@code null}: only noted), where no running test has its ground. */
    private static void lay(TestContext context, Map<BlockPos, BlockState[]> laid, BlockPos at, BlockState state) {
        BlockPos pos = context.getAbsolutePos(at).toImmutable();
        if (live(pos)) return;
        var world = context.getWorld();
        var before = laid.get(pos);
        laid.put(pos, new BlockState[] {before == null ? world.getBlockState(pos) : before[0], state});
        if (state != null) world.setBlockState(pos, state);
    }

    private static boolean live(BlockPos at) { return FixtureBounds.liveTestAt(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5) != null; }

    /** The plot of the case that runs on, its corner; and whether the one that lays in it has ended. */
    private static volatile BlockPos running;
    private static volatile boolean ended;

    /** Guard: a block laid in its plot by a test that ends before it stays while it runs. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "outsideGroundRunning", tickLimit = 200)
    public void whatAnotherLaysInARunningTestsPlotStaysTillItEnds(TestContext context) {
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 4, 3)).toImmutable();
        ended = false;
        running = at;
        // The two of a batch begin a few ticks apart, either first: each waits for the other.
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(ended, "STAGING: the other laid its block and ended"))
                .expectMinDurationAndRun(20, () -> context.assertTrue(context.getWorld().getBlockState(at).isOf(Blocks.LAPIS_BLOCK), "Its plot as it was: " + context.getWorld().getBlockState(at)))
                .createAndAdd(() -> running = null)
                .completeIfSuccessful();
    }

    /** What lays the block for the guard above, and ends. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "outsideGroundRunning", tickLimit = 200)
    public void itLaysABlockInTheRunningOnesPlotAndEnds(TestContext context) {
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(running != null, "STAGING: the other runs"))
                .createAndAdd(() -> {
                    context.getWorld().setBlockState(running, Blocks.LAPIS_BLOCK.getDefaultState());
                    ended = true;
                })
                .completeIfSuccessful();
    }
}
