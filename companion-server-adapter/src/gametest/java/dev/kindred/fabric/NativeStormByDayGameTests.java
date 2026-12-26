package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player in a thunderstorm by day goes on with its day. Badly hurt, it still shuts itself in, and a night
 * in a storm is a night. A bed it carries it uses by day only where that brings the next morning.
 *
 * Technical: F-25c6k39, STAGED from main-t74's 404, whose three players waited a night, a stormy day and a night for daylight. The
 * storm, the hour, the health and the pack are the fixture's; flat ground, three of dirt over stone, no hostile near. The cases and
 * the bars are in its evidence.
 */
public final class NativeStormByDayGameTests implements FabricGameTest {
    private static final long NOON = 6_000, MIDNIGHT = 18_000;
    private static final int WATCH = 1_200, WIDE = 34, DEEP = 14, HIGH = 8, TREE_OFF = 20, COW_OFF = 10;

    private enum Scene { LOGS, HURT, HUNGRY, NIGHT, CLEAR, BED_ALONE, BED_OTHER, BED_PERSON;
        boolean bed() { return name().startsWith("BED"); }
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayLogs", tickLimit = 2_000)
    public void atNoonInAStormItFetchesItsLog(TestContext context) { day(context, "Stormlogs", Scene.LOGS); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayHurt", tickLimit = 2_000)
    public void badlyHurtAtNoonInAStormItShutsItselfIn(TestContext context) { day(context, "Stormhurt", Scene.HURT); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayHungry", tickLimit = 2_000)
    public void hungryAtNoonInAStormItGoesForTheAnimalInSight(TestContext context) { day(context, "Stormhungry", Scene.HUNGRY); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayNight", tickLimit = 2_000)
    public void atNightInAStormItShutsItselfIn(TestContext context) { day(context, "Stormnight", Scene.NIGHT); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayClear", tickLimit = 2_000)
    public void atNoonInClearWeatherItFetchesItsLog(TestContext context) { day(context, "Clearlogs", Scene.CLEAR); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayBedAlone", tickLimit = 2_000)
    public void aloneWithABedItSleepsThroughTheStorm(TestContext context) { day(context, "Stormbed", Scene.BED_ALONE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayBedOther", tickLimit = 2_000)
    public void withAnotherAiPlayerUpItSleepsAndTheDayPasses(TestContext context) { day(context, "Stormbedtwo", Scene.BED_OTHER); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stormDayBedPerson", tickLimit = 2_000)
    public void withAPersonUpItWorksOn(TestContext context) { day(context, "Stormbedper", Scene.BED_PERSON); }

    private static ServerPlayerEntity other(TestContext context) {
        return context.getWorld().getServer().getPlayerManager().getPlayer("Upandabout");
    }

    private static void lay(TestContext context, BlockPos o, Scene scene) {
        var world = context.getWorld();
        BlockPos low = o.add(-WIDE, -DEEP, -WIDE), high = o.add(WIDE, HIGH, WIDE);
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int down = o.getY() - cell.getY();
            world.setBlockState(cell, (down <= 0 ? Blocks.AIR : down <= 3 ? Blocks.DIRT : Blocks.STONE).getDefaultState());
        }
        if (!scene.bed()) for (int y = 0; y <= 3; y++) world.setBlockState(o.add(TREE_OFF, y, 0), Blocks.OAK_LOG.getDefaultState());
    }

    private static void day(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1_900);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 16, 40));
        long from = scene == Scene.NIGHT ? MIDNIGHT : NOON, hourBefore = context.getWorld().getTimeOfDay();
        int[] n = {0}, dug = {-1}, shut = {-1}, slept = {-1}, jumped = {-1}, got = {-1}, waited = {0};
        long[] clock = {from};
        String[] last = {""}, failed = {null};
        var person = new ServerPlayerEntity[1];
        StringBuilder trail = new StringBuilder();
        FixtureGround.whenDone(context, () -> {
            context.getWorld().setWeather(12_000, 0, false, false);
            context.getWorld().setTimeOfDay(hourBefore);
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> { if (scene == Scene.BED_OTHER) f.runtime.createNative(f.source, "Upandabout"); })
                .createAndAdd(() -> context.assertTrue(scene != Scene.BED_OTHER || other(context) != null, "The other's body"))
                .createAndAdd(() -> {
                    lay(context, o, scene);
                    var world = context.getWorld();
                    var player = f.player();
                    var held = player.getInventory();
                    held.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    ItemStack[] kit = scene.bed() ? new ItemStack[] {new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.WOODEN_SWORD), new ItemStack(Items.STICK, 8), new ItemStack(Items.OAK_LOG, 16),
                            new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.BREAD, 16), new ItemStack(Items.WHITE_BED)}
                            : scene == Scene.HUNGRY ? new ItemStack[] {new ItemStack(Items.WOODEN_SWORD)} : new ItemStack[0];
                    for (int slot = 0; slot < kit.length; slot++) held.setStack(slot, kit[slot]);
                    // Too hungry to heal, so it stays as hurt as it is set.
                    player.setHealth(scene == Scene.HURT ? 8 : scene == Scene.HUNGRY ? 11 : 20);
                    player.getHungerManager().setFoodLevel(scene == Scene.HURT ? 17 : scene == Scene.HUNGRY ? 10 : 20);
                    player.getHungerManager().setSaturationLevel(scene == Scene.HURT || scene == Scene.HUNGRY ? 0 : 5);
                    if (scene == Scene.CLEAR) world.setWeather(24_000, 0, false, false);
                    else world.setWeather(0, 24_000, true, true);
                    world.setTimeOfDay(from);
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    if (scene == Scene.BED_OTHER) other(context).refreshPositionAndAngles(o.getX() + 12.5, o.getY(), o.getZ() + 12.5, 0, 0);
                    if (scene == Scene.BED_PERSON) person[0] = MockPlayers.survival(context, "Night-owl", new BlockPos(52, 16, 52));
                    if (scene == Scene.HUNGRY) {
                        var cow = EntityType.COW.create(world);
                        cow.refreshPositionAndAngles(o.getX() + COW_OFF + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                        cow.setPersistent();
                        world.spawnEntity(cow);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && context.getWorld().isNight() == (scene != Scene.CLEAR), "In place, the storm full"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // STAGED: the tree it knows from before, its world named first.
                    if (!scene.bed()) {
                        var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                        knowledge.in(context.getWorld().getRegistryKey().getValue().toString());
                        for (int y = 0; y <= 3; y++) knowledge.remember(WorldKnowledge.Kind.LOG, o.add(TREE_OFF, y, 0));
                    }
                    clock[0] = context.getWorld().getTimeOfDay();
                })
                .createAndAdd(() -> {
                    int t = n[0]++;
                    var world = context.getWorld();
                    var player = f.player();
                    BlockPos feet = player.getBlockPos();
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (dug[0] < 0 && progress.contains("Dig in for the night")) dug[0] = t;
                        if (trail.length() < 1_500) trail.append(' ').append(t).append(" @").append(feet.subtract(o).toShortString()).append(' ').append(progress).append(';');
                    }
                    if (last[0].endsWith("Wait for daylight")) waited[0]++;
                    if (shut[0] < 0 && dug[0] >= 0 && feet.getY() <= o.getY() - 3 && !world.isSkyVisible(feet.up())) shut[0] = t;
                    if (slept[0] < 0 && player.isSleeping()) slept[0] = t;
                    if (jumped[0] < 0 && world.getTimeOfDay() > clock[0] + 100) jumped[0] = t;
                    clock[0] = world.getTimeOfDay();
                    var held = player.getInventory();
                    if (got[0] < 0 && (scene.bed() ? held.count(Items.STONE_PICKAXE) : scene == Scene.HUNGRY ? held.count(Items.BEEF) + held.count(Items.COOKED_BEEF) : held.count(Items.OAK_LOG)) > 0) got[0] = t;
                    String at = " (tick " + t + ", at " + feet.subtract(o).toShortString() + ")";
                    boolean fetches = scene == Scene.LOGS || scene == Scene.CLEAR || scene == Scene.HUNGRY;
                    if (failed[0] == null) {
                        if (!player.isAlive()) failed[0] = "Dead" + at;
                        else if ((fetches || scene == Scene.BED_PERSON) && dug[0] >= 0 && got[0] < 0) failed[0] = "Digs in for the night" + at;
                        else if (scene == Scene.BED_PERSON && slept[0] >= 0) failed[0] = "Lies down with a person up" + at;
                        else if ((scene == Scene.HURT || scene == Scene.NIGHT) && got[0] >= 0) failed[0] = "Out for its log" + at;
                    }
                    boolean done = failed[0] != null || (fetches ? got[0] >= 0 : scene == Scene.BED_ALONE || scene == Scene.BED_OTHER ? jumped[0] >= 0 : t >= WATCH);
                    context.assertTrue(done || t >= WATCH, "Watching: " + t);
                    if (failed[0] == null) {
                        if (fetches && got[0] < 0) failed[0] = "Nothing fetched within " + WATCH + at;
                        else if ((scene == Scene.HURT || scene == Scene.NIGHT) && shut[0] < 0) failed[0] = "Not below ground within " + WATCH + at;
                        else if ((scene == Scene.BED_ALONE || scene == Scene.BED_OTHER) && (slept[0] < 0 || jumped[0] < 0)) failed[0] = "The day not slept through within " + WATCH + at;
                        else if (scene == Scene.BED_PERSON && got[0] < 0) failed[0] = "No stone pickaxe within " + WATCH + at;
                    }
                    KindredMod.LOGGER.info("Storm by day ({}): {}; dig given at {}, below at {}, waited for daylight {} ticks, asleep at {}, the clock jumped at {}, first gain at {}, health {}, time {}; steps:{}", name,
                            failed[0] == null ? "passed" : "failed: " + failed[0], dug[0], shut[0], waited[0], slept[0], jumped[0], got[0], Math.round(player.getHealth()), world.getTimeOfDay(), trail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .createAndAdd(() -> context.assertTrue(failed[0] == null, GameTestMessages.cap(name + ": " + failed[0] + "; its steps:" + trail)))
                .completeIfSuccessful();
    }
}
