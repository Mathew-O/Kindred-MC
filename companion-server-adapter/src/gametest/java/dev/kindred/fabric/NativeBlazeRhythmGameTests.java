package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: a healthy AI player with a shield fights a blaze. It has the shield up for the blaze's shots, swings while the blaze is dark, and kills it for
 * little health.
 *
 * Technical: F-25c6i15. STAGED: a closed hall of nether bricks where the player comes through on its End goal, {@value #FLOOR} out each way, the player healthy and
 * fed, stocked as {@link NativeStrongholdGameTests} has it with a new shield in its off hand; the blaze three up, its AI on and set on the player.
 * <ul>
 *   <li><b>NEAR</b>: the blaze {@value #TEN} off. <b>FAR</b>: {@value #TWENTY_EIGHT} off.</li>
 *   <li><b>TWO</b>, a guard: two blazes {@value #TEN} off, one on either side. Nothing of the change acts.</li>
 * </ul>
 * NEAR and FAR pass when the blaze is dead within {@value #KILLED_IN} ticks and the player alive, TWO when the player is alive as both are dead or the time is up. Each
 * tells the health lost, the ticks and the blazes killed: the bars are on their means.
 */
public final class NativeBlazeRhythmGameTests implements FabricGameTest {
    static final int FLOOR = 24, TEN = 10, TWENTY_EIGHT = 28, KILLED_IN = 900;

    enum Case { NEAR, FAR, TWO }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmNear", tickLimit = 3000)
    public void aBlazeTenOffIsKilledBetweenItsShots(TestContext context) { run(context, "Rhythmic", Case.NEAR); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmFar", tickLimit = 3000)
    public void aBlazeTwentyEightOffIsKilledBetweenItsShots(TestContext context) { run(context, "Rhythmfar", Case.FAR); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmTwo", tickLimit = 3000)
    public void twoBlazesAreFoughtAsBefore(TestContext context) { run(context, "Rhythmtwo", Case.TWO); }

    private static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlazeEntity[] blaze = {null, null};
        long[] set = {-1};
        int[] guarded = {0}, first = {-1};
        float[] was = {20}, lost = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    BlockPos feet = NetherHall.build(context, player, FLOOR, 9, 2, Blocks.NETHER_BRICKS.getDefaultState(), null, false);
                    // Twenty-eight off, from one end of the hall toward the other.
                    if (kind == Case.FAR) player.refreshPositionAndAngles(feet.getX() + 0.5 - TWENTY_EIGHT / 2, feet.getY(), feet.getZ() + 0.5, -90, 0);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    blaze[0] = put(context, nether, player, feet.getX() + 0.5 + (kind == Case.FAR ? TWENTY_EIGHT / 2 : TEN), feet);
                    if (kind == Case.TWO) blaze[1] = put(context, nether, player, feet.getX() + 0.5 - TEN, feet);
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        var player = f.player();
                        long t = context.getTick() - set[0];
                        boolean died = player.isDead() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        float health = died ? 0 : player.getHealth();
                        if (health < was[0]) lost[0] += was[0] - health;
                        was[0] = health;
                        if (player.isBlocking()) guarded[0]++;
                        int dead = (blaze[0].isAlive() ? 0 : 1) + (blaze[1] == null || blaze[1].isAlive() ? 0 : 1);
                        if (dead > 0 && first[0] < 0) first[0] = (int) t;
                        boolean all = dead == (blaze[1] == null ? 1 : 2);
                        if (!died && !all && t < KILLED_IN) throw new GameTestException("Watching: " + t);
                        String end = died ? "Died" : all || kind == Case.TWO ? "" : "The blaze alive";
                        String told = String.format(Locale.ROOT, "%d ticks; killed %d; health lost %.1f; shield up %d ticks; fights %d; waited out %d", t, dead, lost[0], guarded[0],
                                lines.stream().filter(l -> l.startsWith(name + " fight starts with ")).count(), lines.stream().filter(l -> l.contains(" waits out the blaze's shots")).count());
                        KindredMod.LOGGER.info("Blaze-rhythm fixture ({}): {}; {}", name, end.isEmpty() ? "PASS" : "FAIL " + end, told);
                        verdict[0] = end.isEmpty() ? "" : GameTestMessages.cap(end + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    for (var each : blaze) if (each != null && each.isAlive()) each.discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static BlazeEntity put(TestContext context, ServerWorld nether, ServerPlayerEntity player, double x, BlockPos feet) {
        var mob = new BlazeEntity(EntityType.BLAZE, nether);
        mob.refreshPositionAndAngles(x, feet.getY() + 3, feet.getZ() + 0.5, x > player.getX() ? 90 : -90, 0);
        mob.setPersistent();
        context.assertTrue(nether.spawnEntity(mob), "The blaze set");
        mob.setTarget(player);
        return mob;
    }
}
