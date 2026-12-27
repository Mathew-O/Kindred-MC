package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: back from a death and with no shield, an AI player with trees close by takes the wood for one before it goes down
 * for the iron, and makes the shield down there. With no tree near, by night, or late in the day, it goes for the iron as before.
 *
 * Technical: F-25c4gy, STAGED: killed with nothing held, respawned on the plot, then given the case's pack; its lit portal nine off,
 * no hostile near. The iron is in the end wall of a cave whose mouth is 14 off, ten down by ledges of three, and known. The cases and the
 * bars are in its evidence.
 */
public final class NativeShieldWoodGameTests implements FabricGameTest {
    private static final long DAY = 1_000, LATE = 11_200, NIGHT = 13_800;
    /** Case (a)'s time, set from main's own trial plays before any count. */
    private static final int WITHIN = 1_200;
    private static final int WATCH = 6_000, GUARD_WATCH = 1_500, LATE_WATCH = 1_200, WALLED_BY = 1_300;
    private static final int WIDE = 34, DEEP = 14, HIGH = 8, MOUTH = 14, LONG = 12;

    private enum Scene { WOODY, FAR, NIGHTFALL, EVENING, WALLED, TABLE, NOCOAL }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodWoody", tickLimit = WATCH + 1_200)
    public void withTreesNearItTakesTheWoodFirstAndMakesTheShieldBelow(TestContext context) { play(context, "Woody", Scene.WOODY, WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodFar", tickLimit = GUARD_WATCH + 1_200)
    public void withNoTreeNearItGoesForTheIronAtOnce(TestContext context) { play(context, "Fartree", Scene.FAR, GUARD_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodNight", tickLimit = GUARD_WATCH + 1_200)
    public void byNightItIsAsBefore(TestContext context) { play(context, "Nightwood", Scene.NIGHTFALL, GUARD_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodLate", tickLimit = LATE_WATCH + 1_200)
    public void lateInTheDayItIsNotBegun(TestContext context) { play(context, "Latewood", Scene.EVENING, LATE_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodWalled", tickLimit = GUARD_WATCH + 1_200)
    public void withTheTreesShutInItGoesForTheIronInTime(TestContext context) { play(context, "Walledwood", Scene.WALLED, GUARD_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodTable", tickLimit = WATCH + 1_200)
    public void withATableCarriedItTakesNoWoodForOne(TestContext context) { play(context, "Tablewood", Scene.TABLE, WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "shieldWoodNoCoal", tickLimit = WATCH + 1_200)
    public void withNoCoalTheWoodLastsForTheSmeltingToo(TestContext context) { play(context, "Coalless", Scene.NOCOAL, WATCH); }

    /** How far down the cave's floor is, {@code in} blocks in from its mouth. */
    private static int down(int in) { return Math.min(10, 3 * (1 + in / 3)); }

    private static java.util.List<BlockPos> iron(BlockPos o) {
        var ore = new java.util.ArrayList<BlockPos>();
        for (int y = 0; y < 3; y++) for (int z = -1; z <= 1; z++) ore.add(o.add(-MOUTH - LONG - 1, -down(LONG) + y, z));
        return ore;
    }

    private static java.util.List<BlockPos> feet(BlockPos o, Scene scene) {
        return scene == Scene.FAR ? java.util.List.of(o.add(31, 0, -4), o.add(31, 0, 1), o.add(31, 0, 6)) : java.util.List.of(o.add(8, 0, 5), o.add(12, 0, 2), o.add(11, 0, 9));
    }

    private static void lay(TestContext context, BlockPos o, Scene scene) {
        var world = context.getWorld();
        BlockPos low = o.add(-WIDE, -DEEP, -WIDE), high = o.add(WIDE, HIGH, WIDE);
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int under = o.getY() - cell.getY();
            world.setBlockState(cell, (under <= 0 ? Blocks.AIR : under <= 3 ? Blocks.DIRT : Blocks.STONE).getDefaultState());
        }
        // Three high over each floor, and over a ledge's foot as high as the floor before it asks.
        for (int in = 0; in <= LONG; in++) for (int z = -1; z <= 1; z++)
            for (int y = -down(in); y <= -(in == 0 ? 0 : down(in - 1)) + 2; y++) world.setBlockState(o.add(-MOUTH - in, y, z), Blocks.AIR.getDefaultState());
        for (BlockPos at : iron(o)) world.setBlockState(at, Blocks.IRON_ORE.getDefaultState());
        if (scene != Scene.FAR) grow(world, o, scene);
        if (scene == Scene.WALLED) for (BlockPos cell : BlockPos.iterate(o.add(5, -DEEP, -1), o.add(15, 7, 12)))
            if (cell.getX() == o.getX() + 5 || cell.getX() == o.getX() + 15 || cell.getZ() == o.getZ() - 1 || cell.getZ() == o.getZ() + 12 || cell.getY() == o.getY() + 7)
                world.setBlockState(cell, Blocks.BEDROCK.getDefaultState());
        BlockPos foot = o.add(9, 0, -9);
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) if (x == 0 || x == 3 || y == 0 || y == 4) world.setBlockState(foot.add(x, y, 0), Blocks.OBSIDIAN.getDefaultState());
        for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) world.setBlockState(foot.add(x, y, 0), Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.X),
                net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
    }

    private static void grow(net.minecraft.server.world.ServerWorld world, BlockPos o, Scene scene) {
        for (BlockPos foot : feet(o, scene)) {
            for (int y = 0; y < 5; y++) world.setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState());
            for (BlockPos leaf : BlockPos.iterate(foot.add(-2, 3, -2), foot.add(2, 5, 2)))
                if (world.getBlockState(leaf).isAir()) world.setBlockState(leaf, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
        }
    }

    private static void stage(ServerPlayerEntity player, Scene scene) {
        var held = player.getInventory();
        held.clear();
        ItemStack[] kit = {new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COOKED_BEEF, 12),
                new ItemStack(Items.COBBLESTONE, 56), new ItemStack(Items.TORCH, 8), new ItemStack(Items.FURNACE), new ItemStack(Items.OAK_PLANKS),
                scene == Scene.NOCOAL ? ItemStack.EMPTY : new ItemStack(Items.COAL, 2), scene == Scene.TABLE ? new ItemStack(Items.CRAFTING_TABLE) : ItemStack.EMPTY};
        for (int slot = 0; slot < kit.length; slot++) held.setStack(slot, kit[slot]);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        player.getHungerManager().setSaturationLevel(5);
    }

    private static int logs(ServerPlayerEntity player) {
        int logs = 0;
        for (int slot = 0; slot < 36; slot++) if (player.getInventory().getStack(slot).isIn(ItemTags.LOGS)) logs += player.getInventory().getStack(slot).getCount();
        return logs;
    }

    private static void play(TestContext context, String name, Scene scene, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 1_000);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 16, 40));
        long from = scene == Scene.NIGHTFALL ? NIGHT : scene == Scene.EVENING ? LATE : DAY;
        int[] n = {0}, lines = {0}, iron = {-1}, shield = {-1}, cut = {0}, before = {-1}, had = {0}, mine = {-1}, trips = {0};
        boolean[] below = {false}, chopping = {false}, grown = {false};
        String[] first = {""}, failed = {null}, last = {""};
        StringBuilder trail = new StringBuilder();
        ServerPlayerEntity[] dead = {null};
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("shieldWood" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String said = event.getMessage().getFormattedMessage();
                if (said.startsWith("F-25c4gy: " + name + " ") && said.contains(" takes the wood for its shield ")) lines[0]++;
                if (!said.contains(name + " Prepare makings → ") || !said.contains(" for shield")) return;
                String action = said.substring(said.indexOf("→ ") + 2).split(" ")[0];
                if (first[0].isEmpty()) first[0] = action;
                if (action.equals("MINE_IRON") && mine[0] < 0) mine[0] = n[0];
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
                .createAndAdd(() -> { dead[0] = f.player(); dead[0].getInventory().clear(); dead[0].kill(); })
                .createAndAdd(() -> {
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive() && fresh.isOnGround(), "Respawned");
                    stage(fresh, scene);
                    n[0] = 0;
                    var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                    knowledge.in(context.getWorld().getRegistryKey().getValue().toString());
                    for (BlockPos at : iron(o)) knowledge.remember(WorldKnowledge.Kind.IRON_ORE, at);
                    if (scene != Scene.FAR) for (BlockPos foot : feet(o, scene)) for (int y = 0; y < 5; y++) knowledge.remember(WorldKnowledge.Kind.LOG, foot.up(y));
                    context.getWorld().setTimeOfDay(from);
                })
                .createAndAdd(() -> {
                    int t = n[0]++;
                    var world = context.getWorld();
                    var player = f.player();
                    world.setTimeOfDay(from + t);
                    // The far trees only once it is on its way: with trees in sight as it wakes unarmed, its first steps are toward them.
                    if (scene == Scene.FAR && !grown[0] && t >= 60 && player.getBlockX() < o.getX() - 3) {
                        grown[0] = true;
                        grow(world, o, scene);
                        for (BlockPos foot : feet(o, scene)) for (int y = 0; y < 5; y++) f.runtime.campaignForTest(f.id).knowledge().remember(WorldKnowledge.Kind.LOG, foot.up(y));
                    }
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (trail.length() < 2_600) trail.append(' ').append(t).append(" @").append(player.getBlockPos().subtract(o).toShortString().replace(" ", "")).append(' ').append(progress).append(';');
                    }
                    var held = player.getInventory();
                    int logs = logs(player);
                    if (logs > had[0]) {
                        cut[0] += logs - had[0];
                        if (!chopping[0]) trips[0]++;
                        chopping[0] = true;
                    }
                    had[0] = logs;
                    if (iron[0] < 0 && held.count(Items.RAW_IRON) + held.count(Items.IRON_INGOT) > 0) {
                        iron[0] = t;
                        before[0] = cut[0];
                        chopping[0] = false;
                    }
                    if (shield[0] < 0 && (held.count(Items.SHIELD) > 0 || player.getOffHandStack().isOf(Items.SHIELD))) {
                        shield[0] = t;
                        below[0] = player.getBlockY() < o.getY() - 4 && !world.isSkyVisible(player.getBlockPos().up());
                    }
                    if (!player.isAlive() || player.getServerWorld() != world) failed[0] = (player.isAlive() ? "Out of the Overworld" : "Dead") + " at tick " + t;
                    boolean makes = scene == Scene.WOODY || scene == Scene.TABLE || scene == Scene.NOCOAL;
                    context.assertTrue(failed[0] != null || makes && shield[0] >= 0 || t >= watch, "Watching: " + t);
                    if (failed[0] == null) failed[0] = switch (scene) {
                        case WOODY, TABLE, NOCOAL -> shield[0] < 0 ? "No shield in " + watch + " ticks"
                                : !below[0] ? "Its shield made above, not by its iron"
                                : scene == Scene.WOODY && shield[0] > WITHIN ? "Its shield after " + shield[0] + " ticks, over " + WITHIN
                                : scene == Scene.TABLE && before[0] > 3 ? before[0] + " logs with a table carried"
                                : scene == Scene.NOCOAL && trips[0] != 1 ? "Off for wood " + trips[0] + " times" : null;
                        case FAR, EVENING -> scene == Scene.FAR && !grown[0] ? "The far trees never grown" : lines[0] > 0 ? "Wood first" : !first[0].equals("MINE_IRON") ? "Its first step for the shield: " + first[0] : null;
                        case NIGHTFALL -> lines[0] > 0 ? "Wood first by night" : null;
                        case WALLED -> mine[0] < 0 || mine[0] > WALLED_BY ? "For its iron at " + mine[0] : null;
                    };
                    KindredMod.LOGGER.info("Shield wood ({}): {}; {} ticks, iron at {}, a shield at {} ({}), logs cut {} ({} before the iron, {} time(s) off for them), first step {}, for the iron from {}, its line {} time(s), health {}; steps:{}", name,
                            failed[0] == null ? "passed" : "failed: " + failed[0], t, iron[0], shield[0], below[0] ? "below" : "above", cut[0], before[0], trips[0], first[0], mine[0], lines[0], Math.round(player.getHealth()), trail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(failed[0] == null, GameTestMessages.cap(name + ": " + failed[0] + "; its steps:" + trail)))
                .completeIfSuccessful();
    }
}
