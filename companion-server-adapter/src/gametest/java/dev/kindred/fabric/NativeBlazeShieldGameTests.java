package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player in the Nether with a shield, closing on a blaze that shoots at it, raises the shield
 * against the fireballs as a player does, and comes through the fight.
 *
 * Technical, STAGED (F-25c6m4): {@link NativeBlazeReachGameTests}'s closed hall at Y {@value #HALL_Y}, the player set in
 * its middle, stocked for the Nether ({@link NativeStrongholdGameTests#stockedForTheNether}) with a shield in its off
 * hand; a blaze {@value #OFF} off and three up over open lava within {@value #POOL} of its column, its AI on (it moves
 * and shoots). Watched {@value #WATCH} ticks. Asserted, the fight's health (the bar registered in F-25c6m4's evidence
 * before its runs): over the ticks while a fight is its task (the panel's goal progress ending "Fight blaze", the label
 * of the task last given out), no death and less than {@value #FIGHT_HURT} health lost (each such tick's fall in health
 * summed; healing not netted). Logged, not asserted: deaths and health lost over the whole watch, and the ticks its
 * shield was up. In F-25c6m2's side probe, unshielded, the blaze's fire and fireballs killed it in 5 of 5 runs on #567's
 * close; the fight raised a shield against a shooter only for one drawing a bow ({@code RangedAttackMob}), never
 * against a blaze.
 */
public final class NativeBlazeShieldGameTests implements FabricGameTest {
    static final int OFF = 28, POOL = 13, WATCH = 2400, FIGHT_HURT = 6, FLOOR = 34, HALL_Y = 80, ROOF = 9;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeShield", tickLimit = 3600)
    public void closingOnABlazeThatShootsItRaisesItsShieldAndComesThrough(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlazeEntity[] blaze = new BlazeEntity[1];
        long[] set = {-1};
        // Over the whole watch, and over the ticks while a fight is its task.
        float[] lost = {0}, fightLost = {0}, last = {-1};
        int[] deaths = {0}, fightDeaths = {0}, raised = {0}, fightTicks = {0};
        boolean[] wasAlive = {true}, stopped = {false};
        String[] breach = {null};
        BlockPos[] hall = new BlockPos[1];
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
                    player.getInventory().offHand.set(0, new ItemStack(Items.SHIELD));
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
                        boolean pool = y == -1 && Math.hypot(x - OFF, z) <= POOL && Math.abs(x) <= FLOOR && Math.abs(z) <= FLOOR;
                        boolean shell = y <= -1 || y == ROOF || Math.abs(x) == FLOOR + 1 || Math.abs(z) == FLOOR + 1;
                        nether.setBlockState(at, (pool ? Blocks.LAVA : shell ? Blocks.NETHER_BRICKS : Blocks.AIR).getDefaultState());
                    }
                    nether.getEntitiesByClass(BlazeEntity.class, new net.minecraft.util.math.Box(feet).expand(FLOOR + 8, ROOF + 8, FLOOR + 8), e -> true)
                            .forEach(BlazeEntity::discard);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.setHealth(player.getMaxHealth());
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, player.getYaw(), 0);
                    var mob = new BlazeEntity(EntityType.BLAZE, nether);
                    mob.refreshPositionAndAngles(feet.getX() + 0.5 + OFF, feet.getY() + 3, feet.getZ() + 0.5, 0, 0);
                    mob.setPersistent();
                    context.assertTrue(nether.spawnEntity(mob), "Blaze set");
                    blaze[0] = mob;
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (stopped[0]) {
                        context.assertTrue(false, String.valueOf(breach[0]));
                        return;
                    }
                    var player = f.player();
                    var mob = blaze[0];
                    long since = context.getTick() - set[0];
                    var bots = f.runtime.panelBots(Actor.console());
                    boolean fighting = !bots.isEmpty() && bots.getFirst().goalProgress().endsWith("Fight blaze");
                    if (fighting) fightTicks[0]++;
                    float health = player.isAlive() ? player.getHealth() : 0;
                    if (last[0] >= 0 && health < last[0]) {
                        lost[0] += last[0] - health;
                        if (fighting) fightLost[0] += last[0] - health;
                    }
                    last[0] = health;
                    if (wasAlive[0] && !player.isAlive()) {
                        deaths[0]++;
                        if (fighting) fightDeaths[0]++;
                    }
                    wasAlive[0] = player.isAlive();
                    if (player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD)) raised[0]++;
                    if (breach[0] == null && fightDeaths[0] > 0) breach[0] = "No death in a fight: died fighting " + since + " ticks in";
                    if (breach[0] == null && fightLost[0] >= FIGHT_HURT)
                        breach[0] = "Less than " + FIGHT_HURT + " health lost in a fight: " + fightLost[0] + " by " + since + " ticks in";
                    if (since < WATCH && player.isAlive()) throw new net.minecraft.test.GameTestException("Watching: " + since);
                    KindredMod.LOGGER.info("Blaze-shield fixture: {} ticks; in a fight {} ticks, deaths {}, health lost {}; over the whole watch deaths {}, health lost {}; shield up {} ticks; the blaze's health {}; {}",
                            since, fightTicks[0], fightDeaths[0], fightLost[0], deaths[0], lost[0], raised[0], mob.getHealth(), breach[0] == null ? "held" : breach[0]);
                    if (mob.isAlive()) mob.discard();
                    stopped[0] = true;
                    f.runtime.stop();
                    context.assertTrue(breach[0] == null, String.valueOf(breach[0]));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
