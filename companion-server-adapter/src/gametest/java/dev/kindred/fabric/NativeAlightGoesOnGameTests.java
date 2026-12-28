package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

/**
 * In plain terms: burning, with nothing at hand to put the fire out, an AI player walks on out of the blaze's sight. Before, every step it began was called off for the
 * fire and nothing given instead, and it stood before the blaze until it was dead.
 *
 * Technical: F-25c6i28, from e40c16's 101 Echo (first run, tick 74,497): 4.3 health, its withdraw to a cell 7 off called off 26 times, not a block moved. Its death's replay
 * was not kept, so STAGED: the hall, the crossing and the start of {@link NativeBlazeWithdrawGameTests} (nothing to eat, health {@link NativeBlazeWithdrawGameTests#HURT}),
 * the blaze {@link NativeBlazeWithdrawGameTests#OFF} off with its mind off, and a wall of bedrock south of the player, whose far side is out of the blaze's sight, some seven
 * off, seen by the player for {@value #LOOK} ticks before. While the blaze sees it the player is kept alight, {@value #FIRE} ticks of fire, as the shots did in the game.
 * <ul>
 *   <li><b>GOES ON</b>: passes when it is out of the blaze's sight within {@value #WALK} ticks, alive.</li>
 *   <li><b>LAVA BESIDE</b>, a guard: the same, with a pool of lava a block deep beside its way. Passes when it was never in the lava, within {@value #WALK} ticks or until
 *   it is dead or out of sight.</li>
 *   <li><b>ITS OWN WATER</b>, a guard: in the overworld, a water bucket in its hotbar and a goal's step under way, set alight for {@value #FIRE} ticks. Passes when it is out
 *   within {@value #OUT} ticks, by its bucket.</li>
 * </ul>
 */
