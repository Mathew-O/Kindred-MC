package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * In plain terms: what one test leaves standing on its own ground is gone before the next test begins.
 *
 * Technical: F-22c204, {@link FixtureGround#plotEnded}. STAGED: two cases, each in a batch of its own, the same: each leaves a floor, a tree, a full chest
 * and a spring at its edge, keeps nothing and ends, and asks what the other left. Whichever runs second finds it.
 * The trees one test left had the player of the next climb after logs (#1015). Two more keep a block of theirs: it is
 * put back as it was and stays.
 */
public final class NativePlotClearedGameTests implements FabricGameTest {
    private static BlockPos left;
    private static BlockPos kept;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "plotClearedOne", tickLimit = 200)
    public void whatATestLeavesStandingIsGoneBeforeTheNext(TestContext context) { asksThenLeaves(context); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "plotClearedTwo", tickLimit = 200)
    public void andWhatTheOtherLeavesIsGoneBeforeThis(TestContext context) { asksThenLeaves(context); }

    private static void asksThenLeaves(TestContext context) {
        var world = context.getWorld();
        if (left != null) {
            world.getChunk(left.getX() >> 4, left.getZ() >> 4);
            var box = new Box(left).expand(16, 8, 16);
            for (BlockPos at : BlockPos.iterate(left.add(-1, 0, -1), left.add(8, 7, 8))) {
                // The barriers round it are the server's own.
                context.assertTrue(world.getBlockState(at).isAir() || world.getBlockState(at).isOf(Blocks.BARRIER) || FixtureBounds.liveTestAt(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5) != null,
                        "Nothing of the last test's left: " + world.getBlockState(at) + " at " + at.subtract(left).toShortString() + " from its corner");
            }
            context.assertTrue(world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, item -> item.getStack().isOf(Items.DIAMOND)).isEmpty(), "Nothing of its chest scattered");
        }
        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 1, 0));
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) context.setBlockState(x, 1, z, Blocks.STONE);
        for (int y = 2; y <= 5; y++) context.setBlockState(2, y, 2, Blocks.OAK_LOG);
        context.setBlockState(5, 2, 5, Blocks.CHEST);
        ((net.minecraft.block.entity.ChestBlockEntity) world.getBlockEntity(context.getAbsolutePos(new BlockPos(5, 2, 5)))).setStack(0, new ItemStack(Items.DIAMOND, 3));
        context.setBlockState(7, 3, 4, Blocks.WATER);
        context.waitAndRun(40, () -> {
            left = corner.toImmutable();
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "plotKeptOne", tickLimit = 100)
    public void whatATestKeepsIsPutBackAndLeftStanding(TestContext context) { asksThenKeeps(context); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "plotKeptTwo", tickLimit = 100)
    public void andWhatTheOtherKeepsIsPutBackAndLeftStanding(TestContext context) { asksThenKeeps(context); }

    private static void asksThenKeeps(TestContext context) {
        var world = context.getWorld();
        if (kept != null) context.assertTrue(world.getBlockState(kept).isOf(Blocks.GOLD_BLOCK), "What the last test kept as it was: " + world.getBlockState(kept));
        BlockPos at = context.getAbsolutePos(new BlockPos(4, 2, 4)).toImmutable();
        world.setBlockState(at, Blocks.GOLD_BLOCK.getDefaultState());
        FixtureGround.keep(context, at, at);
        world.setBlockState(at, Blocks.OAK_LOG.getDefaultState());
        kept = at;
        context.complete();
    }
}
