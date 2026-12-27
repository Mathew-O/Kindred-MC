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
 * In plain terms: an AI player with no pickaxe that wants up, down in a hole of rock. It does not go to and fro between the wall it could climb by and the way it
 * came, when that way leads nowhere higher; and where that way does lead out it walks it, and digs nothing.
 *
 * Technical, STAGED (F-25c6k33): rock, its way in cut and set through the campaign's fixture setter, nothing in its bag, its goal playing itself (wood first, and no
 * tree about: "Climb toward the surface for logs"). FLOOR: a cave with rock over it, its way in along the floor. FALLEN: the same, its
 * way in over a ledge and down, so that it does lead higher and can't be walked. The guards are ways out, walked: a staircase, one that dips first, one level for
 * longer than a leg. And one with no stair to be had where it stands.
 */
public final class NativeHandClimbTurnGameTests implements FabricGameTest {
    /** How deep the hole is, how far it goes either way from its middle, and by when it is to be out. */
    static final int DEEP = 4, WIDE = 4, OUT_BY = 6000;
    static final int LEVEL = 34, RISE = 6, DIP = 3;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnFloor", tickLimit = OUT_BY + 600)
    public void inAHoleItsWayInAlongTheFloorItGetsOut(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int x = -WIDE; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Floored", way, 3, 6, false, 6, Integer.MAX_VALUE);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnFallen", tickLimit = OUT_BY + 600)
    public void fallenIntoAHoleItGetsOut(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int x = -WIDE - 6; x < -WIDE; x++) way.add(new BlockPos(x, 3, 0));
        for (int x = -WIDE; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Tumbled", way, 3, 8, false, 6, Integer.MAX_VALUE);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnStairs", tickLimit = OUT_BY + 600)
    public void inAHoleWithTheStaircaseItCameDownItWalksOut(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int i = DEEP; i >= 1; i--) way.add(new BlockPos(-WIDE - i, i, 0));
        for (int x = -WIDE; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Staired", way, DEEP, DEEP, false, Integer.MAX_VALUE, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnDip", tickLimit = OUT_BY + 600)
    public void aWayOutThatDipsBeforeItRisesIsWalked(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        int up = DEEP + DIP;
        for (int i = up; i >= 1; i--) way.add(new BlockPos(-10 - i, i - DIP, 0));
        for (int x = -10; x <= -6; x++) way.add(new BlockPos(x, -DIP, 0));
        for (int i = 1; i <= DIP; i++) way.add(new BlockPos(-6 + i, i - DIP, 0));
        for (int x = -2; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Dipped", way, 0, DEEP, false, Integer.MAX_VALUE, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnLevel", tickLimit = OUT_BY + 600)
    public void aWayOutLevelForLongBeforeItRisesIsWalked(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int i = DEEP; i >= 1; i--) way.add(new BlockPos(-LEVEL - i, i, 0));
        for (int x = -LEVEL; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Leveled", way, 0, DEEP, false, Integer.MAX_VALUE, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnHemmed", tickLimit = OUT_BY + 600)
    public void withNoStairToBeHadItWalksToWhereThereIsOne(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int x = -14; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Hemmed", way, 0, DEEP, true, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    /**
     * {@code way}, oldest first, ending at its feet; {@code room}: how high the hole round them is; {@code deep}: how far up the top of the rock is; {@code lava} beside every step up from the last nine cells.
     * Out under the sky on the ground's top by {@value #OUT_BY}, with at most {@code walks} walks back begun and {@code digs} blocks dug by hand.
     */
    private static void run(TestContext context, String name, List<BlockPos> way, int room, int deep, boolean lava, int walks, int digs) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, OUT_BY + 500);
        AtomicInteger back = new AtomicInteger(), dug = new AtomicInteger(), wall = new AtomicInteger();
        listen(context, name, back, dug, wall);
        BlockPos feet = context.getAbsolutePos(new BlockPos(48, 14, 40));
        List<BlockPos> cells = way.stream().map(feet::add).toList();
        long[] at = {-1};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    int west = Math.min(-WIDE, way.stream().mapToInt(BlockPos::getX).min().orElse(0)) - 4;
                    BlockPos low = feet.add(west, -8, -WIDE - 4), high = feet.add(WIDE + 5, deep - 1, WIDE + 4);
                    FixtureGround.keep(context, low, high.up(6));
                    for (BlockPos cell : BlockPos.iterate(low, high.up(6))) world.setBlockState(cell, (cell.getY() <= high.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState(), quiet);
                    if (room > 0) for (BlockPos cell : BlockPos.iterate(feet.add(-WIDE, 0, -WIDE), feet.add(WIDE, room - 1, WIDE))) world.setBlockState(cell, Blocks.AIR.getDefaultState(), quiet);
                    for (BlockPos cell : cells) for (int y = 0; y < 3; y++) world.setBlockState(cell.up(y), Blocks.AIR.getDefaultState(), quiet);
                    if (lava) for (int x = -8; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 1; y <= 2; y++) {
                        if (x == 2 || Math.abs(z) == 2) world.setBlockState(feet.add(x, y, z), Blocks.LAVA.getDefaultState(), quiet);
                    }
                    world.setTimeOfDay(1_000);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - at[0] >= NativeWayUpDepthGameTests.SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).wayInForTest(feet, cells);
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    if (verdict[0] != null) return;
                    var player = f.player();
                    long t = context.getTick() - at[0];
                    boolean out = player != null && player.isOnGround() && player.getBlockY() >= feet.getY() + deep;
                    String said = t + " ticks in, at " + (player == null ? "?" : player.getBlockPos().subtract(feet).toShortString()) + ", " + back.get() + " walks back, " + wall.get()
                            + " to the wall, " + dug.get() + " blocks by hand; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(out || t > OUT_BY, "Not out yet: " + said);
                    KindredMod.LOGGER.info("HANDTURN {} {}: {}", name, out ? "out" : "not out", said);
                    verdict[0] = !out ? "Not out by " + OUT_BY + ": " + said : back.get() > walks ? "To and fro on its way out: " + said : dug.get() > digs ? "Dug where it could walk: " + said : "";
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].isEmpty(), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Counts {@code name}'s goal lines: its walks back, its walks to a wall, and its breaks by hand. */
    private static void listen(TestContext context, String name, AtomicInteger back, AtomicInteger dug, AtomicInteger wall) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("handTurn-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_break COMPLETED") && line.contains(" by hand")) dug.incrementAndGet();
                if (!line.startsWith(name + " goal at ")) return;
                if (line.contains(": back the way it came") || line.contains(": its own way back")) back.incrementAndGet();
                if (line.contains(": to the wall")) wall.incrementAndGet();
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
