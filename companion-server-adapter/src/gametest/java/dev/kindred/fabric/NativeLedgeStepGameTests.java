package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Afloat in a pocket of air over a flooded room, an open tunnel's floor two blocks over the water beside it (F-25c4fl), as 202 Echo was in the
 * corpus. Every scene here is STAGED: solid stone, the room, the pocket, the tunnel, and the bag.
 */
public final class NativeLedgeStepGameTests implements FabricGameTest {
    private static final int WITHIN = 1200;

    /** POCKET: seven logs and a table. Up on the ledge by its own logs, three at most. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgePocket", tickLimit = WITHIN + 400)
    public void withLogsInItsBagItGetsUpToTheLedge(TestContext context) { run(context, "Pocketer", 2, new ItemStack(Items.OAK_LOG, 7), true); }

    /** STONE: the same with cobblestone, spent before anything else. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeStone", tickLimit = WITHIN + 400)
    public void withStoneInItsBagItGetsUpToTheLedge(TestContext context) { run(context, "Stoner", 2, new ItemStack(Items.COBBLESTONE, 7), true); }

    /** BARE: nothing to put down but its table. It waits, alive, its table kept. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeBare", tickLimit = WITHIN + 400)
    public void withNothingToStandOnItWaitsWithItsHeadOut(TestContext context) { run(context, "Barer", 2, ItemStack.EMPTY, false); }

    /** LOW LEDGE: the tunnel's floor at the water's edge. Out by a walk, no block spent. */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "ledgeLow", tickLimit = WITHIN + 400)
    public void withTheLedgeAtTheWatersEdgeItWalksOut(TestContext context) { run(context, "Lower", 1, new ItemStack(Items.OAK_LOG, 7), true); }

    private static void run(TestContext context, String name, int over, ItemStack bag, boolean out) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WITHIN + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 12, 20)).toImmutable();
        int[] n = {0};
        int[] put = {0};
        boolean[] up = {false};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-8, -8, -8), o.add(16, 8, 8));
                    build(context.getWorld(), o, over);
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.CRAFTING_TABLE));
                    if (!bag.isEmpty()) player.getInventory().setStack(1, bag.copy());
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() - 0.5, o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    BlockPos rel = player.getBlockPos().subtract(o);
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(rel.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    // Its own blocks in the water's top cells, counted as it stands on the ledge.
                    if (!up[0] && player.isOnGround() && rel.getY() >= over && rel.getX() >= 2) {
                        up[0] = true;
                        for (BlockPos at : BlockPos.iterate(o.add(-3, 0, -2), o.add(2, 0, 3))) if (!context.getWorld().getFluidState(at).isStill()) put[0]++;
                    }
                    context.assertTrue(player.getHealth() >= 20, "Hurt: " + seen);
                    if (out) context.assertTrue(up[0], "Not up on the ledge after " + n[0] + ": " + seen);
                    else {
                        context.assertTrue(!up[0], "Up with nothing to stand on: " + seen);
                        context.assertTrue(n[0] >= WITHIN, "Waiting, " + n[0] + " ticks so far");
                        context.assertTrue(count(player, Items.CRAFTING_TABLE) == 1, "Its table kept");
                    }
                    context.assertTrue(n[0] <= WITHIN, "Up, but only after " + n[0] + " ticks: " + seen);
                    context.assertTrue(put[0] <= (over == 2 ? 3 : 0), put[0] + " blocks spent: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("LEDGE {}: {} after {} ticks, {} blocks in the water", name, up[0] ? "up" : "waiting", n[0], put[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static int count(net.minecraft.server.network.ServerPlayerEntity player, Item item) {
        return ItemMoves.count(player.getInventory(), item);
    }

    /** The water's top cell at the origin's height; the pocket over x 0 and 1, z 0 and 1; the ledge's block at x 2, water under it, and rock past that. */
    private static void build(ServerWorld world, BlockPos o, int over) {
        for (BlockPos at : BlockPos.iterate(o.add(-8, -8, -8), o.add(16, 8, 8))) world.setBlockState(at, Blocks.STONE.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(-4, -5, -4), o.add(2, 0, 4))) world.setBlockState(at, Blocks.WATER.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(0, 1, 0), o.add(1, 4, 1))) world.setBlockState(at, Blocks.AIR.getDefaultState());
        for (BlockPos at : BlockPos.iterate(o.add(2, over, 0), o.add(12, over + 1, 0))) world.setBlockState(at, Blocks.AIR.getDefaultState());
    }
}
