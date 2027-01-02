package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a player that has been mining under the place it then starts to build, and needs stone for it, gets the
 * stone and finishes, rather than asking for a walk it cannot begin, again and again.
 *
 * Technical: E-08c1, from run 53258313310 (world 101), where one player asked for the walk off its site 39,031 times from
 * four blocks under its cabin's floor. Staged: a wall of cobblestone to build, none held, and the player at the foot of a
 * one-wide shaft four deep beside the site, where the navigator finds no first step.
 */
public final class NativeBuildBelowFloorGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "buildBelowFloor", tickLimit = 6000)
    public void aBuilderShutBelowItsFloorGetsItsStoneAndBuilds(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5800);
        var blocks = new java.util.ArrayList<dev.kindred.core.construction.Blueprint.Block>();
        for (int x = 0; x <= 2; x++) blocks.add(new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(x, 0, 0),
                dev.kindred.core.construction.BlockSpec.of("minecraft:cobblestone")));
        var wall = new dev.kindred.core.construction.Blueprint("three cobblestone over a shaft", "test", "", "", blocks, java.util.List.of());
        BlockPos[] origin = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Delver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 8));
                    FixtureGround.keep(context, o.add(-8, 0, -8), o.add(12, 12, 12));
                    // Stone to stand on at y 6, five deep under it.
                    for (int x = -8; x <= 12; x++) for (int z = -8; z <= 12; z++) {
                        for (int y = 0; y <= 5; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
                        for (int y = 6; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    origin[0] = o.add(4, 6, 4);
                    // The shaft: two out from the wall's west end, its foot four under the floor.
                    BlockPos foot = origin[0].add(-2, -4, 0);
                    for (int y = 0; y <= 3; y++) world.setBlockState(foot.up(y), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0, 0);
                    context.assertTrue(f.runtime.startBuild(f.source, f.id, wall, origin[0], 0) == 1, "Build started");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.buildStatus(f.id).isEmpty(), "Built: " + f.runtime.buildStatus(f.id).orElse("")
                        + " / " + f.runtime.nativeLastResult(f.id) + " / at " + f.player().getBlockPos().subtract(origin[0]).toShortString()))
                .createAndAdd(() -> {
                    for (var b : wall.placed(BuildRunner.pos(origin[0]), 0)) {
                        context.assertTrue(context.getWorld().getBlockState(BuildRunner.blockPos(b.at())).isOf(Blocks.COBBLESTONE), "The wall stands at " + b.at());
                    }
                    // Nothing taken from under the three wall cells, on the way up or for its stone.
                    for (var b : wall.placed(BuildRunner.pos(origin[0]), 0)) {
                        context.assertTrue(context.getWorld().getBlockState(BuildRunner.blockPos(b.at()).down()).isOf(Blocks.STONE), "The ground under the wall at " + b.at());
                    }
                    KindredMod.LOGGER.info("Delver: the wall built after its stone, from four below its floor");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
