package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: a creeper lit close behind a wall the player cannot see past, while it cuts a tree. It cannot see the
 * creeper, but it hears the fuse: it runs (E-71f1a), never into lava on its way, and a creeper that comes into sight as it
 * runs does not start a second, different escape.
 *
 * Technical: the player on its Nether goal, cutting the oak trunk beside it on a stone pad open to the south. Two blocks
 * north, a wall: stone at head height, open at the feet, so the line of sight `creeperAfter` casts (eye to eye) crosses
 * the stone, while the blast's rays to its lower body pass the open cell. Behind it, a creeper with its AI off (it stays
 * where it is), lit once the cutting is under way. On main the goal sees no creeper and cuts on, within the blast's reach (six blocks) as it goes off.
 */
public final class NativeUnseenHissGameTests implements FabricGameTest {
    /** STAGED (E-71f1a): heard, not seen, it runs out of the blast's reach; on main it cuts on within it. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unseenHiss", tickLimit = 1200)
    public void aCreepersFuseHeardBehindAWallItCannotSeePastIsRunFrom(TestContext context) {
        scene(context, Case.UNSEEN);
    }

    /** The guard: lava all across the way away from the sound. The run takes a safe heading or none: never into the lava. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unseenHissLava", tickLimit = 1200)
    public void runningFromAHeardFuseNeverRunsIntoLava(TestContext context) {
        scene(context, Case.LAVA_AWAY);
    }

    /** The creeper comes into sight as it runs (the wall's stone taken out): one run on, no fight or other escape cut in. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unseenHissSeen", tickLimit = 1200)
    public void aCreeperThatComesIntoSightMidRunIsStillOneRun(TestContext context) {
        scene(context, Case.SEEN_MID_RUN);
    }

    /**
     * The guard against a fuse that is no more: a creeper lit in plain sight of a player armed to fight it, and gone ten
     * ticks later (as when killed, before its fuse runs out). The fuse it heard was the seen creeper's own: no run starts
     * once it is gone. In the gate's run 3 on `a29d10bd` Sol, its creeper fought and gone, ran from its fuse (f29e-on-4h-
     * 20261030-sol-170874).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unseenHissGone", tickLimit = 1200)
    public void aFuseHeardFromACreeperInSightThatIsThenGoneIsNotRunFrom(TestContext context) {
        scene(context, Case.SEEN_THEN_GONE);
    }

    private enum Case { UNSEEN, LAVA_AWAY, SEEN_MID_RUN, SEEN_THEN_GONE }

    /** A creeper's blast, power 3, hurts out to twice its power: six blocks. */
    private static final double BLAST_REACH = 6.0;

