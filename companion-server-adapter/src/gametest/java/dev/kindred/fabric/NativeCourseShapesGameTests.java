package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * In plain terms: a GameTest: a player walks three floating courses, an L corner, an S bend and a long diagonal across an
 * open square, and each walk's turning is measured: how many ticks, the sharpest turn in one tick, and how often the
 * heading swings one way and then back.
 *
 * Technical (F-22c131a, STAGED): how the walk steers along a route, apart from any one test's course. Each course is a
 * stone floor three blocks wide over open air (the square open), 20 over the player's plot, so the route keeps to it and
 * a straight line that would leave it is refused. Sampled every tick, as {@code aLongWalkSprintsJumpsAndTurnsSmoothly}
 * samples its walk: a reversal is a turn of more than 3 degrees in a tick against the last such turn. Each test asserts
 * only that the walk arrives; the counts are logged ("Course <shape>: …") for the steering's comparison across runs.
 */
public final class NativeCourseShapesGameTests implements FabricGameTest {
    /** An L: 18 east, then 16 north. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "courseL", tickLimit = 600)
    public void anLCornerIsWalkedRound(TestContext context) {
        walk(context, "L", "Cornerer", List.of(new int[] {0, 0}, new int[] {18, 0}, new int[] {18, -16}), false);
    }

    /** An S: 10 east, 8 north, 10 east. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "courseS", tickLimit = 600)
    public void anSBendIsWalkedThrough(TestContext context) {
        walk(context, "S", "Bender", List.of(new int[] {0, 0}, new int[] {10, 0}, new int[] {10, -8}, new int[] {20, -8}), false);
    }

    /** A long diagonal: across an open square 22 by 22, corner to corner. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "courseDiagonal", tickLimit = 600)
    public void aLongDiagonalIsWalkedAcrossAnOpenSquare(TestContext context) {
        walk(context, "diagonal", "Crosser", List.of(new int[] {0, 0}, new int[] {20, -20}), true);
    }

    /**
     * Lays the course's floor along {@code legs} (corners in x, z from the start), three wide, or the whole square they span
     * when {@code open}; walks from the first corner to the last; logs the walk.
     */
    private static void walk(TestContext context, String shape, String name, List<int[]> legs, boolean open) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], reversals = new int[1];
        float[] maxTurn = new float[1], lastYaw = new float[1], lastDelta = new float[1];
        int[] end = legs.getLast();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(20).toImmutable();
                    int minX = legs.stream().mapToInt(c -> c[0]).min().orElse(0), maxX = legs.stream().mapToInt(c -> c[0]).max().orElse(0);
                    int minZ = legs.stream().mapToInt(c -> c[1]).min().orElse(0), maxZ = legs.stream().mapToInt(c -> c[1]).max().orElse(0);
                    // Its ground, past its plot, and what its player sets in it, put back as the test ends, passed or failed (F-22c75b).
                    FixtureGround.keep(context, o.add(minX - 3, -2, minZ - 3), o.add(maxX + 3, 4, maxZ + 3));
                    for (int x = minX - 2; x <= maxX + 2; x++) for (int z = minZ - 2; z <= maxZ + 2; z++) for (int y = -1; y <= 3; y++) {
                        world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    if (open) {
                        for (int x = minX - 1; x <= maxX + 1; x++) for (int z = minZ - 1; z <= maxZ + 1; z++) {
                            world.setBlockState(o.add(x, -1, z), Blocks.STONE.getDefaultState());
                        }
                    } else {
                        for (int k = 0; k + 1 < legs.size(); k++) {
                            int[] a = legs.get(k), b = legs.get(k + 1);
                            for (int x = Math.min(a[0], b[0]) - 1; x <= Math.max(a[0], b[0]) + 1; x++) {
                                for (int z = Math.min(a[1], b[1]) - 1; z <= Math.max(a[1], b[1]) + 1; z++) {
                                    world.setBlockState(o.add(x, -1, z), Blocks.STONE.getDefaultState());
                                }
                            }
                        }
                    }
                    var player = f.player();
                    float yaw = (float) Math.toDegrees(Math.atan2(-(legs.get(1)[0] - legs.get(0)[0]), legs.get(1)[1] - legs.get(0)[1]));
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, yaw, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "On the course"))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    lastYaw[0] = f.player().getYaw();
                    context.assertTrue(f.runtime.nativeGoto(f.source, f.id, origin[0].add(end[0], 0, end[1]), 0.8) == 1, "Route requested");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    float delta = net.minecraft.util.math.MathHelper.wrapDegrees(player.getYaw() - lastYaw[0]);
                    lastYaw[0] = player.getYaw();
                    maxTurn[0] = Math.max(maxTurn[0], Math.abs(delta));
                    if (Math.abs(delta) > 3 && Math.abs(lastDelta[0]) > 3 && Math.signum(delta) != Math.signum(lastDelta[0])) reversals[0]++;
                    if (Math.abs(delta) > 3) lastDelta[0] = delta;
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && activity.work().startsWith("Completed native_goto"),
                            "Arrives: " + activity + " at " + player.getPos());
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Course {}: {} ticks, max turn {} deg a tick, {} reversals", shape, ticks[0], maxTurn[0], reversals[0]);
                    context.assertTrue(f.player().getBlockPos().getSquaredDistance(origin[0].add(end[0], 0, end[1])) <= 4,
                            "At the far end: " + f.player().getBlockPos());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
