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
 * four blocks under its cabin's floor. The blocks round that player were not read, so each shaft here is a guess at the
 * place. Staged: three cobblestone to build, none held, and the player at the foot of a one-wide shaft two, three or four
 * deep, on each side of the build and two or three out. Two hollows with a step out guard the other way: one deep and two.
 * Each play logs the ticks it took and every cell it changed, for the base and the repair to be compared.
 */
public final class NativeBuildBelowFloorGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftTwoDeepWest", tickLimit = 6000)
    public void aShaftTwoDeepWest(TestContext context) {
        play(context, "aShaftTwoDeepWest", 2, -1, 0, 2, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftTwoDeepEast", tickLimit = 6000)
    public void aShaftTwoDeepEast(TestContext context) {
        play(context, "aShaftTwoDeepEast", 2, 1, 0, 3, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftTwoDeepNorth", tickLimit = 6000)
    public void aShaftTwoDeepNorth(TestContext context) {
        play(context, "aShaftTwoDeepNorth", 2, 0, -1, 2, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftTwoDeepSouth", tickLimit = 6000)
    public void aShaftTwoDeepSouth(TestContext context) {
        play(context, "aShaftTwoDeepSouth", 2, 0, 1, 3, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftThreeDeepWest", tickLimit = 6000)
    public void aShaftThreeDeepWest(TestContext context) {
        play(context, "aShaftThreeDeepWest", 3, -1, 0, 3, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftThreeDeepEast", tickLimit = 6000)
    public void aShaftThreeDeepEast(TestContext context) {
        play(context, "aShaftThreeDeepEast", 3, 1, 0, 2, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftThreeDeepNorth", tickLimit = 6000)
    public void aShaftThreeDeepNorth(TestContext context) {
        play(context, "aShaftThreeDeepNorth", 3, 0, -1, 3, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftThreeDeepSouth", tickLimit = 6000)
    public void aShaftThreeDeepSouth(TestContext context) {
        play(context, "aShaftThreeDeepSouth", 3, 0, 1, 2, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftFourDeepWest", tickLimit = 6000)
    public void aShaftFourDeepWest(TestContext context) {
        play(context, "aShaftFourDeepWest", 4, -1, 0, 2, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftFourDeepEast", tickLimit = 6000)
    public void aShaftFourDeepEast(TestContext context) {
        play(context, "aShaftFourDeepEast", 4, 1, 0, 3, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftFourDeepNorth", tickLimit = 6000)
    public void aShaftFourDeepNorth(TestContext context) {
        play(context, "aShaftFourDeepNorth", 4, 0, -1, 2, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aShaftFourDeepSouth", tickLimit = 6000)
    public void aShaftFourDeepSouth(TestContext context) {
        play(context, "aShaftFourDeepSouth", 4, 0, 1, 3, false);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aHollowOneDeepWithAStepOut", tickLimit = 6000)
    public void aHollowOneDeepWithAStepOut(TestContext context) {
        play(context, "aHollowOneDeepWithAStepOut", 1, -1, 0, 2, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "belowFloor_aHollowTwoDeepWithAStepOut", tickLimit = 6000)
    public void aHollowTwoDeepWithAStepOut(TestContext context) {
        play(context, "aHollowTwoDeepWithAStepOut", 2, -1, 0, 2, true);
    }

    /**
     * The player {@code depth} below the floor, {@code out} cells beyond the build's end on the side ({@code dx},
     * {@code dz}); with {@code stair}, a cell one shallower beside it, further out.
     */
    private static void play(TestContext context, String name, int depth, int dx, int dz, int out, boolean stair) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5800);
        var blocks = new java.util.ArrayList<dev.kindred.core.construction.Blueprint.Block>();
        for (int x = 0; x <= 2; x++) blocks.add(new dev.kindred.core.construction.Blueprint.Block(new dev.kindred.core.construction.Pos(x, 0, 0),
                dev.kindred.core.construction.BlockSpec.of("minecraft:cobblestone")));
        var wall = new dev.kindred.core.construction.Blueprint("three cobblestone over a shaft", "test", "", "", blocks, java.util.List.of());
        BlockPos[] origin = new BlockPos[1];
        BlockPos[] corner = new BlockPos[1];
        long[] started = new long[1];
        var before = new java.util.HashMap<BlockPos, net.minecraft.block.Block>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Delver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 8));
                    corner[0] = o;
                    FixtureGround.keep(context, o.add(-8, 0, -8), o.add(14, 12, 14));
                    // Stone to stand on at y 6, six deep under it.
                    for (int x = -8; x <= 14; x++) for (int z = -8; z <= 14; z++) {
                        for (int y = 0; y <= 5; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
                        for (int y = 6; y <= 12; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    origin[0] = o.add(4, 6, 4);
                    // Beyond the wall's end that faces that side: the wall runs three cells east from its origin.
                    BlockPos foot = origin[0].add(dx < 0 ? -out : dx > 0 ? 2 + out : 1, -depth, dz * out);
                    for (int y = 0; y < depth; y++) world.setBlockState(foot.up(y), Blocks.AIR.getDefaultState());
                    if (stair) for (int y = 1; y < depth; y++) world.setBlockState(foot.add(dx, y, dz), Blocks.AIR.getDefaultState());
                    for (BlockPos at : BlockPos.iterate(o.add(-8, 0, -8), o.add(14, 12, 14))) before.put(at.toImmutable(), world.getBlockState(at).getBlock());
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0, 0);
                    started[0] = world.getTime();
                    context.assertTrue(f.runtime.startBuild(f.source, f.id, wall, origin[0], 0) == 1, "Build started");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.buildStatus(f.id).isEmpty(), "Built: " + f.runtime.buildStatus(f.id).orElse("")
                        + " / " + f.runtime.nativeLastResult(f.id) + " / at " + f.player().getBlockPos().subtract(origin[0]).toShortString()))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (var b : wall.placed(BuildRunner.pos(origin[0]), 0)) {
                        context.assertTrue(world.getBlockState(BuildRunner.blockPos(b.at())).isOf(Blocks.COBBLESTONE), "The wall stands at " + b.at());
                        context.assertTrue(world.getBlockState(BuildRunner.blockPos(b.at()).down()).isOf(Blocks.STONE), "The ground under the wall at " + b.at());
                    }
                    var changed = new java.util.TreeSet<String>();
                    for (var was : before.entrySet()) {
                        var now = world.getBlockState(was.getKey()).getBlock();
                        if (now != was.getValue()) changed.add(was.getKey().subtract(origin[0]).toShortString().replace(" ", "")
                                + (now == Blocks.AIR ? "-dug" : "-placed"));
                    }
                    KindredMod.LOGGER.info("E-08c1 play {}: ticks {} cells {}", name, world.getTime() - started[0], String.join(" ", changed));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
