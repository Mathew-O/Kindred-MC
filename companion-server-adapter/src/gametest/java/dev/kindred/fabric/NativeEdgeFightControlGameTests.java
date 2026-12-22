package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * E-07e2's control (ii) for NETHER LAVA's no-jump guard: the guard case's hoglin fight, on solid ground all round. The
 * guard takes a jump for a critical away only with lava or a drop within a hitter's toss behind, so here the player still
 * jumps and strikes criticals, and wins. A critical is counted as a blow the hoglin takes while the player is off the
 * ground and falling (vanilla's condition for one). Criteria in evidence/E-07e2-airborne-fixture.md: at least one
 * critical, the hoglin killed, the player alive, 40 of 40 on the guard's branch.
 */
public final class NativeEdgeFightControlGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFightControl", tickLimit = 900)
    public void onSolidGroundAllRoundItStillJumpsForCriticalsAndWins(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        HoglinEntity[] hoglin = new HoglinEntity[1];
        int[] criticals = {0}, blows = {0}, lastHurt = {0}, tick = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Ctrledge"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 0, z)), Blocks.STONE.getDefaultState());
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 5; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    // The guard case's stance, with stone where its trench was.
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 3));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    BlockPos at = context.getAbsolutePos(new BlockPos(5, 2, 3));
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.3, at.getY(), at.getZ() + 0.5, 90, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(MemoryModuleType.ATTACK_TARGET, player);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeFight(f.source, f.id, hoglin[0].getUuid(), 0) == 1, "Fight requested"))
                .createAndAdd(() -> {
                    var player = f.player();
                    tick[0]++;
                    int hurt = hoglin[0].hurtTime;
                    if (hurt > lastHurt[0]) {
                        blows[0]++;
                        if (!player.isOnGround() && player.fallDistance > 0) criticals[0]++;
                    }
                    lastHurt[0] = hurt;
                    context.assertTrue(player.isAlive(), "Alive");
                    context.assertTrue(!hoglin[0].isAlive(), "The fight goes on: hoglin health " + hoglin[0].getHealth() + ", player " + player.getHealth()
                            + ", blows " + blows[0] + ", criticals " + criticals[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Ctrledge: hoglin dead {}, player health {}, ticks {}, blows {}, criticals {}",
                            !hoglin[0].isAlive(), player.getHealth(), tick[0], blows[0], criticals[0]);
                    context.assertTrue(player.isAlive(), "Alive at the end");
                    context.assertTrue(criticals[0] >= 1, "At least one jump for a critical on solid ground: " + criticals[0] + " of " + blows[0] + " blows");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
