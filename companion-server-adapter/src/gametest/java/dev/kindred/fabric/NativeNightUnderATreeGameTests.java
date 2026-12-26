package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a tree is no roof. At night, standing under a trunk or a branch in the open, an AI player digs itself in and
 * shuts the hole, as it would on open ground, instead of waiting there or going on with its work.
 *
 * Technical: F-25c6k34, STAGED from the Overworld deaths of main-t72c and e40c14. The cases and the bars are in its evidence.
 * The ground is dirt six deep, no mob near, the night running from midnight to dawn.
 */
public final class NativeNightUnderATreeGameTests implements FabricGameTest {
    static final int SHUT = 1_200, MOVING = 400;
    private static final long FROM = 18_000, DAWN = 23_460;
    private static final int HALF = 16, DEEP = 6, HIGH = 21, BRANCH = 19;

    /** What stands over it, and what its goal wants next. */
    private enum Scene { TRUNK, TRUNK_STONE, BRANCH, HELD, BED, LOGROOM, BELOW }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeTrunk", tickLimit = 6_600)
    public void underATrunkAtNightItDigsInAndShutsTheHole(TestContext context) { night(context, "Trunkside", Scene.TRUNK); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeTrunkStone", tickLimit = 6_600)
    public void underATrunkAtNightWithStoneNextItDigsIn(TestContext context) { night(context, "Trunkstone", Scene.TRUNK_STONE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeBranch", tickLimit = 6_600)
    public void underABranchHighUpAtNightItDigsInAndShutsTheHole(TestContext context) { night(context, "Branchside", Scene.BRANCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeHeld", tickLimit = 6_600)
    public void underATrunkInTheOpenItIsNotDugInForTheNight(TestContext context) { night(context, "Heldside", Scene.HELD); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeBed", tickLimit = 6_600)
    public void underATrunkWithItsBedItSleepsInTheGround(TestContext context) { night(context, "Bedside", Scene.BED); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeLogroom", tickLimit = 6_600)
    public void inAShutRoomWithALogCeilingItStaysIn(TestContext context) { night(context, "Logroom", Scene.LOGROOM); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "underATreeBelow", tickLimit = 6_600)
    public void belowGroundAtNightfallItMinesOn(TestContext context) { night(context, "Minesbelow", Scene.BELOW); }

    private static boolean open(TestContext context, BlockPos cell) {
        return context.getWorld().getBlockState(cell).getCollisionShape(context.getWorld(), cell).isEmpty();
    }

    private static int waysIn(TestContext context, BlockPos feet) {
        int ways = open(context, feet.up(2)) ? 1 : 0;
        for (Direction side : Direction.Type.HORIZONTAL) if (open(context, feet.offset(side)) || open(context, feet.up().offset(side))) ways++;
        return ways;
    }

    /** {@code o} is the cell its feet are in: on the ground, or for BELOW four under it. */
    private static void lay(TestContext context, BlockPos o, Scene scene) {
        var world = context.getWorld();
        BlockPos low = o.add(-HALF, -DEEP, -HALF), high = o.add(HALF, HIGH, HALF);
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) world.setBlockState(cell, (cell.getY() < o.getY() ? Blocks.DIRT : Blocks.AIR).getDefaultState());
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        switch (scene) {
            case TRUNK, TRUNK_STONE, HELD, BED -> {
                for (int y = 4; y <= 7; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) world.setBlockState(o.add(x, y, z), leaves);
                for (int y = 2; y <= 6; y++) world.setBlockState(o.up(y), Blocks.OAK_LOG.getDefaultState());
            }
            case BRANCH -> {
                for (int y = 8; y <= BRANCH + 1; y += 3) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) world.setBlockState(o.add(x, y, z), leaves);
                world.setBlockState(o.up(BRANCH), Blocks.OAK_LOG.getDefaultState());
            }
            case LOGROOM -> {
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y <= 4; y++) {
                    if (x != 0 || z != 0 || y > 1) world.setBlockState(o.add(x, y, z), (y == 2 ? Blocks.OAK_LOG : Blocks.STONE).getDefaultState());
                }
            }
            case BELOW -> {
                for (BlockPos cell : BlockPos.iterate(low, high.withY(o.getY() + 4))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                for (int x = 0; x <= 5; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                for (int z = -1; z <= 1; z += 2) for (int x = 3; x <= 5; x++) world.setBlockState(o.add(x, 0, z), Blocks.IRON_ORE.getDefaultState());
                for (int y = 5; y <= 9; y++) world.setBlockState(o.up(y), Blocks.OAK_LOG.getDefaultState());
            }
        }
    }

    private static void night(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, (int) (DAWN - FROM) + 800);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] ticks = {0}, open = {0}, shutAt = {-1}, heldOpen = {0}, digs = {0}, slept = {-1}, inGround = {0};
        String[] failed = {null}, last = {""};
        StringBuilder trail = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    lay(context, o, scene);
                    var world = context.getWorld();
                    var player = f.player();
                    var held = player.getInventory();
                    held.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    if (scene == Scene.TRUNK_STONE) {
                        held.setStack(0, new ItemStack(Items.WOODEN_PICKAXE));
                        held.setStack(1, new ItemStack(Items.STICK, 8));
                        held.setStack(2, new ItemStack(Items.OAK_LOG, 16));
                    }
                    if (scene == Scene.BED) held.setStack(0, new ItemStack(Items.WHITE_BED));
                    if (scene == Scene.BELOW) {
                        held.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                        held.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                        held.setStack(40, new ItemStack(Items.SHIELD));
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    world.setWeather(12_000, 0, false, false);
                    world.setTimeOfDay(FROM);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "Set in place"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(FROM);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // STAGED: a dig for the night begun beside the tree tonight, and it back under the trunk.
                    if (scene == Scene.HELD) f.runtime.campaignForTest(f.id).nightShelterAtForTest(o);
                })
                .createAndAdd(() -> {
                    int t = ticks[0]++;
                    context.getWorld().setTimeOfDay(FROM + t);
                    var player = f.player();
                    BlockPos feet = player.getBlockPos();
                    int ways = waysIn(context, feet);
                    boolean below = feet.getY() < o.getY(), shut = ways == 0 && below;
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (progress.contains("Dig in for the night")) digs[0]++;
                        if (trail.length() < 1500) trail.append(' ').append(t).append(" @").append(feet.subtract(o).toShortString()).append(' ').append(progress).append(';');
                    }
                    if (shut) inGround[0]++;
                    open[0] = shut ? 0 : open[0] + 1;
                    if (shut && shutAt[0] < 0) shutAt[0] = t;
                    if (!below && ways > 0 && f.runtime.dugInForTheNightForTest(f.id)) heldOpen[0]++;
                    if (slept[0] < 0 && player.isSleeping()) slept[0] = below ? t : 100_000 + t;
                    String at = " (tick " + t + ", at " + feet.subtract(o).toShortString() + ", ways in " + ways + ")";
                    if (failed[0] == null) {
                        if (!player.isAlive()) failed[0] = "Dead" + at;
                        else if (scene == Scene.HELD && heldOpen[0] > 0) failed[0] = "Dug in for the night, it says, in the open" + at;
                        else if (scene == Scene.LOGROOM && (digs[0] > 0 || !feet.equals(o))) failed[0] = "Dug or gone from its shut room" + at;
                        else if (scene == Scene.BELOW && digs[0] > 0) failed[0] = "A dig for the night from below" + at;
                        else if (scene == Scene.BED && slept[0] >= 100_000) failed[0] = "Asleep in the open" + at;
                        else if (scene == Scene.BED && slept[0] < 0 && t > SHUT) failed[0] = "Not asleep within " + SHUT + at;
                        else if ((scene == Scene.TRUNK || scene == Scene.BRANCH || scene == Scene.HELD) && shutAt[0] < 0 && t > SHUT) failed[0] = "Not shut in within " + SHUT + at;
                        else if ((scene == Scene.TRUNK || scene == Scene.BRANCH || scene == Scene.HELD) && shutAt[0] >= 0 && open[0] > MOVING) failed[0] = "Open again for more than " + MOVING + at;
                    }
                    boolean over = failed[0] != null || FROM + t >= DAWN || scene == Scene.BED && slept[0] >= 0
                            || scene == Scene.BELOW && player.getInventory().count(Items.RAW_IRON) > 0 || (scene == Scene.LOGROOM || scene == Scene.BELOW) && t >= SHUT;
                    context.assertTrue(over, "Watching: " + t);
                    if (scene == Scene.BELOW && failed[0] == null && player.getInventory().count(Items.RAW_IRON) == 0) failed[0] = "No iron mined within " + SHUT + at;
                    KindredMod.LOGGER.info("Night under a tree ({}): {}; shut in first at {}, {} of {} ticks shut in the ground, digs asked {}, dug in by its own word in the open {} ticks, asleep at {}; its steps:{}",
                            name, failed[0] == null ? "passed" : "failed: " + failed[0], shutAt[0], inGround[0], t, digs[0], heldOpen[0], slept[0], trail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(failed[0] == null, GameTestMessages.cap(name + ": " + failed[0] + "; its steps:" + trail)))
                .completeIfSuccessful();
    }
}
