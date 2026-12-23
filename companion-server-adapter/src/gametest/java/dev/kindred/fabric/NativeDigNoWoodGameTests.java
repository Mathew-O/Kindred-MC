package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** A dig down to a portal with too little pickaxe and no wood to be had (F-25c6k6). */
public final class NativeDigNoWoodGameTests implements FabricGameTest {
    /** The treeless plain's reach either way, and what its dig is to be begun in. */
    private static final int PLAIN = 96, PLAIN_WATCH = 8000;

    /**
     * In plain terms: in a desert, with one worn pickaxe and a portal far below, a player looks for wood for a while and then
     * digs with what it has, rather than walking about for the rest of the game.
     *
     * Technical: F-25c6k6 (f), the lead's. STAGED: the same portal {@value NativeDigBudgetGameTests#DEPTH} down, under a bare plain {@value #PLAIN} either
     * way with no tree on it, a stone pickaxe with 40 uses left, its spare given up. Passes once its dig down is begun, in
     * {@value #PLAIN_WATCH} ticks. How far that pickaxe then gets it is as on main, and is not judged.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "digBudgetPlain", tickLimit = PLAIN_WATCH + 200)
    public void withNoTreeAnywhereItDigsWithTheWornPickaxeItHas(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, PLAIN_WATCH + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Plainer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Far off the test grid: its chunks are let go at the end, and the grid's own must not be.
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 100, 0).toImmutable();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    for (int x = o.getX() - PLAIN >> 4; x <= o.getX() + PLAIN >> 4; x++) for (int z = o.getZ() - PLAIN >> 4; z <= o.getZ() + PLAIN >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        int wide = NativeDigBudgetGameTests.WIDE;
                        for (BlockPos p : BlockPos.iterate(o.add(-wide, -NativeDigBudgetGameTests.DEPTH - 3, -wide), o.add(wide, 8, wide))) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (BlockPos p : BlockPos.iterate(o.add(-PLAIN, -2, -PLAIN), o.add(PLAIN, 4, PLAIN))) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = o.getX() - PLAIN >> 4; x <= o.getX() + PLAIN >> 4; x++) for (int z = o.getZ() - PLAIN >> 4; z <= o.getZ() + PLAIN >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    for (BlockPos p : BlockPos.iterate(o.add(-PLAIN, -2, -PLAIN), o.add(PLAIN, -1, PLAIN))) world.setBlockState(p, Blocks.SANDSTONE.getDefaultState(), quiet);
                    NativeDigBudgetGameTests.ground(context, o, false, NativeDigBudgetGameTests.DEPTH);
                    for (int side : new int[] {-10, 11}) for (int y = 0; y <= 4; y++) world.setBlockState(o.add(side, y, 6), Blocks.AIR.getDefaultState(), quiet);
                    BlockPos frame = o.add(1, -NativeDigBudgetGameTests.DEPTH - 1, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    var worn = new ItemStack(Items.STONE_PICKAXE);
                    worn.setDamage(worn.getMaxDamage() - 40);
                    f.player().getInventory().setStack(1, worn);
                    f.player().getInventory().setStack(2, ItemStack.EMPTY);
                    NativeDigBudgetGameTests.spareGivenUp(f.runtime.campaignForTest(f.id).followUps());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the plain"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its dig not begun by the watch's end; " + trace);
                    if (ticks[0]++ % 500 == 0) trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(origin[0]).toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= PLAIN_WATCH && f.runtime.campaignForTest(f.id).stronghold().descentOpen(), "Its dig begun in " + PLAIN_WATCH + " ticks; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("DIGBUDGET Plainer there in {} ticks", ticks[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