    private static void scene(TestContext context, Case c) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        // A blast hurts by the difficulty (none at peaceful): normal for this test, put back as it ends.
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        BlockPos[] origin = new BlockPos[1];
        CreeperEntity[] creeper = new CreeperEntity[1];
        long[] litAt = {-1};
        boolean[] inLava = new boolean[1];
        float[] fell = new float[1];
        // The least health it had from the lighting on: at full food it heals back within seconds of the blast.
        float[] least = {20};
        // How far off it was as the creeper went off: a creeper's blast (power 3) reaches six blocks.
        double[] atBlast = {-1};
        List<String> steps = new ArrayList<>();
        long[] goneAt = {-1};
        List<String> afterGone = new ArrayList<>();
        context.runAtEveryTick(() -> {
            var player = f.runtime.nativeBody(f.id).map(NativePlayerBody::entity).orElse(null);
            if (player == null || origin[0] == null) return;
            inLava[0] |= player.isInLava();
            fell[0] = Math.max(fell[0], player.fallDistance);
            if (litAt[0] >= 0) {
                least[0] = Math.min(least[0], player.getHealth());
                if (atBlast[0] < 0 && creeper[0] != null && creeper[0].isRemoved()) atBlast[0] = player.getPos().distanceTo(creeper[0].getPos());
                var bots = f.runtime.panelBots(Actor.console());
                if (!bots.isEmpty()) {
                    String doing = bots.getFirst().goalProgress();
                    if (steps.isEmpty() || !steps.getLast().equals(doing)) {
                        steps.add(doing);
                        if (goneAt[0] >= 0) afterGone.add(doing);
                    }
                }
                // Lit in sight and gone ten ticks later.
                if (c == Case.SEEN_THEN_GONE && goneAt[0] < 0 && context.getWorld().getServer().getTicks() >= litAt[0] + 10) {
                    creeper[0].discard();
                    goneAt[0] = context.getWorld().getServer().getTicks();
                }
                // The creeper comes into sight once the run is under way.
                if (c == Case.SEEN_MID_RUN && steps.stream().anyMatch(s -> s.contains("Run from creeper"))
                        && !context.getWorld().getBlockState(origin[0].add(0, 1, -2)).isAir()) {
                    context.getWorld().setBlockState(origin[0].add(0, 1, -2), Blocks.AIR.getDefaultState());
                }
            }
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Ears"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos o = origin[0] = f.player().getBlockPos().up(20).toImmutable();
                    FixtureGround.keep(context, o.add(-8, -3, -8), o.add(8, 6, 18));
                    for (int x = -8; x <= 8; x++) for (int z = -8; z <= 18; z++) {
                        for (int y = -3; y <= -1; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
                        for (int y = 0; y <= 6; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    // Low walls round the pad, so nothing walks off it but the way it is meant to.
                    for (int x = -8; x <= 8; x++) for (int z = -8; z <= 18; z++) {
                        if (Math.abs(x) == 8 || z == -8 || z == 18) world.setBlockState(o.add(x, 0, z), Blocks.STONE.getDefaultState());
                    }
                    // The wall two north: stone at head height, open at the feet, three wide (none where the creeper is seen).
                    if (c != Case.SEEN_THEN_GONE) for (int x = -1; x <= 1; x++) world.setBlockState(o.add(x, 1, -2), Blocks.STONE.getDefaultState());
                    // The oak beside it, to the east, five logs high under its leaves.
                    for (int y = 0; y < 5; y++) world.setBlockState(o.add(2, y, 0), Blocks.OAK_LOG.getDefaultState());
                    for (BlockPos l : BlockPos.iterate(o.add(1, 4, -1), o.add(3, 6, 1))) {
                        if (world.getBlockState(l).isAir()) world.setBlockState(l, Blocks.OAK_LEAVES.getDefaultState()
                                .with(net.minecraft.block.LeavesBlock.PERSISTENT, true));
                    }
                    // The guard: lava all across the pad from two south of it, four deep.
                    if (c == Case.LAVA_AWAY) {
                        for (int x = -7; x <= 7; x++) for (int z = 2; z <= 5; z++) world.setBlockState(o.add(x, -1, z), Blocks.LAVA.getDefaultState());
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0); // Facing south (+z).
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.BREAD, 8));
                    // Armed where it fights the creeper it sees (as in the corpus's scenes), so that its seen creeper's own
                    // step is a fight, not the same run.
                    if (c == Case.SEEN_THEN_GONE) inventory.setStack(1, new ItemStack(Items.IRON_SWORD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the pad"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    var bot = f.runtime.panelBots(Actor.console()).getFirst();
                    context.assertTrue(bot.goalProgress().contains("logs") && "native_break".equals(bot.task()), "Cutting the oak: " + bot.goalProgress());
                    var player = f.player();
                    context.assertTrue(player.squaredDistanceTo(Vec3d.ofBottomCenter(origin[0])) < 2.5 * 2.5, "Cutting it from beside it");
                    var world = context.getWorld();
                    creeper[0] = EntityType.CREEPER.create(world);
                    creeper[0].refreshPositionAndAngles(origin[0].getX() + 0.5, origin[0].getY(), origin[0].getZ() - 2.5, 180, 0);
                    creeper[0].setPersistent();
                    creeper[0].setAiDisabled(true);
                    world.spawnEntity(creeper[0]);
                    context.assertTrue(c == Case.SEEN_THEN_GONE ? player.canSee(creeper[0]) : !player.canSee(creeper[0]),
                            c == Case.SEEN_THEN_GONE ? "The creeper in its sight" : "The creeper out of its sight");
                    creeper[0].ignite();
                    litAt[0] = world.getServer().getTicks();
                    KindredMod.LOGGER.info("E-71f1a fixture {}: creeper lit at {}, the player at {}, health {}", c, creeper[0].getBlockPos().toShortString(),
                            player.getBlockPos().toShortString(), player.getHealth());
                })
                .createAndAdd(() -> {
                    context.assertTrue(!creeper[0].isAlive() || creeper[0].isRemoved(), "The creeper went off, or is gone");
                    KindredMod.LOGGER.info("E-71f1a fixture {}: the creeper gone ({}), difficulty {}, the player {} blocks off", c, creeper[0].getRemovalReason(),
                            context.getWorld().getDifficulty(), String.format("%.1f", f.player().getPos().distanceTo(creeper[0].getPos())));
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getServer().getTicks() >= litAt[0] + 60, "The blast over"))
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("E-71f1a fixture {}: {} blocks off as it went, least health {}, now {} at {}, steps {}, in lava {}, fell {}", c,
                            String.format("%.1f", atBlast[0]), least[0], player.getHealth(),
                            player.getBlockPos().subtract(origin[0]).toShortString(), steps, inLava[0], fell[0]);
                    context.assertTrue(!inLava[0], "Never in the lava");
                    context.assertTrue(fell[0] <= 3, "Never off an edge: fell " + fell[0]);
                    if (c == Case.SEEN_THEN_GONE) {
                        context.assertTrue(afterGone.stream().noneMatch(s -> s.contains("Run from creeper")),
                                "No run from a fuse that is no more: after it was gone, " + afterGone);
                    } else if (c != Case.LAVA_AWAY) {
                        context.assertTrue(player.isAlive() && atBlast[0] >= BLAST_REACH, "STAGED (E-71f1a): it ran from the fuse it heard, out of the blast's reach: "
                                + String.format("%.1f", atBlast[0]) + " blocks off as it went, least health " + least[0] + ", steps " + steps);
                    }
                    if (c == Case.SEEN_MID_RUN) {
                        context.assertTrue(steps.stream().noneMatch(s -> s.contains("Fight") || s.contains("Back off") || s.contains("Take cover")),
                                "One run: no fight, back-off or cover cut in: " + steps);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
