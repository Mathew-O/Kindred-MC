package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: after a death, an AI player that goes off for its chestplate's iron takes its own table along, so it does
 * not climb back up for the logs of another (F-25c4gz).
 *
 * Technical: F-25c4gz, STAGED from 303 Kindred's later life in arm B (e40c16, run 52070287297): its own table set down where
 * it stands, none carried, no wood held, and the iron it is going for far off below. The ground is F-25c4gy's field: its lit
 * portal, the iron (nine ore) in the end wall of a known cave whose mouth is 14 off, ten down by ledges of three, so 27 or more
 * from its table. Killed and respawned at the table, with its pack: an iron sword, two stone pickaxes, a shield, a
 * furnace, eight coal, twelve cooked beef and 56 cobblestone, so the kit wants only its chestplate: given before the death and
 * kept through it (the game rule set for the death alone), so that its first decision on waking is made with it. Read from its waking: the
 * first step toward iron, whether its table is carried then, and every later step whose goal is logs ("Climb toward the
 * surface for logs", "Gather logs", "Walk to logs"). The criteria are in F-25c4gz's evidence, committed before any counted run.
 * <ul>
 *   <li>TABLE: trees only beyond 24 (three, 31 off), by day. Met when it goes for its iron with its table carried and no step
 *   for logs follows within {@value #WATCH} ticks. The base (F-25c4he's head) is to step for logs at least 7 of 10; the change
 *   19 of 20, then 40 of 40.</li>
 *   <li>NONE: as TABLE with no tree anywhere. The same bars.</li>
 *   <li>NIGHT: as TABLE, woken at night. The same bars.</li>
 * </ul>
 * Its verdict is fixed before its runtime is stopped and kept for a retry (F-22c181); "Table along fixture &lt;name&gt;: ..."
 * once.
 */
public final class NativeTableAlongGameTests implements FabricGameTest {
    private static final long DAY = 1_000, NIGHT = 13_800;
    /** How long it is watched from its waking. */
    static final int WATCH = 12_000;
    /** NIGHT's watch: through the night, which it sits out in its shelter, and {@value #WATCH} ticks of the day after. */
    static final int NIGHT_WATCH = 10_200 + WATCH;
    private static final int WIDE = 34, DEEP = 14, HIGH = 8, MOUTH = 14, LONG = 12;

    enum Scene { TABLE, NONE, NIGHT }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "tableAlong", tickLimit = WATCH + 1_200)
    public void offForItsChestplatesIronItTakesItsTableAlong(TestContext context) { play(context, "Tablealong", Scene.TABLE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "tableAlongNone", tickLimit = WATCH + 1_200)
    public void withNoTreeAnywhereItTakesItsTableAlong(TestContext context) { play(context, "Tablenone", Scene.NONE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "tableAlongNight", tickLimit = NIGHT_WATCH + 1_200)
    public void byNightItTakesItsTableAlong(TestContext context) { play(context, "Tablenight", Scene.NIGHT); }

    /** How far down the cave's floor is, {@code in} blocks in from its mouth. */
    private static int down(int in) { return Math.min(10, 3 * (1 + in / 3)); }

    private static List<BlockPos> iron(BlockPos o) {
        var ore = new java.util.ArrayList<BlockPos>();
        for (int y = 0; y < 3; y++) for (int z = -1; z <= 1; z++) ore.add(o.add(-MOUTH - LONG - 1, -down(LONG) + y, z));
        return ore;
    }

    /** The trees, 31 off: beyond 24 from the table and from the cave. */
    private static List<BlockPos> trees(BlockPos o) { return List.of(o.add(31, 0, -4), o.add(31, 0, 1), o.add(31, 0, 6)); }

    /** Its own table, set down where it stands. */
    private static BlockPos table(BlockPos o) { return o.add(1, 0, 1); }

    private static void lay(TestContext context, BlockPos o, Scene scene) {
        var world = context.getWorld();
        BlockPos low = o.add(-WIDE, -DEEP, -WIDE), high = o.add(WIDE, HIGH, WIDE);
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int under = o.getY() - cell.getY();
            world.setBlockState(cell, (under <= 0 ? Blocks.AIR : under <= 3 ? Blocks.DIRT : Blocks.STONE).getDefaultState());
        }
        for (int in = 0; in <= LONG; in++) for (int z = -1; z <= 1; z++)
            for (int y = -down(in); y <= -(in == 0 ? 0 : down(in - 1)) + 2; y++) world.setBlockState(o.add(-MOUTH - in, y, z), Blocks.AIR.getDefaultState());
        for (BlockPos at : iron(o)) world.setBlockState(at, Blocks.IRON_ORE.getDefaultState());
        if (scene != Scene.NONE) {
            for (BlockPos foot : trees(o)) {
                for (int y = 0; y < 5; y++) world.setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState());
                for (BlockPos leaf : BlockPos.iterate(foot.add(-2, 3, -2), foot.add(2, 5, 2)))
                    if (world.getBlockState(leaf).isAir()) world.setBlockState(leaf, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
            }
        }
        BlockPos foot = o.add(9, 0, -9);
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) if (x == 0 || x == 3 || y == 0 || y == 4) world.setBlockState(foot.add(x, y, 0), Blocks.OBSIDIAN.getDefaultState());
        for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) world.setBlockState(foot.add(x, y, 0), Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.X),
                net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
    }

    /** Its pack: an iron sword, two stone pickaxes, a shield, food, blocks, a furnace and coal; no wood, no table. */
    private static void pack(ServerPlayerEntity player) {
        var held = player.getInventory();
        held.clear();
        ItemStack[] pack = {new ItemStack(Items.IRON_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE),
                new ItemStack(Items.COOKED_BEEF, 12), new ItemStack(Items.COBBLESTONE, 56), new ItemStack(Items.SHIELD),
                new ItemStack(Items.FURNACE), new ItemStack(Items.COAL, 8)};
        for (int slot = 0; slot < pack.length; slot++) held.setStack(slot, pack[slot]);
    }

    /** What it knows (STAGED): its own table, the iron, and the trees but in NONE. */
    private static void know(NativePaidSkillsGameTests.Fixture f, TestContext context, BlockPos o, Scene scene) {
        var campaign = f.runtime.campaignForTest(f.id);
        var knowledge = campaign.knowledge();
        knowledge.in(context.getWorld().getRegistryKey().getValue().toString());
        knowledge.remember(WorldKnowledge.Kind.CRAFTING_TABLE, table(o));
        campaign.placedWorkstation(table(o));
        for (BlockPos at : iron(o)) knowledge.remember(WorldKnowledge.Kind.IRON_ORE, at);
        if (scene != Scene.NONE) for (BlockPos foot : trees(o)) for (int y = 0; y < 5; y++) knowledge.remember(WorldKnowledge.Kind.LOG, foot.up(y));
    }

    private static boolean ironStep(String progress) {
        return progress.contains("toward iron") || progress.contains("for iron") || progress.contains("Mine iron") || progress.contains("Branch mine")
                || progress.contains("iron ore");
    }

    /** A step whose goal is logs. */
    private static boolean logsStep(String progress) {
        return progress.contains("Climb toward the surface for logs") || progress.contains("Gather logs") || progress.contains("Walk to logs");
    }

    private static void play(TestContext context, String name, Scene scene) {
        int watch = scene == Scene.NIGHT ? NIGHT_WATCH : WATCH;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 1_000);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 16, 40));
        long from = scene == Scene.NIGHT ? NIGHT : DAY;
        int[] n = {0}, firstIron = {-1}, logsAt = {-1}, plate = {-1};
        boolean[] tableAtIron = {false};
        String[] last = {""}, said = {null}, told = {null}, logsWhat = {""};
        StringBuilder trail = new StringBuilder();
        List<String> lines = new CopyOnWriteArrayList<>();
        ServerPlayerEntity[] dead = {null};
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("tableAlong" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if ((line.startsWith("F-25c4gz: " + name + " ") || line.startsWith("F-25c4gy: " + name + " ")) && lines.size() < 8) lines.add("@" + n[0] + " " + line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> {
            root.removeAppender(appender.getName());
            logContext.updateLoggers();
            appender.stop();
            context.getWorld().setTimeOfDay(DAY);
            context.getWorld().getGameRules().get(GameRules.KEEP_INVENTORY).set(false, context.getWorld().getServer());
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    lay(context, o, scene);
                    var world = context.getWorld();
                    world.setWeather(12_000, 0, false, false);
                    world.setTimeOfDay(DAY);
                    var player = f.player();
                    player.getInventory().clear();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -60, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setSpawnPoint(world.getRegistryKey(), o, -60, true, false);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(++n[0] >= 40, "A look round before the death"))
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    var world = context.getWorld();
                    // STAGED before the death, so that its first decision on waking sees them: its pack, kept through the death (the
                    // game rule set for that moment only), so the kit wants its chestplate only and it holds no wood; its own table,
                    // set down where it stands after its first iron, as 303 Kindred's was; the iron and trees it knows.
                    world.setBlockState(table(o), Blocks.CRAFTING_TABLE.getDefaultState());
                    know(f, context, o, scene);
                    pack(dead[0]);
                    world.setTimeOfDay(from);
                    world.getGameRules().get(GameRules.KEEP_INVENTORY).set(true, world.getServer());
                    dead[0].kill();
                })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive() && fresh.isOnGround(), "Respawned");
                    var world = context.getWorld();
                    world.getGameRules().get(GameRules.KEEP_INVENTORY).set(false, world.getServer());
                    if (fresh.getInventory().count(Items.IRON_SWORD) == 0) pack(fresh); // Kept through the death; given again if not.
                    fresh.setHealth(20);
                    fresh.getHungerManager().setFoodLevel(20);
                    fresh.getHungerManager().setSaturationLevel(5);
                    know(f, context, o, scene);
                    n[0] = 0;
                })
                .createAndAdd(() -> {
                    int t = n[0]++;
                    var world = context.getWorld();
                    var player = f.player();
                    world.setTimeOfDay(from + t);
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (trail.length() < 2_400) trail.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(o).toShortString().replace(" ", "")).append(' ').append(progress).append(';');
                    }
                    if (firstIron[0] < 0 && ironStep(progress)) {
                        firstIron[0] = t;
                        tableAtIron[0] = player.getInventory().count(Items.CRAFTING_TABLE) > 0;
                    }
                    if (firstIron[0] >= 0 && logsAt[0] < 0 && logsStep(progress)) {
                        logsAt[0] = t;
                        logsWhat[0] = progress;
                    }
                    if (plate[0] < 0 && player.getInventory().count(Items.IRON_CHESTPLATE) > 0) plate[0] = t;
                    if (!player.isAlive() || player.getServerWorld() != world) said[0] = (player.isAlive() ? "out of the Overworld" : "dead") + " at tick " + t;
                    context.assertTrue(said[0] != null || logsAt[0] >= 0 || plate[0] >= 0 || t >= watch, "Watching: " + t);
                })
                .createAndAdd(() -> {
                    // Tried again after its verdict (F-22c181): that verdict, kept.
                    if (told[0] != null) {
                        context.assertTrue(false, told[0]);
                        return;
                    }
                    String summary = String.format(java.util.Locale.ROOT, "%s: %sfirst step toward iron at %d, its table %s then; a step for logs after it at %d%s; a chestplate at %d; its lines %s; steps:%s",
                            scene, said[0] == null ? "" : said[0] + "; ", firstIron[0], tableAtIron[0] ? "carried" : "not carried", logsAt[0],
                            logsAt[0] < 0 ? "" : " (" + logsWhat[0] + ")", plate[0], lines, trail);
                    KindredMod.LOGGER.info("Table along fixture {}: {}", name, GameTestMessages.cap(summary));
                    // Checked before its runtime is stopped: a failure leaves the stop to the harness, once.
                    boolean met = firstIron[0] >= 0 && tableAtIron[0] && logsAt[0] < 0;
                    if (!met) {
                        told[0] = "F-25c4gz " + scene + ": off for its iron with its table, and no step for logs after: " + GameTestMessages.cap(summary);
                        context.assertTrue(false, told[0]);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
