package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;

/**
 * F-25c4eo3: half in the side arm of a flooded channel one block wide, its shoulder on the corner, the current against it. Every scene here is
 * STAGED: the channel of 101 Kindred's standstill (main-t76, tick 235,820), block for block under a roof two over its floor, in solid stone, the
 * player set down where it stood; the walk alone, upstream round the next corner.
 */
public final class NativeCornerCurrentGameTests implements FabricGameTest {
    /** How long it has: with nothing in its way the walk is under forty ticks. */
    private static final int THERE_BY = 400;

    /** The current holds it to the corner. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cornerCurrent", tickLimit = 1200)
    public void itsShoulderOnACornerInACurrentItGoesOn(TestContext context) {
        run(context, "Shouldered", Water.CURRENT);
    }

    /** A guard: the same channel, its water still. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cornerStill", tickLimit = 1200)
    public void itsShoulderOnACornerInStillWaterItGoesOn(TestContext context) {
        run(context, "Stillwater", Water.STILL);
    }

    /** Two deep, its head under where it begins, and air over it there. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "cornerDeep", tickLimit = 1200)
    public void itsShoulderOnACornerItsHeadUnderItGoesOn(TestContext context) {
        run(context, "Headunder", Water.DEEP);
    }

    private enum Water { CURRENT, STILL, DEEP }

    private static void run(TestContext context, String name, Water water) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1100);
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 12, 20));
        BlockPos goal = o.add(1, 0, -2);
        int[] n = {0, 300, 0};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-6, -3, -7), o.add(6, 5, 6));
                    build(context.getWorld(), o, water);
                })
                .createAndAdd(() -> context.assertTrue(n[2]++ > 120, "The water runs out along the channel"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    int here = world.getFluidState(o).getLevel(), next = world.getFluidState(o.east()).getLevel();
                    context.assertTrue(water == Water.STILL ? here == 8 && next == 8 : here > 0 && here < next, "Its water as staged: " + here + ", " + next);
                    var player = f.player();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + 0.7, o.getY(), o.getZ() + 0.985, -121, 18);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Dead or gone after " + n[0] + " ticks: " + seen);
                    String doing = String.valueOf(f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id));
                    boolean there = player.getBlockPos().isWithinDistance(goal, 1.2);
                    if (n[0] % 20 == 0 && !doing.contains("native_goto") && !there) {
                        f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(goal.getX()), "y", String.valueOf(goal.getY()),
                                "z", String.valueOf(goal.getZ()), "range", "1"));
                    }
                    if (n[0]++ % 20 == 0) seen.append(n[0]).append(": ").append(String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", player.getX() - o.getX(),
                            player.getY() - o.getY(), player.getZ() - o.getZ())).append(player.isSubmergedInWater() ? " under" : "").append("; ");
                    n[1] = Math.min(n[1], player.getAir());
                    context.assertTrue(player.getHealth() >= 20, "Hurt: " + seen);
                    if (n[0] > THERE_BY) throw new net.minecraft.test.GameTestException("Not there after " + THERE_BY + " ticks: " + seen);
                    context.assertTrue(there, "On its way");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("CORNER {}: there after {} ticks, least air {}", name, n[0], n[1]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** The channel's cells, x and z from where it stands: upstream first. */
    private static final int[][] CHANNEL = {{1, -2}, {1, -1}, {1, 0}, {0, 0}, {-1, 0}, {-2, 0}, {-2, -1}, {0, 1}, {0, 2}};

    private static void build(ServerWorld world, BlockPos o, Water water) {
        for (BlockPos at : BlockPos.iterate(o.add(-6, -3, -7), o.add(6, 5, 6))) world.setBlockState(at, Blocks.STONE.getDefaultState());
        for (int[] c : CHANNEL) {
            BlockPos at = o.add(c[0], 0, c[1]);
            world.setBlockState(at, (water == Water.STILL ? Blocks.WATER : Blocks.AIR).getDefaultState());
            world.setBlockState(at.up(), Blocks.AIR.getDefaultState());
        }
        if (water == Water.DEEP) world.setBlockState(o.up(2), Blocks.AIR.getDefaultState());
        // Its spring, a block beyond the channel's upper end; for the deep one a level up as well, and nearer.
        if (water != Water.STILL) world.setBlockState(o.add(1, 0, -3), Blocks.WATER.getDefaultState());
        if (water == Water.DEEP) world.setBlockState(o.add(2, 1, 0), Blocks.WATER.getDefaultState());
    }
}
