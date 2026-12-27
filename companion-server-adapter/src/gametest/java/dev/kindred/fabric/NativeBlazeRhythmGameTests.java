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
 *   <li><b>TWO</b>: two blazes {@value #TEN} off, one on either side. Up to F-25c6i23 a guard in which the shield stayed down, and 4 of 40 died; since then the
 *       shield is up for both, turned to the one that shoots next.</li>
 *   <li><b>THREE</b>, in {@link NativeThreeBlazesGameTests}: a third {@value #TEN} off to the side.</li>
 *   <li><b>NO SHIELD</b>, a guard: as NEAR with nothing in its off hand. Nothing of the change acts, and it says so if it does.</li>
 *   <li><b>BEHIND A WALL</b>: as NEAR; once the blaze has burned {@value #WALL_AT} ticks in the player's sight, a wall seven wide and six high goes up halfway between them, and stays. A blaze does not shoot at what it can't see: the player is to close in, not to stand behind its shield.</li>
 * </ul>
 * NEAR and FAR pass when the blaze is dead within {@value #KILLED_IN} ticks and the player alive, TWO and THREE when the player is alive as all are dead or the time is up. Each
 * tells the health lost, the ticks and the blazes killed: the bars are on their means.
 */
public final class NativeBlazeRhythmGameTests implements FabricGameTest {
    static final int FLOOR = 24, TEN = 10, TWENTY_EIGHT = 28, KILLED_IN = 900, WALL_AT = 20;

    enum Case { NEAR, FAR, TWO, THREE, BARE, WALL }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmNear", tickLimit = 3000)
    public void aBlazeTenOffIsKilledBetweenItsShots(TestContext context) { run(context, "Rhythmic", Case.NEAR); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmFar", tickLimit = 3000)
    public void aBlazeTwentyEightOffIsKilledBetweenItsShots(TestContext context) { run(context, "Rhythmfar", Case.FAR); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmTwo", tickLimit = 3000)
    public void twoBlazesAreFoughtAsBefore(TestContext context) { run(context, "Rhythmtwo", Case.TWO); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmBare", tickLimit = 3000)
    public void withNoShieldABlazeIsFoughtAsBefore(TestContext context) { run(context, "Rhythmbare", Case.BARE); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeRhythmWall", tickLimit = 3000)
    public void aBlazeBehindAWallAsItLightsUpIsClosedOn(TestContext context) { run(context, "Rhythmwall", Case.WALL); }

    static void run(TestContext context, String name, Case kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name);
        BlazeEntity[] blaze = {null, null, null};
        long[] set = {-1};
        int[] guarded = {0}, both = {0}, hits = {0}, behind = {0}, waits = {0};
        float[] was = {20}, lost = {0};
        String[] verdict = {null};
        int[] burnt = {0}, apart = {0};
        int[] since = {0, 0, 0, 0}; // From the wall on: fighting with the blaze in sight, and out of it; not fighting, in sight and out of it.
        BlockPos[] stoodAt = {null};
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
                    player.equipStack(EquipmentSlot.OFFHAND, kind == Case.BARE ? ItemStack.EMPTY : new ItemStack(Items.SHIELD));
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
                    if (kind == Case.TWO || kind == Case.THREE) blaze[1] = put(context, nether, player, feet.getX() + 0.5 - TEN, feet);
                    if (kind == Case.THREE) blaze[2] = put(context, nether, player, feet.getX() + 0.5, feet.add(0, 0, TEN));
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
                        if (kind == Case.WALL && !died && blaze[0].isAlive()) {
                            burnt[0] += burnt[0] >= WALL_AT || blaze[0].isOnFire() && player.canSee(blaze[0]) ? 1 : 0;
                            if (burnt[0] == WALL_AT) {
                                var way = blaze[0].getPos().subtract(player.getPos()).multiply(1, 0, 1).normalize();
                                stoodAt[0] = player.getBlockPos();
                                var middle = player.getPos().add(blaze[0].getPos().subtract(player.getPos()).multiply(0.5, 0, 0.5));
                                for (int side = -3; side <= 3; side++) for (int up = 0; up < 6; up++) {
                                    var at = BlockPos.ofFloored(middle.x - way.z * side, player.getY() + up, middle.z + way.x * side);
                                    if (player.getServerWorld().isAir(at)) player.getServerWorld().setBlockState(at, Blocks.NETHER_BRICKS.getDefaultState());
                                }
                            }
                            if (player.isBlocking() && !player.canSee(blaze[0])) apart[0]++;
                            if (stoodAt[0] != null) since[(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().endsWith("Fight blaze") ? 0 : 2) + (player.canSee(blaze[0]) ? 0 : 1)]++;
                        }
                        int many = (int) java.util.Arrays.stream(blaze).filter(java.util.Objects::nonNull).count();
                        int dead = (int) java.util.Arrays.stream(blaze).filter(each -> each != null && !each.isAlive()).count();
                        // With all of several alive: the ticks its shield was up, and the hits that came past it.
                        if (many > 1 && dead == 0 && player.isBlocking()) both[0]++;
                        if (player.hurtTime > 0 && player.hurtTime == player.maxHurtTime && player.getRecentDamageSource() != null && player.getRecentDamageSource().getSource() instanceof net.minecraft.entity.projectile.SmallFireballEntity) {
                            hits[0]++;
                            if (player.isBlocking()) behind[0]++;
                        }
                        waits[0] = (int) lines.stream().filter(l -> l.startsWith(name + " fight waits out ")).count();
                        boolean all = dead == many;
                        if (!died && !all && t < KILLED_IN) throw new GameTestException("Watching: " + t);
                        String end = died ? "Died" : kind == Case.BARE && waits[0] > 0 ? "It waited with no shield" : all || many > 1 ? "" : "The blaze alive";
                        String told = String.format(Locale.ROOT, "%d ticks; killed %d; health lost %.1f; shield up %d ticks; fights %d; waited out %d; shots that hit %d, %d with the shield up; shield up with all alive %d ticks; out of its sight %d; lost sight %d", t, dead, lost[0], guarded[0],
                                lines.stream().filter(l -> l.startsWith(name + " fight starts with ")).count(), waits[0], hits[0], behind[0], both[0], apart[0], lines.stream().filter(l -> l.startsWith(name + " fight ends BLOCKED (Lost sight")).count());
                        // Told, not judged: where a blaze not killed is in the end, and what the player did from the wall on.
                        if (kind == Case.WALL && stoodAt[0] != null) told += String.format(Locale.ROOT, "; from the wall on fighting %d ticks with it in sight and %d without, else %d and %d; in the end the player %.1f from where it stood, the blaze %s",
                                since[0], since[1], since[2], since[3], Math.sqrt(player.getBlockPos().getSquaredDistance(stoodAt[0])), !blaze[0].isAlive() ? "dead" : String.format(Locale.ROOT, "%.1f off, %.1f up, %.1f from there, in sight %s",
                                        player.distanceTo(blaze[0]), blaze[0].getY() - player.getY(), Math.sqrt(blaze[0].getBlockPos().getSquaredDistance(stoodAt[0])), player.canSee(blaze[0])));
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
