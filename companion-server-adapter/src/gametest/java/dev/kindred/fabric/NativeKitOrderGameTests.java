package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: back from a death, by night and with no wood for its shield, an AI player goes on with its iron chestplate instead
 * of sitting till morning. By day, hurt, or with a bed, it does as before, and the shield's one iron is never spent on it.
 *
 * Technical: F-25c4gg, STAGED: killed with nothing held, respawned on the plot, then given the case's pack; its lit portal nine off,
 * no tree, no hostile near. The iron of the cave is in its end wall, two deep, its mouth 14 off, a step down a block, and known. The cases and
 * the bars are in its evidence.
 */
public final class NativeKitOrderGameTests implements FabricGameTest {
    private static final long NIGHT = 13_800, DAY = 1_000, DAWN = 23_460;
    private static final int PACK_WATCH = 5_000, CAVE_WATCH = (int) (DAWN - NIGHT), GUARD_WATCH = 3_000;
    private static final int WIDE = 34, DEEP = 14, HIGH = 8, MOUTH = 14, IRON = 9;

    private enum Scene { PACK, CAVE, DAYTIME, HURT, BED, EIGHT, NOCOAL }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderPack", tickLimit = PACK_WATCH + 1_200)
    public void byNightWithTheIronInItsPackItMakesTheChestplate(TestContext context) { play(context, "Packed", Scene.PACK, PACK_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderCave", tickLimit = CAVE_WATCH + 1_200)
    public void byNightItFetchesTheChestplatesIronToo(TestContext context) { play(context, "Caveiron", Scene.CAVE, CAVE_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderDay", tickLimit = GUARD_WATCH + 1_200)
    public void byDayTheShieldComesFirst(TestContext context) { play(context, "Dayfirst", Scene.DAYTIME, GUARD_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderHurt", tickLimit = GUARD_WATCH + 1_200)
    public void badlyHurtItStaysIn(TestContext context) { play(context, "Hurtkit", Scene.HURT, GUARD_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderBed", tickLimit = GUARD_WATCH + 1_200)
    public void withABedItSleeps(TestContext context) { play(context, "Bedkit", Scene.BED, GUARD_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderEight", tickLimit = PACK_WATCH + 1_200)
    public void withEightIronItSpendsNoneOfTheShields(TestContext context) { play(context, "Eightiron", Scene.EIGHT, PACK_WATCH); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "kitOrderNoCoal", tickLimit = GUARD_WATCH + 1_200)
    public void withItsIronHeldAndNoCoalKnownTheSearchIsTheShields(TestContext context) { play(context, "Nocoal", Scene.NOCOAL, GUARD_WATCH); }

    private static java.util.List<BlockPos> iron(BlockPos o) {
        var ore = new java.util.ArrayList<BlockPos>();
        for (int in = 0; in < 2; in++) for (int y = 0; y < 3; y++) for (int z = -1; z <= 1; z++) ore.add(o.add(-MOUTH - 13 - in, -10 + y, z));
        return ore;
    }

    private static void lay(TestContext context, BlockPos o, Scene scene) {
        var world = context.getWorld();
        BlockPos low = o.add(-WIDE, -DEEP, -WIDE), high = o.add(WIDE, HIGH, WIDE);
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int down = o.getY() - cell.getY();
            world.setBlockState(cell, (down <= 0 ? Blocks.AIR : down <= 3 ? Blocks.DIRT : Blocks.STONE).getDefaultState());
        }
        if (scene == Scene.CAVE || scene == Scene.NOCOAL) {
            for (int i = 0; i <= 12; i++) for (int y = 0; y < 3; y++) for (int z = -1; z <= 1; z++) world.setBlockState(o.add(-MOUTH - i, -Math.min(i, 10) + y, z), Blocks.AIR.getDefaultState());
            for (BlockPos at : iron(o)) world.setBlockState(at, (scene == Scene.CAVE ? Blocks.IRON_ORE : Blocks.COAL_ORE).getDefaultState());
        }
        BlockPos foot = o.add(9, 0, -9);
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) if (x == 0 || x == 3 || y == 0 || y == 4) world.setBlockState(foot.add(x, y, 0), Blocks.OBSIDIAN.getDefaultState());
        for (int x = 1; x < 3; x++) for (int y = 1; y < 4; y++) world.setBlockState(foot.add(x, y, 0), Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.X),
                net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
    }

    private static void stage(ServerPlayerEntity player, Scene scene) {
        var held = player.getInventory();
        held.clear();
        boolean pack = scene != Scene.CAVE;
        ItemStack[] kit = {new ItemStack(Items.STONE_SWORD), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COOKED_BEEF, 12),
                new ItemStack(Items.COBBLESTONE, 56), new ItemStack(Items.TORCH, 8), pack ? new ItemStack(Items.RAW_IRON, scene == Scene.EIGHT ? IRON - 1 : IRON) : ItemStack.EMPTY,
                pack ? new ItemStack(Items.CRAFTING_TABLE) : ItemStack.EMPTY, pack ? new ItemStack(Items.FURNACE) : ItemStack.EMPTY, pack && scene != Scene.NOCOAL ? new ItemStack(Items.COAL, 4) : ItemStack.EMPTY,
                scene == Scene.BED ? new ItemStack(Items.WHITE_BED) : ItemStack.EMPTY};
        for (int slot = 0; slot < kit.length; slot++) held.setStack(slot, kit[slot]);
        player.setHealth(scene == Scene.HURT ? 8 : 20);
        player.getHungerManager().setFoodLevel(scene == Scene.HURT ? 17 : 20);
        player.getHungerManager().setSaturationLevel(scene == Scene.HURT ? 0 : 5);
        // Too hungry to heal and nothing to eat, so it stays as hurt as it is set.
        if (scene == Scene.HURT) held.setStack(3, ItemStack.EMPTY);
    }

    /** What of the shield's iron lies in the furnace by it. */
    private static int smelted(ServerPlayerEntity player) {
        int found = 0;
        for (BlockPos cell : BlockPos.iterate(player.getBlockPos().add(-5, -3, -5), player.getBlockPos().add(5, 3, 5))) {
            if (player.getServerWorld().getBlockEntity(cell) instanceof net.minecraft.block.entity.FurnaceBlockEntity furnace)
                for (int slot = 0; slot < furnace.size(); slot++) if (furnace.getStack(slot).isOf(Items.RAW_IRON) || furnace.getStack(slot).isOf(Items.IRON_INGOT)) found += furnace.getStack(slot).getCount();
        }
        return found;
    }

    private static boolean plate(ServerPlayerEntity player) {
        return player.getInventory().count(Items.IRON_CHESTPLATE) > 0 || player.getInventory().getArmorStack(2).isOf(Items.IRON_CHESTPLATE);
    }

    private static void play(TestContext context, String name, Scene scene, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 1_000);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 16, 40));
        long from = scene == Scene.DAYTIME ? DAY : NIGHT;
        int[] n = {0}, waited = {0}, open = {0}, dug = {-1}, coal = {0}, made = {-1}, slept = {-1}, lines = {0}, most = {0};
        String[] last = {""}, failed = {null};
        StringBuilder trail = new StringBuilder();
        ServerPlayerEntity[] dead = {null};
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("kitOrder" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                if (event.getMessage().getFormattedMessage().startsWith("F-25c4gg: " + name) && event.getMessage().getFormattedMessage().contains(" passes its ")) lines[0]++;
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
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -135, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setSpawnPoint(world.getRegistryKey(), o, -135, true, false);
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
                    if (scene == Scene.CAVE) for (BlockPos at : iron(o)) knowledge.remember(WorldKnowledge.Kind.IRON_ORE, at);
                    context.getWorld().setTimeOfDay(from);
                })
                .createAndAdd(() -> {
                    int t = n[0]++;
                    var world = context.getWorld();
                    var player = f.player();
                    // A night slept through moves the clock itself: let be from then on.
                    if (slept[0] < 0) world.setTimeOfDay(from + t);
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    String at = player.getBlockPos().subtract(o).toShortString().replace(" ", "");
                    if (!progress.equals(last[0])) {
                        boolean fresh = !progress.contains("Dig in for the night") || !last[0].contains("Dig in for the night");
                        last[0] = progress;
                        if (fresh && trail.length() < 2_600) trail.append(' ').append(t).append(" @").append(at).append(' ').append(progress).append(';');
                    }
                    var held = player.getInventory();
                    if (last[0].contains("aylight")) waited[0]++;
                    if (last[0].contains("coal")) coal[0]++;
                    // Out under the open sky by night, once it had a roof over it tonight.
                    boolean sky = world.isSkyVisible(player.getBlockPos().up());
                    if (dug[0] < 0 && !sky && t > 40) dug[0] = t;
                    if (dug[0] >= 0 && sky) open[0]++;
                    if (slept[0] < 0 && player.isSleeping()) slept[0] = t;
                    if (made[0] < 0 && plate(player)) made[0] = t;
                    most[0] = Math.max(most[0], held.count(Items.RAW_IRON) + held.count(Items.IRON_INGOT));
                    if (!player.isAlive() || player.getServerWorld() != world) failed[0] = (player.isAlive() ? "Out of the Overworld" : "Dead") + " at tick " + t;
                    boolean done = failed[0] != null || switch (scene) {
                        case PACK -> made[0] >= 0;
                        case CAVE -> most[0] >= IRON;
                        case BED -> slept[0] >= 0;
                        // With coal in the pack the case is over: what comes then is the first case's.
                        case NOCOAL -> held.count(Items.COAL) > 0;
                        default -> false;
                    };
                    context.assertTrue(done || t >= watch, "Watching: " + t);
                    int iron = held.count(Items.IRON_INGOT) + held.count(Items.RAW_IRON);
                    if (failed[0] == null) failed[0] = switch (scene) {
                        case PACK -> made[0] < 0 ? "No chestplate in " + watch + " ticks of night" : iron + smelted(player) < 1 ? "No iron left for its shield" : null;
                        case CAVE -> most[0] < IRON ? "No more than " + most[0] + " iron by dawn" : null;
                        case BED -> slept[0] < 0 ? "Not asleep in " + watch + " ticks" : made[0] >= 0 ? "A chestplate before it slept" : null;
                        case DAYTIME, HURT -> made[0] >= 0 ? "A chestplate made" : lines[0] > 0 ? "Its shield passed over" : null;
                        case NOCOAL -> coal[0] == 0 ? "No search for coal" : lines[0] > 0 ? "Its shield passed over for the same coal" : null;
                        case EIGHT -> made[0] >= 0 ? "A chestplate made with the shield's iron" : null;
                    };
                    KindredMod.LOGGER.info("Kit order ({}): {}; {} ticks, a chestplate at {}, iron in the pack {} (most {}), waited for daylight in {}, a roof over it from {} and out under the sky after that in {}, asleep at {}, after coal in {}, its line {} time(s), health {}; steps:{}", name,
                            failed[0] == null ? "passed" : "failed: " + failed[0], t, made[0], iron, most[0], waited[0], dug[0], open[0], slept[0], coal[0], lines[0], Math.round(player.getHealth()), trail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(failed[0] == null, GameTestMessages.cap(name + ": " + failed[0] + "; its steps:" + trail)))
                .completeIfSuccessful();
    }
}
