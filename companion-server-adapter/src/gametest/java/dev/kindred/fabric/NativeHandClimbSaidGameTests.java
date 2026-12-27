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
 * A climb by hand is said once, with what is in its bag (F-25c4hg, a log line only): twenty games' recordings held the bag for 15 of 183 such climbs.
 */
public final class NativeHandClimbSaidGameTests implements FabricGameTest {
    /**
     * In plain terms: an AI player with no pickaxe digs its way up out of a shaft by hand. The log says it once, as it begins, with the blocks it
     * carries, and not again at each block.
     *
     * Technical: F-25c4hg. STAGED: stone round it, no sky; a shaft one wide, two high; the player in it with no pickaxe, 64 cobblestone, 37 dirt and
     * eight bread; the portal goal, no logs; daylight held. Passes once it is two up with three blocks or more dug by hand, the line said once, with
     * 101 blocks in the bag and its climb's purpose.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "handClimbSaid", tickLimit = 4600)
    public void digsUpByHandItSaysSoOnceWithItsBag(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 6, 40));
        int[] watched = new int[1];
        int[] waited = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Digger"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    // STAGED: stone round it, no sky; the shaft at o.
                    FixtureGround.keep(context, o.add(-4, -2, -4), o.add(4, 10, 4));
                    for (BlockPos cell : BlockPos.iterate(o.add(-4, -2, -4), o.add(4, 10, 4))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
                    world.setBlockState(o, Blocks.AIR.getDefaultState());
                    world.setBlockState(o.up(), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    // STAGED: no pickaxe; 101 blocks to stand on, and food.
                    inventory.setStack(0, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(1, new ItemStack(Items.DIRT, 37));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.selectedSlot = 0;
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                // 20 ticks for the light to settle under the new stone, or the shaft reads as open to the sky.
                .createAndAdd(() -> context.assertTrue(waited[0]++ >= 20 && !context.getWorld().isSkyVisible(o.up()), "The light settled"))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In place"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), "The player died or is gone");
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(++watched[0] <= 4000, "Not two up after 4,000 ticks, at " + player.getBlockPos().subtract(o) + ": " + campaign.progress());
                    int dug = 0;
                    for (BlockPos cell : BlockPos.iterate(o.add(-4, 0, -4), o.add(4, 9, 4))) if (world.getBlockState(cell).isAir()) dug++;
                    context.assertTrue(player.getBlockY() >= o.getY() + 2 && dug - 2 >= 3, "Not two up yet");
                    context.assertTrue(campaign.handClimbsSaidForTest() == 1, "Said " + campaign.handClimbsSaidForTest() + " times with " + (dug - 2) + " blocks dug");
                    String line = campaign.handClimbLineForTest();
                    context.assertTrue(line.contains("blocks in its bag 101,") && line.contains(", blocks to go ") && line.contains(", for: Climb "), "The line: " + line);
                    KindredMod.LOGGER.info("Hand climb said: after {} ticks, {} blocks dug, {}", watched[0], dug - 2, line);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
