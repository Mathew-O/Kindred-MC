package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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
 * In plain terms: hurt, and healed a little since, an AI player walks on out of a blaze's sight. Before, it stopped each tick to fight a blaze it had
 * already decided not to fight, and stood in its fire.
 *
 * Technical: F-25c6i27. STAGED: the hall, the crossing and the start of {@link NativeBlazeWithdrawGameTests} (nothing to eat, food
 * {@link NativeBlazeWithdrawGameTests#FOOD}), the blaze {@link NativeBlazeWithdrawGameTests#OFF} off with its mind off and the player for its target, so that it
 * shoots nobody. The player is hurt to {@link NativeBlazeWithdrawGameTests#HURT}; once its hurt spell has begun its health is set to {@value #HEALED}.
 * <ul>
 *   <li><b>GOES ON</b>: passes when it is out of the blaze's sight within {@value #WALK} ticks of that.</li>
 *   <li><b>ANOTHER TOO</b>, a guard: a wither skeleton in its sight as well, as far off to the side, its mind off and the player for its target. Passes when a step
 *   is stopped to fight back within {@value #STOP} ticks, as before.</li>
 * </ul>
 */
public final class NativeBlazeGoesOnGameTests implements FabricGameTest {
    static final float HEALED = 6.7f;
    static final int WALK = 160, STOP = 60;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeGoesOn1", tickLimit = 3400)
    public void healedToSixInItsHurtSpellItWalksOnOutOfTheBlazesSight(TestContext context) { run(context, "Goeson", false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "blazeGoesOn2", tickLimit = 3400)
    public void anotherMobAfterItStillStopsTheStepToFightBack(TestContext context) { run(context, "Goesboth", true); }

    private static void run(TestContext context, String name, boolean another) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = NativeBlazeHurtGameTests.watch(context, name, "F-25c6i3", " native_");
        BlockPos[] p = new BlockPos[1], c = new BlockPos[1];
        MobEntity[] mobs = new MobEntity[2];
        long[] arrived = {-1}, set = {-1}, healed = {-1};
        String[] verdict = {null};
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
                    player.refreshPositionAndAngles(c[0].getX() + 0.5, c[0].getY(), c[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    player.setHealth(NativeBlazeWithdrawGameTests.HURT);
                    player.getHungerManager().setFoodLevel(NativeBlazeWithdrawGameTests.FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    var inventory = player.getInventory();
                    for (int i = 0; i < inventory.size(); i++) if (inventory.getStack(i).contains(net.minecraft.component.DataComponentTypes.FOOD)) inventory.setStack(i, ItemStack.EMPTY);
                    mobs[0] = set(context, nether, new BlazeEntity(EntityType.BLAZE, nether), c[0].getX() + 0.5 + NativeBlazeWithdrawGameTests.OFF, c[0].getY() + 3, c[0].getZ() + 0.5);
                    lines.clear();
                    set[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (verdict[0] == null) {
                        if (healed[0] < 0) {
                            context.assertTrue(lines.stream().anyMatch(l -> l.contains(name + " badly hurt")), "Its hurt spell not begun, " + (context.getTick() - set[0]) + " ticks in");
                            player.setHealth(HEALED);
                            if (another) mobs[1] = set(context, player.getServerWorld(), EntityType.WITHER_SKELETON.create(player.getServerWorld()), player.getX() + 4, c[0].getY(), c[0].getZ() + 0.5 + 8);
                            for (var mob : mobs) if (mob != null) mob.setTarget(player);
                            healed[0] = context.getTick();
                            lines.clear();
                            throw new GameTestException("Healed");
                        }
                        long t = context.getTick() - healed[0];
                        boolean out = !NativeBlazeWithdrawGameTests.seen(mobs[0], player);
                        long stops = lines.stream().filter(l -> l.contains(PortalRunCampaign.FIGHT_BACK_FIRST)).count();
                        boolean done = another ? stops > 0 : out;
                        if (!done && t < (another ? STOP : WALK)) throw new GameTestException("Watching: " + t);
                        String told = String.format(Locale.ROOT, "%s its sight %d ticks after it was healed to %.1f; %d steps stopped to fight back; %.1f from the blaze; health %.1f; %s", out ? "out of" : "in", t, HEALED,
                                stops, player.distanceTo(mobs[0]), player.getHealth(), f.runtime.nativeSkillForTest(f.id));
                        KindredMod.LOGGER.info("Blaze-goes-on fixture ({}): {}; {}", name, done ? "PASS" : "FAIL", told);
                        verdict[0] = done ? "" : GameTestMessages.cap(told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    for (var mob : mobs) if (mob != null) mob.discard();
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
