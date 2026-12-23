package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: an AI player walking over basalt columns does not end in a shaft between them.
 *
 * Technical: F-25c6n15, a trace, uncounted: four of e40c14's players fell down shafts one wide between the columns of a basalt delta.
 * STAGED: the ground of each is cut from the world that batch left; overworld, day, no mobs, full health and food.
 */
public final class NativeBasaltShaftWalkGameTests implements FabricGameTest {
    private static final int WATCH = 600;

    /** A walk asked for: its target, how near, and whether part of the way will do. */
    private record Leg(BlockPos to, String range, boolean partial) { }

    @GameTest(templateName = "kindred_gametest:shaft-101a", batchId = "basaltShaftWest", tickLimit = WATCH + 900)
    public void westThenSouthOverTheColumns(TestContext context) {
        var o = new BlockPos(173, -58, 107);
        run(context, "West", o, new BlockPos(-162, 76, -100), 90, new Leg(new BlockPos(-165, 74, -99), "0.4", false), new Leg(new BlockPos(-165, 80, -89), "3", true));
    }

    @GameTest(templateName = "kindred_gametest:shaft-101b", batchId = "basaltShaftEast", tickLimit = WATCH + 900)
    public void eastOntoTheLastColumn(TestContext context) {
        run(context, "East", new BlockPos(167, -58, 103), new BlockPos(-158, 74, -94), -90, new Leg(new BlockPos(-156, 74, -94), "0.4", false));
    }

    @GameTest(templateName = "kindred_gametest:shaft-606", batchId = "basaltShaftNorth", tickLimit = WATCH + 900)
    public void northPastTheShaftItsDiggingRefused(TestContext context) {
        run(context, "North", new BlockPos(13, -58, 57), new BlockPos(-3, 77, -37), 180, new Leg(new BlockPos(-3, 80, -53), "3", true));
    }

    @GameTest(templateName = "kindred_gametest:shaft-8675309", batchId = "basaltShaftSouth", tickLimit = WATCH + 900)
    public void southDownTheSteps(TestContext context) {
        run(context, "South", new BlockPos(275, -28, -261), new BlockPos(-266, 39, 269), 0, new Leg(new BlockPos(-266, 40, 279), "3", true));
    }

    /** North from where 606 Echo may have stood after its dig: still, over the block's very edge, and a little short of it. */
    @GameTest(templateName = "kindred_gametest:shaft-606", batchId = "basaltShaftEdge", tickLimit = WATCH + 900)
    public void northFromTheVeryEdgeOfTheShaft(TestContext context) {
        run(context, "Edge", new BlockPos(13, -58, 57), new BlockPos(-3, 77, -37), -0.7, 180, new Leg(new BlockPos(-3, 80, -53), "3", true));
    }

    @GameTest(templateName = "kindred_gametest:shaft-606", batchId = "basaltShaftNearEdge", tickLimit = WATCH + 900)
    public void northFromNearTheEdgeOfTheShaft(TestContext context) {
        run(context, "Nearedge", new BlockPos(13, -58, 57), new BlockPos(-3, 77, -37), -0.4, 180, new Leg(new BlockPos(-3, 80, -53), "3", true));
    }

    private static void run(TestContext context, String name, BlockPos o, BlockPos start, float yaw, Leg... legs) {
        run(context, name, o, start, 0, yaw, legs);
    }

    /** {@code o} brings the world's own cells to the test's; {@code dz} from the middle of its start's cell. */
    private static void run(TestContext context, String name, BlockPos o, BlockPos start, double dz, float yaw, Leg... legs) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos from = context.getAbsolutePos(start.add(o));
        BlockPos back = start.subtract(from);
        int[] tick = {0}, leg = {-1}, since = {0};
        boolean[] done = {false};
        String[] end = {""};
        StringBuilder trail = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5 + dz, yaw, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = f.player();
                    if (!done[0]) {
                        String state = f.runtime.nativeTaskForTest(f.id)[1];
                        boolean ended = leg[0] < 0 || since[0] > 5 && (state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(state));
                        var at = player.getPos().add(back.getX(), back.getY(), back.getZ());
                        if (trail.length() < 3000) trail.append(String.format(Locale.ROOT, "%.2f,%.2f,%.2f%s%s ", at.x, at.y, at.z, player.isOnGround() ? "g" : "", player.isSprinting() ? "s" : ""));
                        boolean lava = player.isInLava() || !player.isAlive();
                        if (ended && leg[0] + 1 < legs.length) {
                            var l = legs[++leg[0]];
                            BlockPos to = context.getAbsolutePos(l.to.add(o));
                            trail.append("[leg ").append(leg[0] + 1).append("] ");
                            f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()), "z", String.valueOf(to.getZ()),
                                    "range", l.range, "partial", String.valueOf(l.partial)));
                            since[0] = 0;
                            ended = false;
                        }
                        since[0]++;
                        tick[0]++;
                        boolean fell = at.y < start.getY() - 6;
                        if (lava || fell || ended && player.isOnGround() || tick[0] >= WATCH) {
                            done[0] = true;
                            end[0] = String.format(Locale.ROOT, "fell %s, lava %s, leg %d %s, %d ticks, at %.2f, %.2f, %.2f", fell, lava, leg[0] + 1, state, tick[0], at.x, at.y, at.z);
                            KindredMod.LOGGER.info("Basalt shaft ({}): {}", name, end[0]);
                            KindredMod.LOGGER.info("Basalt shaft ({}) trail: {}", name, trail);
                        }
                    }
                    context.assertTrue(done[0], "Walking: " + tick[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(end[0].startsWith("fell false, lava false"), GameTestMessages.cap(name + ": " + end[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
