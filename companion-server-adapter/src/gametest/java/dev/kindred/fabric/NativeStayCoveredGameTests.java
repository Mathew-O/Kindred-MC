package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: how a badly hurt player with its cover up against a skeleton fares over twenty seconds, alone with the skeleton and with a zombie
 * coming too. A measurement: it passes once it has been told, whatever became of the player.
 *
 * Technical: F-25c6i16, a trial of staying behind the block against backing off from behind it. STAGED: open stone ground 29 across, NORMAL, night held; a
 * player at health {@value #HURT}, food {@value #FOOD}, no armour, a stone sword, 32 cobblestone and {@value #BREAD} bread; a skeleton with a bow {@value #OFF} east,
 * set on it. Staytwo: also a zombie {@value #ZOMBIE_OFF} west, set on it. Watched {@value #WATCH} ticks. Counted: the arrows and the blows that struck it, its health at the end
 * (nought when dead), the bread eaten, the ticks the skeleton saw it, the ticks it was told to keep behind its cover. The bar is on the row's page.
 */
public final class NativeStayCoveredGameTests implements FabricGameTest {
    static final int HURT = 5, FOOD = 16, BREAD = 8, WATCH = 400;
    static final double OFF = 8.0, ZOMBIE_OFF = 12.0;
    private static final int MID = 30;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "stayCoveredOne", tickLimit = 900)
    public void badlyHurtBehindItsCoverFromASkeleton(TestContext context) { run(context, "Stayone", false); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "stayCoveredTwo", tickLimit = 900)
    public void badlyHurtBehindItsCoverFromASkeletonWithAZombieComing(TestContext context) { run(context, "Staytwo", true); }

    private static void ground(TestContext context) {
        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 14, 0, MID - 14)), context.getAbsolutePos(new BlockPos(MID + 14, 8, MID + 14)));
        for (int x = MID - 14; x <= MID + 14; x++) for (int z = MID - 14; z <= MID + 14; z++) for (int y = 0; y <= 8; y++)
            context.setBlockState(x, y, z, y <= 1 ? Blocks.STONE : Blocks.AIR);
    }

    private static void run(TestContext context, String name, boolean zombie) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        long[] since = {-1}, diedAt = {-1};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        int[] arrows = {0}, blows = {0}, seen = {0}, kept = {0};
        float[] end = {-1}, was = {HURT};
        boolean[] told = {false};
        net.minecraft.entity.mob.MobEntity[] archer = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    ground(context);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 2, MID))), "Standing on its block"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, BREAD));
                    player.setHealth(HURT);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(14000);
                    var s = context.spawnEntity(net.minecraft.entity.EntityType.SKELETON, context.getRelative(new Vec3d(player.getX() + OFF, player.getY(), player.getZ())));
                    s.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    s.setPersistent();
                    s.setTarget(player);
                    archer[0] = s;
                    if (zombie) {
                        var z = context.spawnEntity(net.minecraft.entity.EntityType.ZOMBIE, context.getRelative(new Vec3d(player.getX() - ZOMBIE_OFF, player.getY(), player.getZ())));
                        z.setPersistent();
                        z.setTarget(player);
                    }
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    if (told[0]) return;
                    var player = f.player();
                    context.getWorld().setTimeOfDay(14000);
                    long t = context.getTick() - since[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(" @").append(t).append(' ').append(progress).append(';');
                    }
                    if (progress.contains("Keep behind cover from ")) kept[0]++;
                    if (archer[0].isAlive() && archer[0].canSee(player)) seen[0]++;
                    boolean dead = player.isDead() || player.getHealth() <= 0;
                    // A blow is the health it took, whatever the hurt timer says of it: each fall in health with a source behind it, once a tick.
                    var source = player.getRecentDamageSource();
                    if (player.getHealth() < was[0] && source != null) {
                        if (source.getSource() instanceof net.minecraft.entity.projectile.PersistentProjectileEntity) arrows[0]++;
                        else if (source.getSource() instanceof net.minecraft.entity.mob.MobEntity) blows[0]++;
                    }
                    was[0] = player.getHealth();
                    if (dead) diedAt[0] = t;
                    if (!dead && t < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + t);
                    end[0] = dead ? 0 : player.getHealth();
                    told[0] = true;
                    KindredMod.LOGGER.info("Stay-covered fixture: {}: died {} at {}; health {}; arrows {}, blows {}; bread eaten {}; the skeleton {}, saw it {} ticks; kept behind cover {} ticks; its steps:{}",
                            name, dead, diedAt[0], String.format(java.util.Locale.ROOT, "%.1f", end[0]), arrows[0], blows[0], dead ? -1 : BREAD - player.getInventory().count(Items.BREAD),
                            archer[0].isAlive() ? "alive" : "dead", seen[0], kept[0], GameTestMessages.cap(steps.toString()));
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
