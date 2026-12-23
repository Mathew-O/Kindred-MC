package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * In plain terms: on level ground under snow a player brushes the snow off and digs down to its portal, where it had taken the ground it could not see
 * for ground it could not break.
 *
 * Technical: F-25c6k24f. In CI SPEED's tenR6 (seed 707) Sol was refused at two farther starts, "cannot break" on every side: earth under one layer of
 * snow, all level with it, at one of them a tuft of grass to the east. STAGED: a level field of that, stone under it, and its portal lit in a chamber
 * {@value #UNDER} straight below. Not the recorded ground: an ordinary dig is asked for where the walk to the portal ends, a few blocks on, and there it
 * slopes; one side then lies a step lower, shows, and was dug before too. It passes at the portal's level within {@value #WATCH} ticks, and the scene says
 * itself that it stood with a cover on every side as the dig was asked for.
 */
public final class NativeUnderSnowGameTests implements FabricGameTest {
    private static final int UNDER = 24, WATCH = 4000, REACH = 20;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnow", tickLimit = WATCH + 200)
    public void onAFieldUnderSnowItDigsDownToItsPortal(TestContext context) { run(context, "Snowbound", (x, z) -> Blocks.SNOW.getDefaultState()); }

    /** Tufts of grass between, as at 25, 71, 32: every third block. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnowTufts", tickLimit = WATCH + 200)
    public void onSnowWithTuftsOfGrassItDigsDownToItsPortal(TestContext context) {
        run(context, "Snowtuft", (x, z) -> (Math.floorMod(x + z, 3) == 0 ? Blocks.SHORT_GRASS : Blocks.SNOW).getDefaultState());
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underGrass", tickLimit = WATCH + 200)
    public void onAFieldOfGrassItDigsDownToItsPortal(TestContext context) { run(context, "Grassbound", (x, z) -> Blocks.SHORT_GRASS.getDefaultState()); }

    /**
     * A guard: snow that will not go. STAGED: every break of a cover on the field is refused, as under a protection. It is not asked for for good: after its
     * tries the cover is set aside, and the dig there is given up as it was before.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnowFast", tickLimit = WATCH + 200)
    public void whereTheSnowWillNotGoItGivesTheDigUp(TestContext context) { run(context, "Snowfast", (x, z) -> Blocks.SNOW.getDefaultState()); }

    /** The fields whose covers cannot be broken, while their case runs. */
    private static final java.util.Set<net.minecraft.util.math.BlockBox> FAST = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static boolean guarding;

    private static void holdFast(TestContext context, BlockPos low, BlockPos top) {
        if (!guarding) {
            guarding = true;
            net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) ->
                    !state.isOf(Blocks.SNOW) || FAST.stream().noneMatch(box -> box.contains(pos)));
        }
        var box = net.minecraft.util.math.BlockBox.create(low, top);
        FAST.add(box);
        FixtureGround.whenDone(context, () -> FAST.remove(box));
    }

    /**
     * In plain terms: caught by night on the same field, a player brushes the snow off, digs in and is shut in; it had gone about its work in the open all night.
     *
     * Technical: F-25c6k26. STAGED: the field, night, a stone pickaxe and nothing else. Shut in as {@link NativeClosedShelterGameTests} has it: no side open at its
     * feet or head, nor over it, within {@value #NIGHT} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnowNight", tickLimit = NIGHT + 400)
    public void caughtByNightUnderSnowItDigsInAndIsShutIn(TestContext context) { night(context, "Snownight", (x, z) -> Blocks.SNOW.getDefaultState()); }

    /** A control: the same with no snow on it, where it always could. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bareNight", tickLimit = NIGHT + 400)
    public void caughtByNightOnBareGroundItDigsInAsBefore(TestContext context) { night(context, "Barenight", (x, z) -> Blocks.AIR.getDefaultState()); }

    /** The same with nothing at all in its bag, as one just come back from a death: its dig for the night goes by hand. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnowNightHands", tickLimit = NIGHT + 400)
    public void caughtByNightUnderSnowWithEmptyHandsItDigsInAndIsShutIn(TestContext context) { night(context, "Snowhands", (x, z) -> Blocks.SNOW.getDefaultState()); }

    /** Its control, on bare ground. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "bareNightHands", tickLimit = NIGHT + 400)
    public void caughtByNightOnBareGroundWithEmptyHandsItDigsInAsBefore(TestContext context) { night(context, "Barehands", (x, z) -> Blocks.AIR.getDefaultState()); }

    /**
     * A guard: snow over ground it could not dig is left lying (the lead's). STAGED: the field at night, obsidian under the snow, which a stone pickaxe does not
     * get through. No layer round it is gone after {@value #FLOOR_WATCH} ticks.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "snowOnFloor", tickLimit = NIGHT + 400)
    public void overGroundItCannotDigItLeavesTheSnowLying(TestContext context) {
        out(context, "Snowfloor", 14_000, (x, z) -> Blocks.SNOW.getDefaultState(), (f, at, tick) -> {
            int gone = 0;
            for (BlockPos cell : BlockPos.iterate(at.add(-8, 0, -8), at.add(8, 0, 8))) if (!context.getWorld().getBlockState(cell).isOf(Blocks.SNOW)) gone++;
            context.assertTrue(gone == 0 && tick >= FLOOR_WATCH, "Snow left lying: " + gone + " gone by tick " + tick);
            KindredMod.LOGGER.info("UNDERSNOW Snowfloor watched {} ticks, no snow gone", tick);
        });
    }

    private static final int FLOOR_WATCH = 600;

    /**
     * The line for every other dig down (F-25c6k24f; the lead's), of which nothing depends: by day the same player wants stone, cannot dig for it, and its log says
     * once what hid the ground, however often it is asked.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnowDay", tickLimit = NIGHT + 400)
    public void wantingStoneUnderSnowItsLogSaysOnceWhatHidTheGround(TestContext context) {
        String name = "Snowday";
        var lines = new java.util.concurrent.CopyOnWriteArrayList<String>();
        listen(context, "F-25c6k24f: " + name + " finds no way down", lines);
        out(context, name, 1000, (x, z) -> Blocks.SNOW.getDefaultState(), (f, at, tick) -> {
            context.assertTrue(tick >= 600, "Watching on");
            long stone = lines.stream().filter(l -> l.contains("[Dig for stone]")).count();
            KindredMod.LOGGER.info("UNDERSNOW {} watched {} ticks: {} line(s) {}", name, tick, stone, lines);
            context.assertTrue(stone >= 1, "Its log says the snow hid the ground: " + lines);
            context.assertTrue(stone <= 3, "Once a spell, not once a tick: " + stone);
        });
    }

    private static void night(TestContext context, String name, Cover cover) {
        out(context, name, 14_000, cover, (f, at, tick) -> {
            var feet = f.player().getBlockPos();
            int sides = NativeClosedShelterGameTests.sidesOpen(context, feet);
            boolean over = NativeClosedShelterGameTests.open(context, feet.up(2));
            context.assertTrue(f.player().isAlive() && sides == 0 && !over, "Shut in within " + NIGHT + " ticks: at " + feet.subtract(at).toShortString() + ", sides open " + sides + (over ? " and over it" : "")
                    + ", " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
            KindredMod.LOGGER.info("UNDERSNOW {} shut in after {} ticks, at {}", name, tick, feet.subtract(at).toShortString());
        });
    }

    private interface Watch { void at(NativePaidSkillsGameTests.Fixture f, BlockPos field, int tick); }

    /** A player out on the field at {@code time}, a stone pickaxe and nothing else in its bag, or nothing at all, its goal a portal; {@code watch} asked each tick. */
    private static void out(TestContext context, String name, long time, Cover cover, Watch watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, NIGHT + 300);
        BlockPos[] at = new BlockPos[1];
        int[] ticks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos o = at[0] = field(context, f, name, cover);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.getInventory().clear();
                    if (!name.endsWith("hands")) player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    context.getWorld().setTimeOfDay(time);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On the field"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(time);
                    ticks[0]++;
                    context.assertTrue(f.player() != null && ticks[0] <= NIGHT, "Its watch over, " + NIGHT + " ticks");
                    watch.at(f, at[0], ticks[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static final int NIGHT = 1200;

    private static void listen(TestContext context, String from, java.util.List<String> lines) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("underSnow", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(from)) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }

    private interface Cover { BlockState at(int x, int z); }

    /** The level field, its middle returned: one layer of {@code cover} on grass, earth and stone. */
    private static BlockPos field(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, Cover cover) {
        var world = context.getWorld();
        BlockPos p = f.player().getBlockPos();
        // Far off the test grid: its chunks are let go at the end, and the grid's own must not be.
        BlockPos o = new BlockPos((p.getX() >> 4 << 4) + 4008, 80, (p.getZ() >> 4 << 4) + 8);
        int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
        BlockPos low = o.add(-REACH, -UNDER - 4, -REACH), top = o.add(REACH, 3, REACH);
        for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, true);
        FixtureGround.whenDone(context, () -> {
            for (BlockPos cell : BlockPos.iterate(low, top)) if (!world.getBlockState(cell).isAir()) world.setBlockState(cell, Blocks.AIR.getDefaultState(), quiet);
            for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, false);
        });
        for (BlockPos cell : BlockPos.iterate(low, o.add(REACH, 0, REACH))) {
            int down = cell.getY() - o.getY();
            BlockState over = cover.at(cell.getX() - o.getX(), cell.getZ() - o.getZ());
            world.setBlockState(cell, down == 0 ? over : down == -1 && name.equals("Snowfloor") ? Blocks.OBSIDIAN.getDefaultState() : down == -1 ? Blocks.GRASS_BLOCK.getDefaultState().with(Properties.SNOWY, over.isOf(Blocks.SNOW))
                    : (down >= -4 ? Blocks.DIRT : Blocks.STONE).getDefaultState(), quiet);
        }
        if (name.equals("Snowfast")) holdFast(context, low, top);
        return o;
    }

    private static void run(TestContext context, String name, Cover cover) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] at = new BlockPos[1], foot = new BlockPos[1];
        int[] ticks = new int[1];
        boolean[] asked = new boolean[1];
        String[] first = {"not refused"};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = at[0] = field(context, f, name, cover);
                    BlockPos frame = o.add(0, -UNDER, -1);
                    for (BlockPos cell : BlockPos.iterate(frame.add(-2, 1, -1), frame.add(2, 4, 4))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    foot[0] = frame.south().up();
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On the field"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    ticks[0]++;
                    context.assertTrue(player != null, "Not at the portal's level by the watch's end; " + first[0]);
                    var campaign = f.runtime.campaignForTest(f.id);
                    String refusal = campaign.digRefusal();
                    if (first[0].equals("not refused") && refusal != null && refusal.contains("cannot break")) {
                        first[0] = "refused at tick " + ticks[0] + ", " + player.getBlockPos().subtract(at[0]).toShortString() + ": " + refusal;
                        asked[0] = player.getBlockY() == at[0].getY();
                    }
                    if (name.equals("Snowfast")) {
                        boolean givenUp = campaign.stronghold().descentGivenUpForTest();
                        context.assertTrue(givenUp, "The dig given up where the snow will not go, in " + WATCH + " ticks: "
                                + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + first[0]);
                        KindredMod.LOGGER.info("UNDERSNOW {} gives the dig up in {} ticks; {}", name, ticks[0], first[0]);
                        context.assertTrue(asked[0], "STAGING: the dig never asked for with a cover on every side");
                        f.runtime.stop();
                        return;
                    }
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos off = player.getBlockPos().subtract(foot[0]);
                    context.assertTrue(through || off.getY() <= 1 && Math.hypot(off.getX(), off.getZ()) <= 8, "Down at its portal's level in " + WATCH + " ticks: now " + off.toShortString()
                            + " from it, " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; " + first[0]);
                    KindredMod.LOGGER.info("UNDERSNOW {} at its portal's level in {} ticks; {}", name, ticks[0], first[0]);
                    context.assertTrue(asked[0], "STAGING: the dig never asked for with a cover on every side");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
