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
 * In plain terms: a player that gravel has fallen round to the knees digs itself out, instead of standing in it for minutes.
 *
 * Technical, STAGED (F-25c4ew): one block of gravel in the cell a player's feet are in, its eyes clear, so it is not "in a
 * wall" and does not suffocate. On 8675309 in E-40p's kept world Sol dug the gravel ahead, walked in, and the block over it
 * came down round its feet at 112, 34, 182: every walk was refused ("No route from ... its middle in ... gravel"), and it
 * stood there 3,601 ticks, then 2,431 at 112, 35, 179. Off its cell's middle (as Sol stood, a corner over the cell behind, from
 * which its walks were searched) and at the middle. Passes once its feet have been out of any solid block for forty ticks,
 * within 600.
 */
public final class NativeFeetInGravelGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "feetInGravelOff", tickLimit = 1200)
    public void gravelRoundItsFeetOffTheMiddleItGetsOut(TestContext context) {
        run(context, "Kneedeep", 0.25);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "feetInGravelMiddle", tickLimit = 1200)
    public void gravelRoundItsFeetAtTheMiddleItGetsOut(TestContext context) {
        run(context, "Kneemid", 0.5);
    }

    private static boolean feetInBlock(net.minecraft.server.network.ServerPlayerEntity player) {
        BlockPos feet = BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ());
        return player.getWorld().getBlockState(feet).isFullCube(player.getWorld(), feet);
    }

    private static void run(TestContext context, String name, double off) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] watched = new int[1], out = new int[1];
        float[] lowest = {20};
        net.minecraft.server.network.ServerPlayerEntity[] buried = new net.minecraft.server.network.ServerPlayerEntity[1];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, o.add(-8, -3, -8), o.add(8, 14, 8));
                    FixtureGround.simulated(context, o.add(-8, -3, -8), o.add(8, -3, 8));
                    for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = -3; y <= 14; y++) {
                        world.setBlockState(o.add(x, y, z), (y <= 12 ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    // The tunnel, east and west, two high.
                    for (int x = -6; x <= 6; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 0), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + off, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "In place"))
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    // One block of gravel in its feet's cell, its head clear.
                    var world = context.getWorld();
                    buried[0] = f.player();
                    world.setBlockState(o, Blocks.GRAVEL.getDefaultState());
                    context.assertTrue(!f.player().isInsideWall() && f.player().getBlockPos().equals(o), "Its feet in the gravel, its eyes clear");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = buried[0];
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    if (watched[0]++ % 20 == 0) seen.append(watched[0]).append(": ").append(progress).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, "It died: " + seen);
                    lowest[0] = Math.min(lowest[0], player.getHealth());
                    context.assertTrue(watched[0] <= 600, "Still stood in the gravel after 600 ticks: " + seen + " now " + progress);
                    out[0] = feetInBlock(player) ? 0 : out[0] + 1;
                    context.assertTrue(out[0] >= 40, "Not out of the gravel for long enough yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Feet in gravel fixture: {} out after {} ticks, health down to {}; {}", name, watched[0], lowest[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
