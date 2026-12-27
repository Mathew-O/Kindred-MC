package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * In plain terms: a player standing in tall grass with rock all round it, its lit portal close by and below, clears the grass off and digs its way
 * there. Standing in sugar cane, which people plant, it leaves the cane whole.
 *
 * Technical: F-25c4go. On main-t76's seed 404 Kindred stood so for 72 minutes, to the end, six across and four over its portal: every dig was refused as
 * "out of sight", the line to it meeting the tall grass round its own eyes, and set aside. STAGED: rock raised clear of the ground, two cells for the player with
 * the plant in them, and the portal in a cave of its own, two blocks of rock off and stepped down to four below; the bag is the fixtures' kit.
 */
public final class NativeCoverInLineGameTests implements FabricGameTest {
    private static final int WATCH = 3600;

    /** Through its portal within {@value #WATCH} ticks. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverInLineGrass", tickLimit = WATCH + 200)
    public void inTallGrassWithRockAllRoundItDigsToItsPortal(TestContext context) { run(context, "Grassed", Blocks.TALL_GRASS); }

    /** A guard: the cane it stands in, all of it, is there at the watch's end. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverInLineCane", tickLimit = WATCH + 200)
    public void inSugarCaneItLeavesTheCaneWhole(TestContext context) { run(context, "Caned", Blocks.SUGAR_CANE); }

    /** A guard: the same in a rose bush, a flower somebody may have planted. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverInLineRoses", tickLimit = WATCH + 200)
    public void inARoseBushItLeavesTheRosesWhole(TestContext context) { run(context, "Rosed", Blocks.ROSE_BUSH); }

    /**
     * Guards, by the step given out for a dig its plant hides: with ripe wheat or a torch in the line the dig itself, as before; with grass the grass, but not from a vine it hangs on. And for one
     * block no more than three off, however often the grass is there again.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "coverInLineStep", tickLimit = 200)
    public void theStepGivenIsTheDigItselfWithWheatOrATorchInTheLine(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 150);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Stepped"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                // Its edit rules are the goal's: without one it may break nothing, and every guard here would hold.
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.campaignForTest(f.id).lastTick() > 0, "Its first pass made"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    BlockPos o = player.getBlockPos();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    // The block two off at its feet's height, one more on it, and the plant between.
                    BlockPos plant = o.east(), block = o.east(2), wall = o.west().up();
                    for (BlockPos rock : new BlockPos[] {block, block.up(), wall}) world.setBlockState(rock, Blocks.STONE.getDefaultState(), quiet);
                    world.setBlockState(plant, Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE, 7), quiet);
                    given(context, f, block, plant, block);
                    world.setBlockState(plant, Blocks.AIR.getDefaultState(), quiet);
                    world.setBlockState(o.up(), Blocks.WALL_TORCH.getDefaultState().with(net.minecraft.block.WallTorchBlock.FACING, Direction.EAST), quiet);
                    given(context, f, wall, o.up(), wall);
                    world.setBlockState(o.up(), Blocks.AIR.getDefaultState(), quiet);
                    world.setBlockState(plant, plant(Blocks.TALL_GRASS, 0), quiet);
                    world.setBlockState(block, Blocks.STONE.getDefaultState(), quiet);
                    world.setBlockState(o, Blocks.VINE.getDefaultState(), quiet);
                    // The block at its feet is read once a place: moved off and back, it is read again.
                    for (int up = 3; up >= 0; up -= 3) player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + up, o.getZ() + 0.5, -90, 0);
                    context.assertTrue(player.isClimbing(), "STAGING: on a vine");
                    given(context, f, block, plant, block);
                    world.setBlockState(o, Blocks.AIR.getDefaultState(), quiet);
                    for (int up = 3; up >= 0; up -= 3) player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + up, o.getZ() + 0.5, -90, 0);
                    context.assertTrue(!player.isClimbing(), "STAGING: off it");
                    // Given and not begun, it counts for nothing; off, it does.
                    for (int time = 0; time <= PortalRunCampaign.COVERS_MOST; time++) given(context, f, block, plant, plant);
                    for (int time = 1; time <= PortalRunCampaign.COVERS_MOST; time++) {
                        var campaign = f.runtime.campaignForTest(f.id);
                        campaign.taskFinished(given(context, f, block, plant, plant), true, campaign.lastTick());
                    }
                    given(context, f, block, plant, block);
                    for (BlockPos cell : new BlockPos[] {plant, block, block.up(), wall, o.up()}) world.setBlockState(cell, Blocks.AIR.getDefaultState(), quiet);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The dig of {@code block}, hidden by what is at {@code hides}: the step given for it breaks {@code broken}. */
    private static PortalRunCampaign.Task given(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos block, BlockPos hides, BlockPos broken) {
        var body = f.runtime.nativeBodyForTest(f.id);
        String what = "" + context.getWorld().getBlockState(hides);
        context.assertTrue(!body.miningEligible(block) && hides.equals(body.firstOnLine(block)), "STAGING: hidden by " + what + ": " + body.miningRefusal(block));
        var step = f.runtime.campaignForTest(f.id).coverFirstForTest(body, new PortalRunCampaign.Task("native_break",
                java.util.Map.of("x", "" + block.getX(), "y", "" + block.getY(), "z", "" + block.getZ()), "Make a way: dig"));
        var at = new BlockPos(Integer.parseInt(step.args().get("x")), Integer.parseInt(step.args().get("y")), Integer.parseInt(step.args().get("z")));
        context.assertTrue(at.equals(broken), "With " + what + " in the line the step breaks " + broken.toShortString() + ": " + step);
        return step;
    }

