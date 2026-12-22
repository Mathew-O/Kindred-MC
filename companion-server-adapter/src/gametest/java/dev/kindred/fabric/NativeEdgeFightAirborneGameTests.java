package dev.kindred.fabric;

import dev.kindred.core.Actor;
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
 * E-07e2's staged airborne case (a fixture for NETHER LAVA's fix): E-07e2's hoglin fight with lava at the player's back,
 * laid inside the test's own plot, with a trace of the player each tick. Every main failure of the original
 * ({@link NativeEdgeFightGameTests#aHoglinWithLavaAtThePlayersBackNeverThrowsItIn}) struck only criticals, off the ground,
 * and was carried over the edge from the air; the trace shows where the blow found it. Criteria in
 * evidence/E-07e2-airborne-fixture.md: never in lava, and alive at the end.
 */
public final class NativeEdgeFightAirborneGameTests implements FabricGameTest {
    /** The trench, x 0 to 2 across the plot; its edge on the player's side at x 3. */
    private static final int TRENCH_FROM = 0, TRENCH_TO = 2, EDGE = 3;

    /** The first staging, kept as it ran: main passed it 10 of 10 (evidence/E-07e2-airborne-fixture.md). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFightAirborne", tickLimit = 900)
    public void jumpingForCriticalsWithLavaBehindAHoglinsTossNeverCarriesItIn(TestContext context) {
        run(context, false, false);
    }

    /** (a) The hoglin has the player as its attack target from its spawn, 1.8 off, as in the three CI failures. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFightAirbornePrimed", tickLimit = 900)
    public void aPrimedHoglinWithLavaAtThePlayersBackNeverThrowsItIn(TestContext context) {
        run(context, true, false);
    }

    /** (b) As (a), with the player given a jump's upward speed as the fight is requested: airborne at the edge. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "edgeFightAirborneMidJump", tickLimit = 900)
    public void midJumpAtTheEdgeAPrimedHoglinsBlowNeverCarriesItIn(TestContext context) {
        run(context, true, true);
    }

    private static void run(TestContext context, boolean primed, boolean midJump) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        HoglinEntity[] hoglin = new HoglinEntity[1];
        boolean[] burned = {false};
        int[] tick = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Airedge"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
                        boolean trench = x >= TRENCH_FROM && x <= TRENCH_TO;
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 0, z)), Blocks.STONE.getDefaultState());
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), trench ? Blocks.LAVA.getDefaultState() : Blocks.STONE.getDefaultState());
                        for (int y = 2; y <= 5; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    // Half a block from the edge, as in E-07e2's scene.
                    BlockPos stand = context.getAbsolutePos(new BlockPos(EDGE, 2, 3));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                    player.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    BlockPos at = context.getAbsolutePos(new BlockPos(EDGE + 2, 2, 3));
                    hoglin[0].refreshPositionAndAngles(at.getX() + 0.3, at.getY(), at.getZ() + 0.5, 90, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    // (a): already on the player, so its first blow can come while the player is still at the edge.
                    if (primed) hoglin[0].getBrain().remember(MemoryModuleType.ATTACK_TARGET, player);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.nativeFight(f.source, f.id, hoglin[0].getUuid(), 0) == 1, "Fight requested");
                    if (midJump) {
                        // (b): a jump's upward speed, given: airborne at the edge as the first blow comes.
                        var player = f.player();
                        player.setVelocity(player.getVelocity().x, 0.42, player.getVelocity().z);
                        player.setOnGround(false);
                        player.velocityModified = true;
                    }
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var origin = context.getAbsolutePos(BlockPos.ORIGIN);
                    var v = player.getVelocity();
                    tick[0]++;
                    boolean inLava = player.isInLava();
                    // The trace (test-only): one line a tick while the fight runs.
                    KindredMod.LOGGER.info("Airedge trace t={} ground={} x={} z={} vx={} vy={} vz={} hurt={} fall={} edge={} lava={} hoglin={}",
                            tick[0], player.isOnGround(), String.format("%.2f", player.getX() - origin.getX()),
                            String.format("%.2f", player.getZ() - origin.getZ()), String.format("%.3f", v.x), String.format("%.3f", v.y),
                            String.format("%.3f", v.z), player.hurtTime, String.format("%.2f", player.fallDistance),
                            String.format("%.2f", player.getX() - origin.getX() - EDGE), inLava,
                            hoglin[0].isAlive() ? String.format("%.2f", hoglin[0].getX() - origin.getX()) : "dead");
                    burned[0] |= inLava;
                    context.assertFalse(burned[0], "Thrown into the lava (trace: Airedge, tick " + tick[0] + ")");
                    context.assertTrue(player.isAlive(), "Alive");
                    context.assertTrue(!hoglin[0].isAlive(), "The fight goes on: hoglin health " + hoglin[0].getHealth() + ", player " + player.getHealth());
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    KindredMod.LOGGER.info("Airedge: hoglin dead {}, player health {}, ticks {}, in lava {}", !hoglin[0].isAlive(), player.getHealth(), tick[0], burned[0]);
                    context.assertTrue(player.isAlive() && !burned[0], "Alive and never in the lava");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
