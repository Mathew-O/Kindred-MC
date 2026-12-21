package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * F-22c141: the corpus scene {@code factions-e40a16seeds-b7b4bec-20261030-echo-43234} fails 7 runs in 10 on main
 * {@code 1c101182}. There, at midnight, with five dirt and nothing else, the player's "Dig in for the night" was stopped
 * "A hostile mob is attacking; fight back first" at step after step while skeletons shot at it from range, so the shelter
 * that would have taken it out of their line was never finished, and it died fighting them with dirt in hand.
 */
public final class NativeNightDigInGameTests implements FabricGameTest {
    /** Where the player stands, in the test's own ground. */
    private static final BlockPos AT = new BlockPos(30, 6, 30);
    /** How far the open ground runs from it on every side. */
    private static final int REACH = 20;
    /** How deep the dirt runs under its feet: room for a dig-in three down, and more. */
    private static final int DEPTH = 6;
    /** How far off the two skeletons stand, on either side of it. */
    private static final double SKELETONS_OFF = 10;
    /** The budget, from the goal's start: the scene's own. */
    private static final int BUDGET = 1200;
    /** How far below where it started it must be at the budget's end: in the ground, out of a skeleton's line. */
    private static final int DUG = 2;

    /**
     * In plain terms: an AI player caught out at night with no armour, no tools and a handful of dirt, two skeletons
     * shooting at it from across open ground, digs itself into the ground and lives, rather than having its dig stopped at
     * every arrow and dying in the open.
     *
     * Technical: F-22c141, from the corpus scene above. STAGED, the scene's conditions only (no failure staged, no hole
     * dug for it, its health and hunger the fixture's own):
     * <ul>
     * <li>night: time of day 18,000 (midnight), clear weather;</li>
     * <li>dirt only: its inventory five dirt and nothing else, no armour;</li>
     * <li>open ground: dirt {@value #DEPTH} deep, open to the sky, {@value #REACH} blocks every way from it, nothing on it;</li>
     * <li>two skeletons about {@value #SKELETONS_OFF} blocks off, east and west of it, their target the player, in helmets
     * (the night is held; the helmets only keep a fixture's sunrise from deciding it), normal difficulty while it runs.</li>
     * </ul>
     * The Nether portal goal, as the scene's run plays. Passes if, {@value #BUDGET} ticks after the goal starts, the player
     * it started with is alive, never having died, and its feet are at least {@value #DUG} blocks below where it started.
     * Fails otherwise.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "nightDigIn", tickLimit = BUDGET + 400)
    public void caughtOutAtNightWithOnlyDirtAndSkeletonsShootingItDigsInAndLives(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        BlockPos[] start = {null};
        long[] started = {-1};
        ServerPlayerEntity[] body = {null};
        boolean[] died = {false};
        int[] lowest = {Integer.MAX_VALUE};
        StringBuilder steps = new StringBuilder();
        String[] lastStep = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context);
                    f.runtime.createNative(f.source, "Caughtout");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    start[0] = context.getAbsolutePos(AT);
                    player.refreshPositionAndAngles(start[0].getX() + 0.5, start[0].getY(), start[0].getZ() + 0.5, 0, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start[0]), "Standing on its ground"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIRT, 5));
                    inventory.selectedSlot = 0;
                    server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                    context.getWorld().setWeather(12_000, 0, false, false);
                    context.getWorld().setTimeOfDay(18_000);
                    skeleton(context, player, SKELETONS_OFF);
                    skeleton(context, player, -SKELETONS_OFF);
                    body[0] = player;
                    started[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(18_000);
                    died[0] |= player != body[0] || !player.isAlive() || player.getHealth() <= 0;
                    if (!died[0]) lowest[0] = Math.min(lowest[0], player.getBlockY());
                    String step = f.runtime.goalStepForTest(f.id);
                    if (!died[0] && step != null && !step.equals(lastStep[0])) {
                        lastStep[0] = step;
                        steps.append('@').append(context.getTick() - started[0]).append(' ').append(step)
                                .append(String.format(" [health %.1f, y %d], ", player.getHealth(), player.getBlockY() - start[0].getY()));
                    }
                    context.assertTrue(context.getTick() - started[0] >= BUDGET, "The budget not yet spent");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    int down = start[0].getY() - player.getBlockY();
                    KindredMod.LOGGER.info("Night dig-in (F-22c141): died {}, {} below its start (lowest {}), health {}; its steps {}", died[0], down,
                            start[0].getY() - lowest[0], String.format("%.1f", player.getHealth()), steps);
                    context.assertTrue(!died[0] && player.isAlive(), "Alive, never killed (its steps " + steps + ")");
                    context.assertTrue(down >= DUG, "Dug in at least " + DUG + " below its start: " + down + " (its steps " + steps + ")");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** How near the zombie stands in the guard case: within a strike. */
    private static final double ZOMBIE_OFF = 1.5;
    /** How long the guard case watches: long enough for the first turns of its choice, and some more. */
    private static final int GUARD = 200;

