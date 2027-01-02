package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

/**
 * In plain terms: an AI player with no goal that has just come back from a death, with nothing in its hands, doesn't stand
 * there and let one husk beat it to death. It may fight it, get away from it or keep it off; the case doesn't say which.
 *
 * Technical: F-25c4ik, after the first E-73 baseline, where 374 of 460 later deaths came within 600 ticks of the last, none with a
 * blow struck ({@code docs/evidence/respawn-deaths-0102.md}). STAGED: the player stands as a respawned one does (20 health,
 * 20 food, no items, no armour, no goal, resumed as an evaluation's operator resumes it) on level open stone by day on Easy, and
 * ONE husk with its own AI is set {@value #OFF} blocks north of it, its target set on the player once. It isn't killed and
 * respawned first: the world's spawn is another fixture's ground. Nothing else is steered.
 *
 * <p>Passes if the player is alive {@value #TICKS} ticks after the husk is set down. On main it fails: with no item there is no
 * strike to choose, and the step back is one block, to the first free side from the north, wherever the husk is.
 */
public final class NativeRespawnUnderAttackGameTests implements FabricGameTest {
    static final int TICKS = 900, OFF = 8;
    private static final int MID = 60, HALF = 40;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "respawnUnderAttack", tickLimit = TICKS + 600)
    public void withNothingInHandAndNoGoalItOutlivesOneHusk(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(Difficulty.EASY, true);
        ServerPlayerEntity[] body = {null};
        HuskEntity[] husk = {null};
        long[] begun = {-1}, joined = {-1};
        int[] struck = {0};
        double[] farthest = {0};
        float[] health = {20};
        String[] skill = {""};
        Map<String, Integer> skills = new TreeMap<>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context);
                    f.runtime.createNative(f.source, "Wokeagain");
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    BlockPos at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                    joined[0] = context.getTick();
                })
                // Past the ticks a joining player is spared.
                .createAndAdd(() -> context.assertTrue(context.getTick() - joined[0] >= 80 && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var player = body[0] = f.player();
                    context.getWorld().setTimeOfDay(3000);
                    player.getInventory().clear();
                    player.setHealth(player.getMaxHealth());
                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(5);
                    context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Resumed");
                    context.assertTrue(f.runtime.panelBots(Actor.console()).stream().allMatch(b -> b.goal() == SurvivalGoal.NONE), "No goal");
                    husk[0] = FixtureGround.hostile(context, EntityType.HUSK, new Vec3d(MID + 0.5, 2, MID + 0.5 - OFF));
                    husk[0].setBaby(false);
                    husk[0].setTarget(player);
                    begun[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = body[0];
                    long ticks = context.getTick() - begun[0];
                    if (!player.isDead() && !player.isRemoved()) {
                        String now = f.runtime.nativeTaskForTest(f.id)[1].equals("RUNNING") ? f.runtime.nativeSkillForTest(f.id) : "no step";
                        if (!now.equals(skill[0])) skills.merge(now, 1, Integer::sum);
                        skill[0] = now;
                        if (player.getHealth() < health[0]) struck[0]++;
                        health[0] = player.getHealth();
                        farthest[0] = Math.max(farthest[0], player.distanceTo(husk[0]));
                        context.assertTrue(ticks >= TICKS, "Watching: " + ticks);
                    }
                    String said = String.format(Locale.ROOT, "%s %d ticks after the husk was set down, struck %d times; the husk at %.1f of %.1f health, never more than %.1f blocks off; steps begun %s",
                            player.isDead() || player.isRemoved() ? "dead" : "alive", ticks, struck[0], husk[0].getHealth(), husk[0].getMaxHealth(), farthest[0], skills);
                    KindredMod.LOGGER.info("F-25c4ik scene: {}", said);
                    if (player.isDead() || player.isRemoved()) FixtureGround.failNow(context, "Killed by one husk: " + said);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Level stone {@value #HALF} blocks out each way from the middle, open to the sky: room to get away in. Put back as the test ends. */
    private static void ground(TestContext context) {
        BlockPos low = new BlockPos(MID - HALF, 1, MID - HALF), high = new BlockPos(MID + HALF, 6, MID + HALF);
        FixtureGround.keep(context, context.getAbsolutePos(low), context.getAbsolutePos(high));
        FixtureGround.simulated(context, context.getAbsolutePos(low), context.getAbsolutePos(high));
        for (BlockPos c : BlockPos.iterate(low, high)) context.setBlockState(c, c.getY() == 1 ? Blocks.STONE : Blocks.AIR);
    }
}
