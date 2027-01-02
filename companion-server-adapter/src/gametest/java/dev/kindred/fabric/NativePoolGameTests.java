package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Places in the water players were held or drowned at in full games (F-25c4eo, F-25c4et), each on the run's own ground as that game
 * left it, its outermost cells bedrock: two pools of one flooded cave on world 707, its own lit portal far below, and the tops of
 * three falls of e40c14's. Every scene here is STAGED.
 */
public final class NativePoolGameTests implements FabricGameTest {
    /** A recorded box: its least corner in the run's own coordinates, and its size. */
    record Ground(String file, int x0, int y0, int z0, int nx, int ny, int nz) { }
    private static final Ground POOLS = new Ground("e40c11r-707-pools", -16, -58, 48, 57, 143, 49);
    /** The run's portal: its frame's bottom-left corner. */
    private static final BlockPos FRAME = new BlockPos(-7, -54, 62);

    /**
     * STAGED as Sol drowned on world 707 at 7, 55, 77: on the way to the End, its leg's move elsewhere under way toward -5, 54, 86,
     * it has swum eleven blocks down a pool from the air at 9, 62, 79, and has 198 ticks of breath left. Its head out before
     * its breath is gone, and alive 600 ticks on.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolMove", tickLimit = 1400)
    public void onAMoveElsewhereItsBreathShortItGoesUpForAir(TestContext context) {
        run(context, "Pooler", List.of(new BlockPos(9, 62, 79), new BlockPos(9, 61, 79), new BlockPos(9, 60, 79), new BlockPos(9, 59, 79), new BlockPos(9, 58, 79),
                new BlockPos(8, 58, 79), new BlockPos(8, 57, 79), new BlockPos(8, 57, 78), new BlockPos(7, 57, 78), new BlockPos(7, 57, 77), new BlockPos(7, 56, 77),
                new BlockPos(7, 55, 77)), 198, new BlockPos(-5, 54, 86), 600, false);
    }

    /**
     * STAGED as Sol was held for 2,900 ticks about a pool on the same world, at 22, 61, 73: afloat in it, its portal far below and
     * to the west, the cave's way on under water. Out of the pool and not back in it within 1,500 ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolPortal", tickLimit = 3400)
    public void aboutAPoolOnTheWayToItsPortalItIsNotHeldThere(TestContext context) {
        run(context, "Holder", List.of(new BlockPos(23, 62, 73)), 300, null, 3000, true);
    }

    /**
     * STAGED as 606 Kindred was held 67 minutes, to the end of its game: afloat at the top of a fall twenty deep, "to dry ground" asked
     * for again and again. Out of the water a hundred ticks running inside 1,200, never hurt till then, and in the water for at most
     * 1,200 of the 2,400 ticks watched: out, and not straight back in.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolFall606", tickLimit = 3000)
    public void atTheTopOf606sFallItGetsOut(TestContext context) {
        top(context, "Faller", new Ground("e40c14-606-fall", 256, -40, -32, 49, 69, 49), new BlockPos(280, 12, -8));
    }

    /** STAGED as 8675309 Sol was held 29 minutes: the same, at the top of a fall fourteen deep into a cave. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolFall8675309", tickLimit = 3000)
    public void atTheTopOf8675309sFallItGetsOut(TestContext context) {
        top(context, "Dropper", new Ground("e40c14-8675309-fall", 3, 16, 41, 49, 49, 49), new BlockPos(27, 46, 65));
    }

    /** STAGED as 404 Sol was held 20 minutes and to the end of its game: the same, in a flooded shaft in rock, a cell wide. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolShaft404", tickLimit = 3000)
    public void in404sFloodedShaftItGetsOut(TestContext context) {
        top(context, "Shafter", new Ground("e40c14-404-fall", 123, 20, -15, 49, 47, 49), new BlockPos(147, 43, 9));
    }

    /**
     * HELD DOWN: STAGED as 404 Kindred drowned in gate 51281569594, ten of ten: at its frame's place in rock, the water come in, it steps into the
     * pocket it has cleared, on by a way two high and no more. The current pins it on a corner there, and there is room for its head over it. It
     * does not run out of breath, and it is alive 1,000 ticks on.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolPocket404", tickLimit = 1700)
    public void pinnedOnACornerInAPocketItKeepsItsHeadOut(TestContext context) {
        var ground = new Ground("gate-404-pocket", -12, 34, -12, 25, 19, 25);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1600);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, 300, 0};
        String[] fault = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Pinned"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - ground.x0(), 0, (p.getZ() >> 4 << 4) - ground.z0());
                    lay(context, ground, shift[0]);
                })
                // Under rock: its light worked out before it is set down there and starts (F-22c248).
                .createAndAdd(() -> FixtureGround.lightSettled(context, shift[0].up(40)))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.COOKED_COD));
                    bag.setStack(2, new ItemStack(Items.STICK, 18));
                    bag.setStack(3, new ItemStack(Items.OAK_LOG));
                    bag.setStack(6, new ItemStack(Items.STONE_SWORD));
                    bag.setStack(7, new ItemStack(Items.COBBLESTONE, 17));
                    bag.setStack(8, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(9, new ItemStack(Items.IRON_INGOT, 3));
                    bag.setStack(14, new ItemStack(Items.WATER_BUCKET));
                    bag.setStack(21, new ItemStack(Items.LAVA_BUCKET));
                    bag.setStack(23, new ItemStack(Items.CRAFTING_TABLE));
                    bag.setStack(28, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(31, new ItemStack(Items.COBBLESTONE, 64));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(17);
                    player.refreshPositionAndAngles(shift[0].getX() + 0.5, 40.17, shift[0].getZ() + 0.2, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Drowned after " + n[0] + " ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    if (n[0]++ % 20 == 0) seen.append(n[0]).append(": ").append(player.getBlockPos().subtract(shift[0]).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    n[1] = Math.min(n[1], player.getAir());
                    if (player.isSubmergedInWater()) n[2]++;
                    if (n[1] <= 0) fault[0] = "Its breath gone after " + n[0] + " ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    context.assertTrue(n[0] >= 1000, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POOL Pinned: least air {}, {} of {} ticks with its head under, at the end at {}", n[1], n[2], n[0], f.player().getBlockPos().subtract(shift[0]).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * STILL ROOF: STAGED, in stone: from a pocket of air a flooded passage two high, a place in it three high, rock over all of it and the water
     * still, then the open five on. It is put down from its pocket and two blocks in, and swims on by itself. In that higher place it is held for a stuck count, as by something in its way, and let go with 200 ticks of
     * breath. There is no air over it there: it is under that roof for 60 ticks more at most, and its head is out, on or back, within 250.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "poolStillRoof", tickLimit = 900)
    public void underAStillRoofItDoesNotLetGoOfTheLowWay(TestContext context) {
        context.getWorld().setTimeOfDay(1000); // Its own morning, not the hour the test before it left (F-22c209).
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(16, 14, 24)).toImmutable();
        BlockPos high = o.add(4, 0, 0);
        int[] n = {0, 0, 300, 0, 0}; // Ticks held, ticks since, the least air, ticks under the higher roof, cells it was put along.
        var way = List.of(new BlockPos(0, 1, 0), new BlockPos(0, 0, 0), new BlockPos(1, 0, 0), new BlockPos(2, 0, 0));
        String[] fault = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Roofed"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-6, -5, -6), o.add(22, 9, 6));
                    for (BlockPos at : BlockPos.iterate(o.add(-6, -5, -6), o.add(22, 9, 6))) world.setBlockState(at, Blocks.STONE.getDefaultState());
                    for (BlockPos at : BlockPos.iterate(o, o.add(12, 1, 0))) world.setBlockState(at, Blocks.WATER.getDefaultState());
                    world.setBlockState(high.up(2), Blocks.WATER.getDefaultState());
                    for (BlockPos at : BlockPos.iterate(o.up(2), o.up(3))) world.setBlockState(at, Blocks.AIR.getDefaultState());
                    for (BlockPos at : BlockPos.iterate(o.add(10, 2, -1), o.add(20, 8, 1))) world.setBlockState(at, Blocks.AIR.getDefaultState());
                })
                // Under rock: its light worked out before it is set down there and starts (F-22c248).
                .createAndAdd(() -> FixtureGround.lightSettled(context, o))
                .createAndAdd(() -> {
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.PORKCHOP, 4));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 0.8, o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    BlockPos at = player.getBlockPos().subtract(o);
                    // Down from its pocket and in: left to set out, it bobbed there 600 ticks and more in one play of forty, and never came to the place.
                    if (n[4] < way.size()) {
                        BlockPos to = o.add(way.get(n[4]++));
                        player.refreshPositionAndAngles(to.getX() + 0.5, to.getY() + 0.2, to.getZ() + 0.5, -90, 0);
                        player.setVelocity(Vec3d.ZERO);
                        player.setAir(300);
                        if (n[4] == way.size()) f.runtime.interruptForFixtures(f.id, "Put along its way");
                        context.assertTrue(false, "Put along its way");
                    }
                    if (n[0] == 0) context.assertTrue(at.getX() == 4 && player.isSubmergedInWater(), "Walking on by itself: at " + at.toShortString());
                    player.refreshPositionAndAngles(high.getX() + 0.5, high.getY() + 0.05, high.getZ() + 0.5, player.getYaw(), player.getPitch());
                    player.setVelocity(Vec3d.ZERO);
                    player.setAir(200);
                    context.assertTrue(n[0]++ >= 50, "Held");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Drowned after " + n[1] + " ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    if (n[1]++ % 10 == 0) seen.append(n[1]).append(": ").append(player.getPos().subtract(Vec3d.of(o)).toString()).append(" air ").append(player.getAir()).append("; ");
                    n[2] = Math.min(n[2], player.getAir());
                    if (player.getBlockPos().getX() == high.getX()) n[3]++;
                    if (n[3] > 60) fault[0] = "Up against the still roof " + n[3] + " ticks; ";
                    if (n[1] > 250) fault[0] = "Its head not out in 250 ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    context.assertTrue(!player.isSubmergedInWater(), "Its head out");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POOL Roofed: head out after {} ticks, {} of them under the higher roof, least air {}, at {}", n[1], n[3], n[2], f.player().getBlockPos().subtract(o).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * LEVEL LEG: STAGED on 505 Sol's own ground, from a pocket of air down a shaft, along a level leg deep under water and round a bend. It is out
     * beyond the bend within 250 ticks. Before, it hung a block over the level leg, dived for from there and swum up for from a hair less, for some
     * hundred ticks a cell, till its breath sent it back or was gone.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "poolLevelLeg505", tickLimit = 800)
    public void onALevelLegDeepUnderItSinksToItsWay(TestContext context) {
        var ground = new Ground("f29e-505-sol-pool", 0, 46, -65, 33, 17, 33);
        BlockPos pocket = new BlockPos(21, 56, -52);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 700);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, 300};
        String[] fault = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Leveller"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - ground.x0(), 0, (p.getZ() >> 4 << 4) - ground.z0());
                    lay(context, ground, shift[0]);
                })
                // Under rock: its light worked out before it is set down there and starts (F-22c248).
                .createAndAdd(() -> FixtureGround.lightSettled(context, pocket.add(shift[0])))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    var bag = player.getInventory();
                    bag.clear();
                    bag.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    bag.setStack(2, new ItemStack(Items.STONE_SWORD));
                    bag.setStack(3, new ItemStack(Items.OAK_LOG, 6));
                    bag.setStack(4, new ItemStack(Items.STICK, 51));
                    bag.setStack(5, new ItemStack(Items.COBBLESTONE, 64));
                    bag.setStack(6, new ItemStack(Items.PORKCHOP, 2));
                    bag.setStack(7, new ItemStack(Items.CRAFTING_TABLE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos to = pocket.add(shift[0]);
                    player.refreshPositionAndAngles(to.getX() + 0.5, to.getY() + 0.2, to.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    if (fault[0] == null && (player == null || player.isDead())) fault[0] = "Drowned after " + n[0] + " ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    BlockPos at = player.getBlockPos().subtract(shift[0]);
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    n[1] = Math.min(n[1], player.getAir());
                    if (n[0] > 250) fault[0] = "Not beyond the bend in 250 ticks; ";
                    context.assertTrue(fault[0] == null, fault[0] + seen);
                    context.assertTrue(!player.isSubmergedInWater() && at.getZ() >= -47, "Its head out beyond the bend");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POOL Leveller: out beyond the bend after {} ticks, least air {}, health {}", n[0], n[1], f.player().getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void top(TestContext context, String name, Ground ground, BlockPos at) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2800);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, 0, -1, 0};
        float[] health = {20};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - ground.x0(), 0, (p.getZ() >> 4 << 4) - ground.z0());
                    lay(context, ground, shift[0]);
                })
                // Under rock: its light worked out before it is set down there and starts (F-22c248).
                .createAndAdd(() -> FixtureGround.lightSettled(context, at.add(shift[0])))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    // Wood enough: with none, its next errand is a climb for logs, back up the very shaft it got out of.
                    inventory.setStack(3, new ItemStack(Items.OAK_LOG, 32));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    BlockPos to = at.add(shift[0]);
                    player.refreshPositionAndAngles(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                // Its home elsewhere, not the water it is set down in.
                .createAndAdd(() -> f.runtime.campaignForTest(f.id).homeForTest(at.add(shift[0]).add(60, 20, 0)))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    if (n[0]++ % 40 == 0) {
                        var bots = f.runtime.panelBots(Actor.console());
                        seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                                .append(player.getBlockPos().subtract(shift[0]).toShortString()).append(" air ").append(player.getAir()).append("; ");
                    }
                    health[0] = Math.min(health[0], player.getHealth());
                    n[1] = player.isTouchingWater() ? 0 : n[1] + 1;
                    if (player.isTouchingWater()) n[3]++;
                    if (n[2] < 0 && n[1] >= 100) n[2] = n[0] - n[1];
                    context.assertTrue(n[2] >= 0 || health[0] >= 20, "Hurt on its way out, " + health[0] + " health: " + seen);
                    context.assertTrue(n[2] >= 0 || n[0] <= 1200, "Not out of the water in 1200 ticks: " + seen);
                    context.assertTrue(n[3] <= 1200, "In the water " + n[3] + " of " + n[0] + " ticks: " + seen);
                    context.assertTrue(n[0] >= 2400, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POOL {}: out of the water after {} ticks, in it {} of {}, at the end at {}", name, n[2], n[3], n[0], f.player().getBlockPos().subtract(shift[0]).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, List<BlockPos> way, int breath, BlockPos move, int end, boolean pool) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, end + 300);
        BlockPos[] shift = new BlockPos[1];
        int[] n = {0, -1, 300, 0, 0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid, the run's own heights kept.
                    shift[0] = new BlockPos((p.getX() >> 4 << 4) + 4000 - POOLS.x0(), 0, (p.getZ() >> 4 << 4) - POOLS.z0());
                    lay(context, POOLS, shift[0]);
                })
                // Under rock: its light worked out before it is set down there and starts (F-22c248).
                .createAndAdd(() -> FixtureGround.lightSettled(context, way.getFirst().add(shift[0])))
                .createAndAdd(() -> {
                    BlockPos frame = FRAME.add(shift[0]);
                    NativeSealedPortalGameTests.stage(context, f, way.getFirst().add(shift[0]),
                            new PortalRunCampaign.PortalSite(frame, Direction.EAST, Direction.NORTH, frame.east().south()));
                    var inventory = f.player().getInventory();
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    // The End fight's own errands, which are not this scene's.
                    inventory.setStack(5, new ItemStack(Items.BOW));
                    inventory.setStack(6, new ItemStack(Items.ARROW, 64));
                    inventory.setStack(7, new ItemStack(Items.FLINT, 16));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // Along the way it is carried, a block a tick, its first cell for a few.
                    int step = Math.max(0, n[0]++ - 5);
                    BlockPos at = way.get(Math.min(step, way.size() - 1)).add(shift[0]);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    if (step == 1 && move != null) f.runtime.campaignForTest(f.id).legMoveForTest(player, move.add(shift[0]));
                    context.assertTrue(step >= way.size() - 1, "Not there yet");
                    player.setAir(breath);
                    n[0] = 0;
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    n[0]++;
                    n[2] = Math.min(n[2], player.getAir());
                    if (n[1] < 0 && !player.isSubmergedInWater()) n[1] = n[0];
                    BlockPos at = player.getBlockPos().subtract(shift[0]);
                    boolean there = at.getX() >= 20 && at.getX() <= 27 && at.getZ() >= 69 && at.getZ() <= 75 && at.getY() >= 58 && at.getY() <= 66;
                    if (there) {
                        n[3]++;
                        n[4] = n[0];
                    }
                    var bots = f.runtime.panelBots(Actor.console());
                    if (n[0] % 40 == 1) seen.append(n[0]).append(": ").append(bots.isEmpty() ? "" : bots.getFirst().goalProgress()).append(" @ ")
                            .append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (pool) context.assertTrue(n[3] <= 1500, "Held about the pool: " + n[3] + " of " + n[0] + " ticks there; " + seen);
                    else context.assertTrue(n[2] > 0, "Its breath gone after " + n[0] + " ticks: " + seen);
                    context.assertTrue(n[0] >= end, "Watching");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("POOL {}: head out after {} ticks, least air {}; about the pool {} ticks, last at {}", name, n[1], n[2], n[3], n[4]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The recorded ground. */
    static void lay(TestContext context, Ground ground, BlockPos shift) {
        var world = context.getWorld();
        BlockPos min = new BlockPos(ground.x0(), ground.y0(), ground.z0()).add(shift), max = new BlockPos(ground.x0() + ground.nx() - 1, ground.y0() + ground.ny() - 1, ground.z0() + ground.nz() - 1).add(shift);
        FixtureGround.farGround(context, min, max); // What ran out of it goes with it (F-22c232).
        try (var names = NativePoolGameTests.class.getResourceAsStream("/fixtures/" + ground.file() + ".txt");
             var cells = new java.util.zip.InflaterInputStream(NativePoolGameTests.class.getResourceAsStream("/fixtures/" + ground.file() + ".bin"))) {
            var states = new String(names.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().map(NativePoolGameTests::state).toArray(BlockState[]::new);
            byte[] b = cells.readAllBytes();
            var at = new BlockPos.Mutable();
            int i = 0;
            for (int y = 0; y < ground.ny(); y++) for (int z = 0; z < ground.nz(); z++) for (int x = 0; x < ground.nx(); x++, i += 2) {
                var state = states[(b[i] & 255) << 8 | b[i + 1] & 255];
                at.set(ground.x0() + x + shift.getX(), ground.y0() + y, ground.z0() + z + shift.getZ());
                if (world.getBlockState(at) != state) world.setBlockState(at, state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
            // Walled round, so nobody swims or walks off the recorded ground's edge.
            for (BlockPos p : BlockPos.iterate(min, max)) {
                boolean rim = p.getX() == min.getX() || p.getX() == max.getX() || p.getZ() == min.getZ() || p.getZ() == max.getZ() || p.getY() == min.getY();
                if (rim) world.setBlockState(p, Blocks.BEDROCK.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        } catch (java.io.IOException failed) {
            throw new AssertionError("The recorded ground could not be read", failed);
        }
    }

    private static BlockState state(String name) {
        try {
            return BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), "minecraft:" + name, true).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException failed) {
            throw new AssertionError(name, failed);
        }
    }
}