    /**
     * In plain terms: the same night, but with a zombie right beside it as well as the skeletons: it deals with the zombie
     * (fights it, backs off or takes cover) rather than start digging with a zombie striking at it.
     *
     * Technical: F-22c141's guard. STAGED as the case above (night, dirt only, open dirt ground, the two skeletons
     * {@value #SKELETONS_OFF} off), with a zombie {@value #ZOMBIE_OFF} blocks north of it, in a helmet, its target the player.
     * Passes if, within {@value #GUARD} ticks of the goal's start, a "fight back" step (defend's) is given, and no night
     * dig-in step is given while the zombie is alive and within 3 blocks of it. Fails otherwise.
     */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "nightDigInGuard", tickLimit = GUARD + 400)
    public void caughtOutAtNightWithAZombieInReachAsWellItDealsWithTheZombieFirst(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        BlockPos[] start = {null};
        long[] started = {-1};
        net.minecraft.entity.mob.ZombieEntity[] zombie = {null};
        boolean[] defended = {false};
        String[] digWithZombie = {null};
        StringBuilder steps = new StringBuilder();
        String[] lastStep = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context);
                    f.runtime.createNative(f.source, "Caughtnear");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    start[0] = context.getAbsolutePos(AT);
                    player.refreshPositionAndAngles(start[0].getX() + 0.5, start[0].getY(), start[0].getZ() + 0.5, 0, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start[0]), "Standing on its ground"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.DIRT, 5));
                    inventory.selectedSlot = 0;
                    server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                    context.getWorld().setWeather(12_000, 0, false, false);
                    context.getWorld().setTimeOfDay(18_000);
                    skeleton(context, player, SKELETONS_OFF);
                    skeleton(context, player, -SKELETONS_OFF);
                    var z = context.spawnEntity(EntityType.ZOMBIE,
                            context.getRelative(new net.minecraft.util.math.Vec3d(player.getX(), player.getY(), player.getZ() - ZOMBIE_OFF)));
                    z.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    z.setPersistent();
                    z.setTarget(player);
                    zombie[0] = z;
                    started[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(18_000);
                    String step = f.runtime.goalStepForTest(f.id);
                    String progress = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                    if (step != null && !step.equals(lastStep[0])) {
                        lastStep[0] = step;
                        steps.append('@').append(context.getTick() - started[0]).append(' ').append(progress).append(", ");
                    }
                    defended[0] |= progress != null && progress.contains("fight back - ");
                    boolean near = zombie[0].isAlive() && zombie[0].distanceTo(player) < 3;
                    if (near && digWithZombie[0] == null && progress != null && progress.contains("shelter for the night - Dig in for the night"))
                        digWithZombie[0] = String.format("@%d, the zombie %.1f off", context.getTick() - started[0], zombie[0].distanceTo(player));
                    context.assertTrue(context.getTick() - started[0] >= GUARD, "The guard's time not yet spent");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Night dig-in guard (F-22c141): defended {}, dug in with the zombie in reach {}; its steps {}", defended[0], digWithZombie[0], steps);
                    context.assertTrue(defended[0], "A fight-back step given (its steps " + steps + ")");
                    context.assertTrue(digWithZombie[0] == null, "No dig-in with the zombie in reach: " + digWithZombie[0] + " (its steps " + steps + ")");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Dirt {@link #DEPTH} deep under open air, {@link #REACH} every way from {@link #AT}: kept, and put back as the test ends. */
    private static void ground(TestContext context) {
        BlockPos low = new BlockPos(AT.getX() - REACH, AT.getY() - DEPTH, AT.getZ() - REACH);
        BlockPos high = new BlockPos(AT.getX() + REACH, AT.getY() + 4, AT.getZ() + REACH);
        FixtureGround.keep(context, context.getAbsolutePos(low), context.getAbsolutePos(high));
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            context.setBlockState(cell, cell.getY() < AT.getY() ? Blocks.DIRT.getDefaultState() : Blocks.AIR.getDefaultState());
        }
    }

    /** A skeleton {@code dx} blocks east (west if negative) of the player, its target the player, in a helmet, kept. */
    private static void skeleton(TestContext context, ServerPlayerEntity player, double dx) {
        // Spawned with its goals: TestContext.spawnMob clears them (F-22c80).
        SkeletonEntity skeleton = context.spawnEntity(EntityType.SKELETON,
                context.getRelative(new net.minecraft.util.math.Vec3d(player.getX() + dx, player.getY(), player.getZ())));
        skeleton.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        skeleton.setPersistent();
        skeleton.setTarget(player);
    }
}
