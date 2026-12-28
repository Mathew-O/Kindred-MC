package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player at the foot of a hole open to the sky, too steep to walk out of, climbs out of it and is not led back to its foot after every
 * step. And where its own way back does lead out, down first and round and round, it walks that to its end and digs nothing.
 *
 * Technical, STAGED (F-25c6k48): dirt, a hole one wide from the ground down, and beside its foot the two or three cells its own climb had left; its way in set
 * through the campaign's fixture setter, nothing in its bag, its goal playing itself (wood first, and no tree about: "Climb toward the surface for logs"). As
 * 8675309 Kindred and 31102026 Sol stood in e40c17: the last daylight it knows is the hole's foot, one higher than it stands, or level with it.
 */
public final class NativeOwnWayTurnGameTests implements FabricGameTest {
    /** The hole's depth, how far up it is on its way out, by when, and by when it is out by a way it can walk. */
    static final int DEEP = 14, UP = 8, OUT_BY = 1500, WALK_BY = 1500;

    private static BlockPos c(int x, int y, int z) { return new BlockPos(x, y, z); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownTurnUnder", tickLimit = OUT_BY + 600)
    public void oneUnderTheFootOfAHoleItClimbsOut(TestContext context) {
        run(context, "Turner", List.of(c(0, 0, 0), c(1, -1, 0), c(2, -1, 0)), true, DEEP, UP, OUT_BY);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownTurnBeside", tickLimit = OUT_BY + 600)
    public void besideTheFootOfAHoleItClimbsOut(TestContext context) {
        run(context, "Besider", List.of(c(0, 0, 0), c(1, 0, 0), c(2, 0, 0), c(3, 0, 0)), true, DEEP, UP, OUT_BY);
    }

    /** Two rounds down about a pillar, each leg's end near where the one before began and lower, then along and up to the ground: walked, no block dug. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "ownTurnWinding", tickLimit = WALK_BY + 600)
    public void aWayOutThatWindsDownFirstIsWalked(TestContext context) {
        BlockPos[] ring = {c(0, 0, 0), c(1, 0, 0), c(2, 0, 0), c(2, 0, 1), c(2, 0, 2), c(1, 0, 2), c(0, 0, 2), c(0, 0, 1)};
        List<BlockPos> way = new ArrayList<>();
        int turns = 16;
        for (int k = 0; k <= turns; k++) way.add(ring[k % 8].down(k));
        for (int x = -1; x >= -3; x--) way.add(c(x, -turns, 0));
        for (int up = 1; up <= turns + 4; up++) way.add(c(-3 - up, up - turns, 0));
        run(context, "Winder", way.reversed(), false, 4, 4, WALK_BY);
    }

    /**
     * {@code way}, oldest first, its daylight first and its feet last; {@code hole}: a hole one wide over the origin, up to the ground {@code deep} over it. On its feet
     * {@code up} over the origin within {@code by} ticks; by a way it can walk, with nothing dug.
     */
    private static void run(TestContext context, String name, List<BlockPos> way, boolean hole, int deep, int up, int by) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, by + 500);
        BlockPos sky = context.getAbsolutePos(new BlockPos(48, 22, 40));
        Block rock = Blocks.DIRT;
        List<BlockPos> cells = way.stream().map(sky::add).toList();
        BlockPos feet = cells.getLast();
        long[] at = {-1};
        AtomicInteger own = new AtomicInteger(), dug = new AtomicInteger();
        listen(context, name, own, dug);
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    int west = Math.min(-14, way.stream().mapToInt(BlockPos::getX).min().orElse(0) - 3), under = Math.min(-4, way.stream().mapToInt(BlockPos::getY).min().orElse(0) - 2);
                    BlockPos low = sky.add(west, under, -14), high = sky.add(14, deep - 1, 14);
                    FixtureGround.keep(context, low, high.up(6));
                    for (BlockPos cell : BlockPos.iterate(low, high.up(6))) world.setBlockState(cell, (cell.getY() <= high.getY() ? rock : Blocks.AIR).getDefaultState(), quiet);
                    for (int y = 0; hole && y < deep; y++) world.setBlockState(sky.up(y), Blocks.AIR.getDefaultState(), quiet);
                    for (BlockPos cell : cells) for (int y = 0; y < (hole ? 2 : 3); y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState(), quiet);
                    world.setTimeOfDay(1_000);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - at[0] >= NativeWayUpDepthGameTests.SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).wayInForTest(context.getWorld(), feet, cells);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    if (verdict[0] != null) return;
                    var player = f.player();
                    long t = context.getTick() - at[0];
                    boolean out = player != null && player.isOnGround() && player.getBlockY() >= sky.getY() + up;
                    String said = t + " ticks in, at " + (player == null ? "?" : player.getBlockPos().subtract(sky).toShortString()) + ", its own way back " + own.get() + " times, " + dug.get()
                            + " blocks dug; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(out || t > by, "Not out yet: " + said);
                    KindredMod.LOGGER.info("OWNTURN {} {}: {}", name, out ? "out" : "not out", said);
                    verdict[0] = !out ? "Not out by " + by + ": " + said : !hole && dug.get() > 0 ? "Dug where it could walk: " + said : "";
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> {
                    if (!verdict[0].isEmpty()) throw new net.minecraft.test.GameTestException(verdict[0]);
                })
                .completeIfSuccessful();
    }

    /** Counts {@code name}'s own ways back given, and its blocks broken. */
    private static void listen(TestContext context, String name, AtomicInteger own, AtomicInteger dug) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("ownTurn-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_break COMPLETED")) dug.incrementAndGet();
                if (line.startsWith(name + " goal at ") && line.contains(": its own way back")) own.incrementAndGet();
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
