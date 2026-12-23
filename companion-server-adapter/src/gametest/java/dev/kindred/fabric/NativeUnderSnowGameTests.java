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
     * In plain terms: caught by night on the same field, a player finds no way to dig in, as before, and its log says once that the snow hid the ground.
     *
     * Technical: the line for every other dig down (F-25c6k24f; the lead's), of which nothing depends. STAGED: the field, night, a pickaxe in hand and nothing
     * to build with. It passes when "Dig in for the night" is said to be hidden under a cover, once in {@value #NIGHT} ticks however often it is asked.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "underSnowNight", tickLimit = NIGHT + 400)
    public void caughtByNightUnderSnowItsLogSaysOnceWhatHidTheGround(TestContext context) {
        String name = "Snownight";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, NIGHT + 300);
        var lines = new java.util.concurrent.CopyOnWriteArrayList<String>();
        listen(context, "F-25c6k24f: " + name + " finds no way down", lines);
        BlockPos[] at = new BlockPos[1];
        int[] ticks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos o = at[0] = field(context, f, name, (x, z) -> Blocks.SNOW.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    context.getWorld().setTimeOfDay(14_000);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On the field"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(14_000);
                    ticks[0]++;
                    context.assertTrue(ticks[0] >= NIGHT, "Watching on");
                    long night = lines.stream().filter(l -> l.contains("[Dig in for the night]")).count();
                    KindredMod.LOGGER.info("UNDERSNOW {} watched {} ticks: {} line(s) {}", name, ticks[0], night, lines);
                    context.assertTrue(night >= 1, "Its log says the snow hid the ground: " + lines);
                    context.assertTrue(night <= 2, "Once a spell, not once a tick: " + night);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static final int NIGHT = 600;

    static void listen(TestContext context, String from, java.util.List<String> lines) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("underSnow-" + from, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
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
            world.setBlockState(cell, down == 0 ? over : down == -1 ? Blocks.GRASS_BLOCK.getDefaultState().with(Properties.SNOWY, over.isOf(Blocks.SNOW))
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
