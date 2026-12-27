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
import net.minecraft.util.math.Vec3d;

/**
 * F-25c4eo5, to be read and not passed or failed: afloat over a dry pocket on an open sea, no land in reach and none in sight, what does it do for
 * {@value #WATCH} ticks? STAGED as {@link NativePocketBelowGameTests}, the sea so wide that none of its shores comes into sight from where it
 * begins. In no suite: run apart.
 */
public final class NativeOpenSeaAfloatApartGameTests implements FabricGameTest {
    private static final int WATCH = 2400, TREES = 120, WEST = 150, EAST = 44, ALONG = 44;

    /** A teammate has told it of trees 120 blocks west. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "openSeaTrees", tickLimit = WATCH + 300)
    public void onAnOpenSeaItKnowsOfTreesFarOff(TestContext context) { run(context, "Seatrees", true); }

    /** It knows of nowhere to go. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "openSeaNothing", tickLimit = WATCH + 300)
    public void onAnOpenSeaItKnowsOfNothing(TestContext context) { run(context, "Seanothing", false); }

    private static void run(TestContext context, String name, boolean trees) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 200);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 100, 0).toImmutable();
        int deep = NativePocketBelowGameTests.DEEP;
        int[] n = {0, 0, 0, 300};
        double[] far = {0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    BlockPos low = o.add(-WEST - 1, -deep - 6, -ALONG - 1), high = o.add(EAST + 1, 0, ALONG + 1);
                    for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        for (BlockPos p : BlockPos.iterate(low, high.up(4))) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    for (BlockPos p : BlockPos.iterate(low, high)) {
                        int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                        world.setBlockState(p, (x >= -WEST && x <= EAST && Math.abs(z) <= ALONG && y > -deep ? Blocks.WATER : Blocks.STONE).getDefaultState(), quiet);
                    }
                    NativePocketBelowGameTests.pocket(world, o);
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.teleport(world, o.getX() + 0.5, o.getY() - 0.6, o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    f.runtime.campaignForTest(f.id).forgetDry();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (trees) f.runtime.campaignForTest(f.id).toldOfTrees(o.add(-TREES, 1, 0), "Echo", world.getServer().getTicks());
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    if (player != null && player.isAlive()) {
                        BlockPos now = player.getBlockPos().subtract(o);
                        if (n[0] % 100 == 0) seen.append(n[0]).append(": ").append(now.toShortString()).append(' ')
                                .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                        n[1] = Math.min(n[1], now.getY());
                        if (now.getY() <= -4) n[2]++;
                        n[3] = Math.min(n[3], player.getAir());
                        far[0] = Math.max(far[0], Math.hypot(now.getX(), now.getZ()));
                        if (n[0] == WATCH) KindredMod.LOGGER.info("OPENSEA {}: at {} after {} ticks, {} from the trees, farthest from its start {}, lowest {}, {} ticks four or more down, least air {}, health {}; {}",
                                name, now.toShortString(), WATCH, Math.round(Math.hypot(now.getX() + TREES, now.getZ())), Math.round(far[0]), n[1], n[2], n[3], player.getHealth(), seen);
                    } else if (n[0] <= WATCH) {
                        KindredMod.LOGGER.info("OPENSEA {}: died after {} ticks, lowest {}; {}", name, n[0], n[1], seen);
                        n[0] = WATCH + 1;
                    }
                    context.assertTrue(++n[0] > WATCH, "Watched");
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
