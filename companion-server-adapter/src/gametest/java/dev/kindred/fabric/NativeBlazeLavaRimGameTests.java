package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the Nether that sees a blaze over open lava, with no ground near it, does not walk to
 * the lava's rim and stand there trying to fight it; with ground under the blaze it closes on it and fights as before.
 *
 * Technical, STAGED (F-25c6m2): {@link NativeBlazeReachGameTests}'s closed hall at Y {@value #HALL_Y}, the player set in
 * its middle, a blaze {@value #OFF} off and three up with its AI off. LAVA: the hall's floor within {@value #POOL} of
 * the blaze's column is lava over bricks, so no ground it can stand on lies within 12 of the blaze. Asserted over
 * {@value #WATCH} ticks: never in lava; and, while its task is the close on the blaze or the fight with it (what this
 * change answers for), never more than {@value #EDGE_RUN} ticks in a row at a lava edge (lava under one of the nine cells
 * round its feet). On #567's close it walked to the rim and, the fight unable to close in, stood there 300 ticks a
 * fight, again and again: at a lava edge 1,061 to 2,355 of 2,400 ticks in five runs, in lava 3 ticks in two. Its time
 * at a lava edge over the whole watch, whatever the task, is logged and not asserted: once no close or fight is asked,
 * the trip's next steps (the walk along the fortress, a way made onto it, the hall's bricks being a fortress to it) are
 * F-25c6n1's, and lingered at the rim in some runs: 3 of 10, and 2 and 1 of 10 with #560 in and out (not #560's). GROUND, the control: the floor all bricks; within {@value #BOUND} ticks a fight asked with the blaze within the
 * fight's reach, and the blaze hurt.
 */
public final class NativeBlazeLavaRimGameTests implements FabricGameTest {
    static final int OFF = 28, POOL = 13, WATCH = 2400, EDGE_RUN = 100, BOUND = 1000, FLOOR = 34, HALL_Y = 80, ROOF = 9;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeLavaRim", tickLimit = 3600)
    public void aBlazeOverOpenLavaWithNoGroundNearItIsNotFoughtFromTheRim(TestContext context) {
        run(context, true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeLavaRimGround", tickLimit = 3600)
    public void aBlazeOverGroundIsClosedOnAndFoughtAsBefore(TestContext context) {
        run(context, false);
    }

    private static void run(TestContext context, boolean lava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1}, fought = {-1};
        // At a lava edge: in a row while its task is the close or the fight; over the whole watch; the longest of each.
        int[] edgeRun = {0}, edgeTicks = {0}, longest = {0}, wholeRun = {0}, wholeLongest = {0};
        BlockPos[] hall = new BlockPos[1];
        // The first breach, kept: a failed assertion in a step is tried again the next tick, so a breach that passes is not lost.
        String[] breach = {null};
        boolean[] stopped = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Blazer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    BlockPos feet = new BlockPos(player.getBlockX(), HALL_Y, player.getBlockZ());
                    hall[0] = feet;
                    for (int x = -FLOOR - 1; x <= FLOOR + 1; x++) for (int z = -FLOOR - 1; z <= FLOOR + 1; z++) for (int y = -2; y <= ROOF; y++) {
                        var at = feet.add(x, y, z);
                        var state = nether.getBlockState(at);
                        if (state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.OBSIDIAN)) continue;
                        boolean pool = lava && y == -1 && Math.hypot(x - OFF, z) <= POOL && Math.abs(x) <= FLOOR && Math.abs(z) <= FLOOR;
                        boolean shell = y <= -1 || y == ROOF || Math.abs(x) == FLOOR + 1 || Math.abs(z) == FLOOR + 1;
                        nether.setBlockState(at, (pool ? Blocks.LAVA : shell ? Blocks.NETHER_BRICKS : Blocks.AIR).getDefaultState());
                    }
                    // Only this case's blaze in it: a case that failed leaves its own, and the two cases' halls overlap.
                    nether.getEntitiesByClass(BlazeEntity.class, new net.minecraft.util.math.Box(feet).expand(FLOOR + 8, ROOF + 8, FLOOR + 8), e -> true)
                            .forEach(BlazeEntity::discard);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(feet.getX() + 0.5 + OFF, feet.getY() + 3, feet.getZ() + 0.5, 0, 0);
                    mob.setAiDisabled(true);
                    mob.setNoGravity(true);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    blaze[0] = mob;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var mob = blaze[0];
                    long since = context.getTick() - set[0];
                    // Once a breach has stopped its runtime, the step is tried again with no players listed.
                    if (stopped[0]) {
                        context.assertTrue(false, String.valueOf(breach[0]));
                        return;
                    }
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    double distance = Math.sqrt(player.squaredDistanceTo(mob));
                    String at = player.getBlockPos().subtract(hall[0]).toShortString();
                    if (lava) {
                        if (breach[0] == null && (!player.isAlive() || player.isInLava()))
                            breach[0] = "Never in lava: " + since + " ticks in, at " + at + " from the hall's middle; " + progress;
                        boolean edge = false;
                        BlockPos below = player.getBlockPos().down();
                        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                            if (player.getServerWorld().getFluidState(below.add(dx, 0, dz)).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) edge = true;
                        boolean ours = progress.endsWith("Close on the blaze") || progress.endsWith("Fight blaze");
                        edgeRun[0] = edge && ours ? edgeRun[0] + 1 : 0;
                        longest[0] = Math.max(longest[0], edgeRun[0]);
                        if (edge) edgeTicks[0]++;
                        wholeRun[0] = edge ? wholeRun[0] + 1 : 0;
                        wholeLongest[0] = Math.max(wholeLongest[0], wholeRun[0]);
                        if (breach[0] == null && edgeRun[0] > EDGE_RUN)
                            breach[0] = "No more than " + EDGE_RUN + " ticks in a row at a lava edge closing on or fighting the blaze: " + edgeRun[0] + " at " + at
                                    + " from the hall's middle, " + since + " ticks in, " + String.format("%.1f", distance) + " blocks from the blaze; " + progress;
                        if (since < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + since);
                        KindredMod.LOGGER.info("Blaze-lava-rim fixture (lava): {} ticks; at a lava edge over the whole watch {} ticks, longest run {}; closing on or fighting the blaze, longest run {}; left at {} from the hall's middle, {} blocks from the blaze; {}",
                                since, edgeTicks[0], wholeLongest[0], longest[0], at, String.format("%.1f", distance), progress);
                        if (breach[0] != null) {
                            stopped[0] = true;
                            f.runtime.stop();
                        }
                        context.assertTrue(breach[0] == null, String.valueOf(breach[0]));
                    } else {
                        if (fought[0] < 0 && progress.endsWith("Fight blaze") && distance <= NativeFightAction.REACH + 1) fought[0] = since;
                        if (fought[0] < 0 || mob.getHealth() >= mob.getMaxHealth()) {
                            context.assertTrue(since <= BOUND, "A fight asked within reach and the blaze hurt within " + BOUND + " ticks: asked at "
                                    + fought[0] + "; " + progress + " at " + String.format("%.1f", distance) + " blocks, its health " + mob.getHealth());
                            throw new net.minecraft.test.GameTestException("Not yet: " + progress);
                        }
                        KindredMod.LOGGER.info("Blaze-lava-rim fixture (ground): a fight asked within reach {} ticks in, the blaze hurt by {}", fought[0], since);
                    }
                    if (mob.isAlive()) mob.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
