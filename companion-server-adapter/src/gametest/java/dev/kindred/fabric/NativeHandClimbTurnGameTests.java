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

    /** The same cave in deepslate, dug out of by hand: a step takes some 900 ticks, and no walk back begins in the middle of one. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnSlate", tickLimit = 2 * OUT_BY + 600)
    public void inAHoleOfDeepslateItWalksBackOnceAndClimbs(TestContext context) {
        List<BlockPos> way = new ArrayList<>();
        for (int x = -WIDE; x <= 0; x++) way.add(new BlockPos(x, 0, 0));
        run(context, "Slated", way, 3, 6, false, 1, Integer.MAX_VALUE, Blocks.DEEPSLATE, 2 * OUT_BY);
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
     * CI's own scene as it goes red ({@code NativeWayDownGuardGameTests.strandedBelowItsHomeItStillGoesUpHome}), from the step before the turning
     * begins: its home up a hill of dirt, itself on the step below, its way in as both red plays had walked it, the top of a jump in it, a look
     * north given up, three walks refused. Up home, and no more than one walk back before it is three up. How often main turns is a matter of
     * where its walk is as it is asked again: from here at least twice, in CI to the end.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "handTurnHome", tickLimit = 2400)
    public void belowItsHomeItWalksBackOnceAndClimbs(TestContext context) {
        String name = "Homed";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2300);
        AtomicInteger back = new AtomicInteger(), dug = new AtomicInteger(), wall = new AtomicInteger();
        listen(context, name, back, dug, wall);
        BlockPos base = context.getAbsolutePos(new BlockPos(40, 0, 40)).toImmutable(), start = base.up(5);
        int[] low = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, base.add(-14, -2, -14), base.add(14, 20, 14));
                    fill(world, base.add(-14, -1, -14), base.add(14, -1, 14), Blocks.STONE);
                    fill(world, base.add(-14, 0, -14), base.add(14, 20, 14), Blocks.AIR);
                    fill(world, base.add(0, 0, -5), base.add(14, 4, 5), Blocks.DIRT);
                    for (int up = 1; up <= 6; up++) fill(world, base.add(2 + up, 5, -5), base.add(14, 4 + up, 5), Blocks.DIRT);
                    world.setTimeOfDay(1_000);
                    var player = f.player();
                    BlockPos feet = start.add(1, 0, -1);
                    player.getInventory().clear();
                    player.refreshPositionAndAngles(start.getX() + 1.75, feet.getY(), feet.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    var memory = new com.google.gson.JsonObject();
                    memory.addProperty("version", 1);
                    memory.add("home", cell(12, 11, 0));
                    memory.add("strandedAt", cell(1, 5, -1));
                    memory.addProperty("strandedWalks", PortalRunCampaign.STRANDED);
                    memory.addProperty("exploreHeading", "north");
                    memory.addProperty("exploreStalls", 2);
                    var dropped = f.runtime.campaignForTest(f.id).restoreMemory(memory, base.add(-16, -5, -16), 33, 33, world.getServer().getTicks(), "minecraft:overworld");
                    context.assertTrue(dropped.isEmpty(), "Its memory put in: " + dropped);
                    List<BlockPos> way = new ArrayList<>();
                    for (int z = 0; z <= 5; z++) way.add(start.add(0, 0, z));
                    for (int z = 4; z >= -5; z--) way.add(start.add(0, z == -1 ? 1 : 0, z)); // The top of its jump.
                    for (int z = -4; z <= -1; z++) way.add(start.add(0, 0, z));
                    way.add(feet);
                    f.runtime.campaignForTest(f.id).wayInForTest(feet, way);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "Its body gone");
                    int up = player.getBlockY() - start.getY();
                    if (up >= 3 && low[0] < 0) low[0] = back.get();
                    context.assertTrue(up >= 6 && player.isOnGround(), "Not up home yet, " + up + " up after " + back.get() + " walks back and " + wall.get() + " to the wall");
                    KindredMod.LOGGER.info("HANDTURN {}: up home, {} walks back before it was three up, {} in all, {} blocks by hand", name, low[0], back.get(), dug.get());
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> {
                    if (low[0] > 1) throw new net.minecraft.test.GameTestException("To and fro below its home: " + low[0] + " walks back before it was three up");
                })
                .completeIfSuccessful();
    }

    /** A cell as its memory has it, from the corner the case reads it by. */
    private static com.google.gson.JsonArray cell(int x, int y, int z) {
        var at = new com.google.gson.JsonArray();
        at.add(x + 16);
        at.add(y + 5);
        at.add(z + 16);
        return at;
    }

    private static void fill(net.minecraft.server.world.ServerWorld world, BlockPos from, BlockPos to, Block block) {
        for (BlockPos at : BlockPos.iterate(from, to)) world.setBlockState(at, block.getDefaultState());
    }

    /**
     * {@code way}, oldest first, ending at its feet; {@code room}: how high the hole round them is; {@code deep}: how far up the top of the rock is; {@code lava} beside every step up from the last nine cells.
     * Out under the sky on the ground's top by {@value #OUT_BY}, with at most {@code walks} walks back begun before it is three up and {@code digs} blocks dug by hand.
     */
    private static void run(TestContext context, String name, List<BlockPos> way, int room, int deep, boolean lava, int walks, int digs) {
        run(context, name, way, room, deep, lava, walks, digs, Blocks.STONE, OUT_BY);
    }

    private static void run(TestContext context, String name, List<BlockPos> way, int room, int deep, boolean lava, int walks, int digs, Block rock, int by) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, by + 500);
        AtomicInteger back = new AtomicInteger(), dug = new AtomicInteger(), wall = new AtomicInteger();
        listen(context, name, back, dug, wall);
        BlockPos feet = context.getAbsolutePos(new BlockPos(48, 14, 40));
        List<BlockPos> cells = way.stream().map(feet::add).toList();
        long[] at = {-1};
        int[] first = {-1}; // Its walks back before it was three up.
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
                    for (BlockPos cell : BlockPos.iterate(low, high.up(6))) world.setBlockState(cell, (cell.getY() <= high.getY() ? rock : Blocks.AIR).getDefaultState(), quiet);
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
                    if (first[0] < 0 && player != null && player.getBlockY() >= feet.getY() + 3) first[0] = back.get();
                    boolean out = player != null && player.isOnGround() && player.getBlockY() >= feet.getY() + deep;
                    String said = t + " ticks in, at " + (player == null ? "?" : player.getBlockPos().subtract(feet).toShortString()) + ", " + first[0] + " walks back before it was three up, " + back.get() + " in all, " + wall.get()
                            + " to the wall, " + dug.get() + " blocks by hand; " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    context.assertTrue(out || t > by, "Not out yet: " + said);
                    KindredMod.LOGGER.info("HANDTURN {} {}: {}", name, out ? "out" : "not out", said);
                    verdict[0] = !out ? "Not out by " + by + ": " + said : first[0] > walks ? "To and fro on its way out: " + said : dug.get() > digs ? "Dug where it could walk: " + said : "";
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> {
                    if (!verdict[0].isEmpty()) throw new net.minecraft.test.GameTestException(verdict[0]);
                })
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
