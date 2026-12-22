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
 * Afloat in water wider than its dry search, the shore in sight, it swims for the shore (F-25c4ec).
 *
 * Seen in F-25c4dz's first exploratory run (`dzA1` on `07716950`): afloat in the middle of the fixture's 49-wide basin it went
 * "Get out of the water: up for air" and "waiting for a feasible step" by turns, "in deep water with no way out it can
 * reach", until the limit: `PortalRunCampaign.surface`'s dry search reaches 16, the shore was 24 off, and the dry ground it
 * last stood on (M-06m3's swim back) was under the water. M-06k9's shipped runs saw the same at sea, 14,488 and 21,059 "up
 * for air" plans with the shore 24 to 75 back.
 */
public final class NativeSeaShoreGameTests implements FabricGameTest {
    /** The basin: water 49 by 49 (24 each way of its middle), four deep, open sky; land round it, its top level with the water's. */
    static final int HALF = 24;

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    private static void basin(TestContext context, BlockPos o) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-30, -3, -30), o.add(30, 12, 30));
        FixtureGround.simulated(context, o.add(-30, -3, -30), o.add(30, -3, 30));
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            boolean water = Math.abs(x) <= HALF && Math.abs(z) <= HALF;
            for (int y = -3; y <= 12; y++) {
                var state = y <= -1 ? Blocks.STONE.getDefaultState()
                        : y <= 3 ? (water ? Blocks.WATER.getDefaultState() : y == 3 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.DIRT.getDefaultState())
                        : Blocks.AIR.getDefaultState();
                world.setBlockState(o.add(x, y, z), state);
            }
        }
    }

    private static void kit(net.minecraft.server.network.ServerPlayerEntity player) {
        var inventory = player.getInventory();
        inventory.clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(1, new ItemStack(Items.BREAD, 8));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /** On dry ground: on its feet, out of the water, on the land round the basin. */
    private static boolean ashore(net.minecraft.server.network.ServerPlayerEntity player, BlockPos o) {
        return player.isOnGround() && !player.isTouchingWater() && player.getBlockY() >= o.getY() + 4;
    }

    private static void run(TestContext context, String name, int offEast, int limit) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        int[] watched = new int[1];
        net.minecraft.server.network.ServerPlayerEntity[] held = new net.minecraft.server.network.ServerPlayerEntity[1];
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    basin(context, o);
                    var player = f.player();
                    held[0] = player;
                    // Afloat at the water's top, offEast east of the basin's middle: the east shore is HALF - offEast + 1 off.
                    BlockPos at = o.add(offEast, 3, 0);
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    kit(player);
                    // STAGED: no dry ground remembered (the ground it stood on before is under the basin now, as in dzA1).
                    f.runtime.campaignForTest(f.id).forgetDry();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = held[0];
                    String progress = progress(f);
                    if (watched[0]++ % 40 == 0) seen.append(watched[0]).append(": ").append(progress).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, "It died: " + seen);
                    context.assertTrue(watched[0] <= limit, "Not ashore after " + limit + " ticks: at "
                            + player.getBlockPos().subtract(o).toShortString() + " from the basin's middle; " + seen + " now " + progress);
                    context.assertTrue(ashore(player, o), "Not ashore yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Sea shore ({}): ashore after {} ticks; {}", name, watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * STAGED, the water and the start, not the failure: the basin 49 wide, the player afloat at its middle, the nearest
     * shore 25 off on every side, in sight across the open water; daylight; no dry ground remembered. Passes when it
     * stands on the land round the basin, out of the water, within 1200 ticks; a death fails it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "seaShore", tickLimit = 1600)
    public void afloatBeyondItsDrySearchItSwimsForTheShoreItSees(TestContext context) {
        run(context, "Castaway", 0, 1200);
    }

    /**
     * CONTROL: the same basin, the player afloat 13 east of the middle, the east shore 12 off, inside its dry search's 16.
     * Passes as STAGED does: ashore within 1200 ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "seaShoreNear", tickLimit = 1600)
    public void afloatWithTheShoreInsideItsDrySearchItReachesLand(TestContext context) {
        run(context, "Wader", 13, 1200);
    }
}