    /** A guard: what somebody may have planted or put down is no cover to brush off. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void whatIsPlantedOrPutDownIsNotBrushedOff(TestContext context) {
        for (Block kept : new Block[] {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS, Blocks.MELON_STEM, Blocks.PUMPKIN_STEM, Blocks.PITCHER_CROP,
                Blocks.TORCHFLOWER_CROP, Blocks.NETHER_WART, Blocks.SUGAR_CANE, Blocks.SWEET_BERRY_BUSH, Blocks.OAK_SAPLING, Blocks.BAMBOO_SAPLING, Blocks.POPPY,
                Blocks.ROSE_BUSH, Blocks.SUNFLOWER, Blocks.TORCH, Blocks.WALL_TORCH, Blocks.REDSTONE_WIRE, Blocks.RAIL, Blocks.TRIPWIRE, Blocks.LEVER, Blocks.OAK_SIGN,
                Blocks.WHITE_CARPET, Blocks.BROWN_MUSHROOM}) {
            context.assertTrue(!PortalRunCampaign.wildCover(kept.getDefaultState()), "Left alone: " + kept);
        }
        for (Block wild : new Block[] {Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.SNOW, Blocks.VINE, Blocks.CAVE_VINES_PLANT, Blocks.SCULK_VEIN, Blocks.GLOW_LICHEN}) {
            context.assertTrue(PortalRunCampaign.wildCover(wild.getDefaultState()), "Brushed off: " + wild);
        }
        context.complete();
    }

    private static void run(TestContext context, String name, Block plant) {
        boolean grass = plant == Blocks.TALL_GRASS, cane = plant == Blocks.SUGAR_CANE;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        var refused = new java.util.concurrent.CopyOnWriteArrayList<String>();
        NativeUnderSnowGameTests.listen(context, name + " native_break refused: ", refused);
        BlockPos[] at = new BlockPos[1];
        int[] ticks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = at[0] = f.player().getBlockPos().up(105).toImmutable();
                    BlockPos low = o.add(-11, -8, -8), top = o.add(8, 8, 8);
                    FixtureGround.keep(context, low, top);
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    for (BlockPos cell : BlockPos.iterate(low, top)) world.setBlockState(cell, Blocks.STONE.getDefaultState(), quiet);
                    // The cave, stepped down from its near side to the portal's floor: stood in at one, three and four below.
                    for (BlockPos cell : BlockPos.iterate(o.add(-9, -4, -3), o.add(-3, 2, 3))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY();
                        if (y >= (x == -3 ? -1 : x == -4 ? -3 : -4)) world.setBlockState(cell, Blocks.AIR.getDefaultState(), quiet);
                    }
                    BlockPos frame = o.add(-6, -5, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    if (cane) {
                        world.setBlockState(o.down().south(), Blocks.WATER.getDefaultState(), quiet);
                        world.setBlockState(o.down(), Blocks.SAND.getDefaultState(), quiet);
                    } else {
                        world.setBlockState(o.down(), Blocks.MOSS_BLOCK.getDefaultState(), quiet);
                    }
                    for (int up = 0; up <= 1; up++) world.setBlockState(o.up(up), plant(plant, up), quiet);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).east(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "In its two cells"))
                .createAndAdd(() -> {
                    whole(context, at[0], plant, "STAGING: ");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    ticks[0]++;
                    context.assertTrue(player != null, "Its body still there");
                    if (!grass) {
                        context.assertTrue(ticks[0] >= WATCH, "Watching on: " + ticks[0]);
                        KindredMod.LOGGER.info("COVERLINE {} after {} ticks at {}, {} digs refused", name, ticks[0], player.getBlockPos().subtract(at[0]).toShortString(), refused.size());
                        whole(context, at[0], plant, "Left whole: ");
                        context.assertTrue(refused.stream().anyMatch(line -> line.contains(net.minecraft.registry.Registries.BLOCK.getId(plant).getPath())), "STAGING: a dig it asked for was hidden by it: " + refused);
                    } else {
                        context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER, "Through its portal in " + WATCH + " ticks: now " + player.getBlockPos().subtract(at[0]).toShortString()
                                + " from where it stood, " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; refused " + refused.size() + " digs, first " + refused.stream().findFirst().orElse("none"));
                        KindredMod.LOGGER.info("COVERLINE {} through its portal in {} ticks, {} digs refused", name, ticks[0], refused.size());
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static BlockState plant(Block plant, int up) {
        var state = plant.getDefaultState();
        return state.contains(TallPlantBlock.HALF) ? state.with(TallPlantBlock.HALF, up == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER) : state;
    }

    private static void whole(TestContext context, BlockPos at, Block plant, String said) {
        for (int up = 0; up <= 1; up++) context.assertTrue(context.getWorld().getBlockState(at.up(up)).isOf(plant), said + "the plant " + up + " over its feet");
    }
}