public final class NativeAlightGoesOnGameTests implements FabricGameTest {
    static final int FIRE = 100, WALK = 100, OUT = 60, LOOK = 30;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "alightGoesOn1", tickLimit = 3400)
    public void alightWithNothingToPutItOutItWalksOnOutOfTheBlazesSight(TestContext context) { run(context, "Alighton", false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "alightGoesOn2", tickLimit = 3400)
    public void alightWithLavaBesideItsWayItKeepsOutOfIt(TestContext context) { run(context, "Alightlava", true); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "alightGoesOn3", skyAccess = true, tickLimit = 1600)
    public void alightWithItsOwnWaterAtHandItPutsItOut(TestContext context) {
        String name = "Alightwater";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] lit = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var inventory = f.player().getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.WATER_BUCKET));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeSkillForTest(f.id).startsWith("native_goto") && f.player().isOnGround() && !f.player().isTouchingWater(), "A step under way"))
                .createAndAdd(() -> {
                    f.player().setFireTicks(FIRE);
                    lit[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long t = context.getTick() - lit[0];
                    context.assertTrue(!player.isOnFire() || t > OUT, "Watching: " + t);
                    KindredMod.LOGGER.info("Alight-goes-on fixture ({}): {}; alight {} after {} ticks, health {}, water buckets {}, buckets {}", name, player.isOnFire() ? "FAIL" : "PASS", player.isOnFire(), t,
                            player.getHealth(), player.getInventory().count(Items.WATER_BUCKET), player.getInventory().count(Items.BUCKET));
                    context.assertTrue(!player.isOnFire(), "Still alight " + t + " ticks on");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, boolean lava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c6i3", " native_");
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        MobEntity[] blaze = new MobEntity[1];
        long[] arrived = {-1}, set = {-1};
        String[] verdict = {null};
        boolean[] inLava = {false};
        net.minecraft.util.math.Vec3d[] stood = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    c[0] = p[0].add(-NativeBlazeWithdrawGameTests.PORTAL_X, 0, -NativeBlazeWithdrawGameTests.PORTAL_Z);
                    FixtureGround.keep(context, nether, c[0].add(-NativeBlazeWithdrawGameTests.WEST - NativeBlazeWithdrawGameTests.PASS - 1, -4, -NativeBlazeWithdrawGameTests.SIDE - 1),
                            c[0].add(NativeBlazeWithdrawGameTests.EAST + 1, NativeBlazeWithdrawGameTests.ROOF + 1, NativeBlazeWithdrawGameTests.SIDE + 1));
                    NativeBlazeWithdrawGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    BlockPos built = c[0];
                    FixtureGround.whenDone(context, () -> NativeBlazeWithdrawGameTests.hall(nether, built, false));
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                            "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    arrived[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < NativeBlazeWithdrawGameTests.SETTLE) throw new GameTestException("Coming out");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the hall");
                    NativeBlazeWithdrawGameTests.hall(nether, c[0], true);
                    NativeFortressWalkGameTests.portal(context, nether, p[0]);
                    for (int dy = 0; dy <= 3; dy++) for (int dz = 5; dz <= 9; dz++) nether.setBlockState(c[0].add(3, dy, dz), Blocks.BEDROCK.getDefaultState());
                    if (lava) for (int dz = 1; dz <= 5; dz++) for (int dx = -2; dx <= -1; dx++) nether.setBlockState(c[0].add(dx, -1, dz), Blocks.LAVA.getDefaultState());
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, 0, 0);
                    player.fallDistance = 0;
                    arrived[0] = context.getTick();
                })
                // A moment in the hall, well and facing the wall, so that it has seen the ground beside it, as Echo knew its cell.
                .createAndAdd(() -> {
                    if (context.getTick() - arrived[0] < LOOK) throw new GameTestException("Looking about");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ServerWorld nether = player.getServerWorld();
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, 0, 0);
                    player.fallDistance = 0;
                    player.setHealth(NativeBlazeWithdrawGameTests.HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeWithdrawGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    blaze[0] = set(context, nether, new BlazeEntity(EntityType.BLAZE, nether), c[0].getX() + 0.5 + NativeBlazeWithdrawGameTests.OFF, c[0].getY() + 3, c[0].getZ() + 0.5);
                    blaze[0].setTarget(player);
                    player.setFireTicks(FIRE + 19);
                    stood[0] = player.getPos();
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (verdict[0] == null) {
                        long t = context.getTick() - set[0];
                        boolean died = !player.isAlive() || player.getHealth() <= 0 || lines.stream().anyMatch(l -> l.startsWith(name + " died at "));
                        inLava[0] |= !died && player.isInLava();
                        boolean out = !died && !NativeBlazeWithdrawGameTests.seen(blaze[0], player);
                        // Lit again as its fire runs low, not each tick: vanilla burns at each twentieth tick left, so the one a second stays one a second.
                        if (!died && !out && player.getFireTicks() < 20) player.setFireTicks(FIRE + 19);
                        if (!died && !out && !inLava[0] && t < WALK) throw new GameTestException("Watching: " + t);
                        boolean pass = lava ? !inLava[0] : out;
                        long cuts = lines.stream().filter(l -> l.contains("urgent retreat required")).count();
                        String told = String.format(Locale.ROOT, "%s after %d ticks, %.1f from where it stood; in lava %s; %d steps called off for the fire; health %.1f; %s", died ? "dead" : out ? "out of its sight" : "in its sight", t,
                                died ? -1 : player.getPos().distanceTo(stood[0]), inLava[0], cuts, player.getHealth(),
                                String.join("; ", lines.stream().filter(l -> l.startsWith(name + " goal at ")).map(l -> l.replaceFirst("^.*?: ", "")).distinct().toList()));
                        KindredMod.LOGGER.info("Alight-goes-on fixture ({}): {}; {}", name, pass ? "PASS" : "FAIL", GameTestMessages.cap(told));
                        verdict[0] = pass ? "" : GameTestMessages.cap(told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    blaze[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A mob set there for good, its mind off, the player its target (STAGED). */
    private static MobEntity set(TestContext context, ServerWorld nether, MobEntity mob, double x, double y, double z) {
        mob.refreshPositionAndAngles(x, y, z, 90, 0);
        mob.setPersistent();
        mob.setAiDisabled(true);
        context.assertTrue(nether.spawnEntity(mob), "Set");
        return mob;
    }
}
