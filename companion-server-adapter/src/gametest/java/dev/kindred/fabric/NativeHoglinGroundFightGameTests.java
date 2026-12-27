package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms (F-25c6p9, part 2's count, reported, never asserted): how a fit AI player fares in a ground fight with one
 * hoglin, as main fights it: 20 health, food 20, an iron chestplate (6 armour), a stone sword and a shield, nothing to
 * pillar with, one hoglin after it three off on level netherrack, no lava. The line says who was left standing within
 * 1,200 ticks, and the health it lost. The lead's bar for building part 2: at least 9 of 10 won.
 */
public final class NativeHoglinGroundFightGameTests implements FabricGameTest {
    private static final int WATCH = 1200;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinGroundFight", tickLimit = 2000)
    public void aFitPlayerInAGroundFightWithOneHoglinReported(TestContext context) {
        fight(context, "Hogfight", 20, true);
    }

    /** The lead's second staging: 14 health and no chestplate, as most of the eight real fights stood. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hoglinGroundFightLow", tickLimit = 2000)
    public void atFourteenWithNoChestplateInAGroundFightWithOneHoglinReported(TestContext context) {
        fight(context, "Hoglow", 14, false);
    }

    private static void fight(TestContext context, String name, float health, boolean chestplate) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1800);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        HoglinEntity[] hoglin = {null};
        long[] start = {-1};
        float[] least = {health};
        String[] end = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.player().age > 80, "Past the join's grace: " + f.player().age))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-8, 1, -8)), context.getAbsolutePos(new BlockPos(14, 10, 14)));
                    for (int x = -8; x <= 14; x++) for (int z = -8; z <= 14; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.NETHERRACK.getDefaultState());
                        for (int y = 2; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    inventory.selectedSlot = 0;
                    if (chestplate) player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(health);
                    player.getHungerManager().setFoodLevel(20);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    start[0] = world.getTime();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long now = context.getWorld().getTime() - start[0];
                    if (player.isAlive()) least[0] = Math.min(least[0], player.getHealth());
                    if (end[0] == null && (!player.isAlive() || !hoglin[0].isAlive() || now >= WATCH)) {
                        end[0] = (!player.isAlive() ? "LOST (died)" : !hoglin[0].isAlive() ? "WON" : "NEITHER") + " at tick " + now
                                + ", health " + String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()) + ", least "
                                + String.format(java.util.Locale.ROOT, "%.1f", least[0]) + ", the hoglin at "
                                + String.format(java.util.Locale.ROOT, "%.1f", hoglin[0].getHealth());
                        KindredMod.LOGGER.info("{} F-25c6p9 GROUND FIGHT ({} health{}): {}", name, health, chestplate ? ", iron chestplate" : ", no armour", end[0]);
                    }
                    context.assertTrue(end[0] != null, "Watching: " + now);
                })
                .createAndAdd(() -> {
                    if (hoglin[0] != null) hoglin[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
