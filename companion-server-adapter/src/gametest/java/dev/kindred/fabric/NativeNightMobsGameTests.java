package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** F-25c6k16a, reported only (throwaway branch): the night climb with a zombie and a skeleton by the way out. Asserts nothing. */
public final class NativeNightMobsGameTests implements FabricGameTest {
    static final int NIGHT_TICKS = 1_800, AFTER_DAY = 3_000;
    private static final long NIGHT = 18_000, DAY = 1_000;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "nightMobs", tickLimit = NIGHT_TICKS + AFTER_DAY + 500)
    public void withAZombieAndASkeletonByTheWayOutReported(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, NIGHT_TICKS + AFTER_DAY + 490);
        List<BlockPos> whole = NativeWayBackGameTests.cells(NativeWayBackGameTests.DEEP, context.getAbsolutePos(new BlockPos(12, 4, 20)));
        List<BlockPos> way = whole.subList(150, whole.size());
        BlockPos start = way.getFirst(), daylight = way.getLast();
        long[] began = {-1};
        int[] opened = {-1}, daySky = {0}, hits = {0};
        float[] near = {-1}, atSky = {-1}, lowest = {20}, before = {20};
        String[] last = {""};
        boolean[] done = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Nightmob"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    NativeWayBackGameTests.ground(context, whole, NativeWayBackGameTests.Kind.OPEN);
                    context.getWorld().setTimeOfDay(NIGHT);
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - began[0] >= 60, "The light settling"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 32));
                    player.getInventory().setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    f.runtime.campaignForTest(f.id).wayInForTest(start, way.reversed());
                    // On the surface, on the side away from the stair's own opening.
                    BlockPos prior = way.get(way.size() - 2);
                    int dx = daylight.getX() - prior.getX(), dz = daylight.getZ() - prior.getZ();
                    var world = context.getWorld();
                    var zombie = net.minecraft.entity.EntityType.ZOMBIE.create(world);
                    var skeleton = net.minecraft.entity.EntityType.SKELETON.create(world);
                    int[] off = {4, 6};
                    int n = 0;
                    for (net.minecraft.entity.mob.MobEntity mob : List.of(zombie, skeleton)) {
                        BlockPos at = daylight.add(-dz * off[n], 0, dx * off[n]);
                        mob.refreshPositionAndAngles(at.getX() + 0.5, daylight.getY(), at.getZ() + 0.5, 0, 0);
                        if (mob == skeleton) mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                        mob.setPersistent();
                        world.spawnEntity(mob);
                        n++;
                    }
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    if (done[0]) return;
                    int on = (int) (context.getTick() - began[0]);
                    boolean night = on <= NIGHT_TICKS;
                    context.getWorld().setTimeOfDay(night ? NIGHT : DAY);
                    var player = f.player();
                    var bots = f.runtime.panelBots(Actor.console());
                    if (!bots.isEmpty()) last[0] = bots.getFirst().goalProgress();
                    boolean dead = player == null || !player.isAlive();
                    if (!dead) {
                        BlockPos feet = player.getBlockPos();
                        float health = player.getHealth();
                        boolean close = daylight.getY() - feet.getY() <= 8, open = context.getWorld().isSkyVisible(feet.up());
                        if (close && near[0] < 0) near[0] = health;
                        if (close && health < before[0]) hits[0]++;
                        before[0] = health;
                        lowest[0] = Math.min(lowest[0], health);
                        if (open && feet.getY() >= daylight.getY() - 1 && opened[0] < 0) {
                            opened[0] = on;
                            atSky[0] = health;
                        }
                        daySky[0] = open && !night ? daySky[0] + 1 : 0;
                    }
                    context.assertTrue(dead || daySky[0] >= 100 || on >= NIGHT_TICKS + AFTER_DAY, "Going on");
                    done[0] = true;
                    var by = dead && player != null ? player.getRecentDamageSource() : null;
                    KindredMod.LOGGER.info("Night mobs report: {\"dead\": {}, \"by\": \"{}\", \"end\": {}, \"sky\": {}, \"near\": {}, \"atSky\": {}, \"lowest\": {}, \"hits\": {}, \"below\": {}, \"last\": \"{}\"}",
                            dead, by == null ? "-" : by.getName(), on, opened[0], near[0], atSky[0], dead ? 0 : lowest[0], hits[0],
                            player == null ? "null" : daylight.getY() - player.getBlockY(), last[0]);
                })
                .createAndAdd(() -> {
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
