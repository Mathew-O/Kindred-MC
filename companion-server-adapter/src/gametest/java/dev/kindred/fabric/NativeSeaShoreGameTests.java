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

    /** Cliffs: the land west, north and south stands this far over the water's top, too high to climb onto from a swim. */
    static final int CLIFF = 4;

    private static void basin(TestContext context, BlockPos o, boolean flooded, boolean cliffs) {
        var world = context.getWorld();
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            boolean water = Math.abs(x) <= HALF && Math.abs(z) <= HALF;
            int top = cliffs && !water && x <= HALF ? 3 + CLIFF : 3;
            for (int y = -3; y <= 12; y++) {
                var state = y <= -1 ? Blocks.STONE.getDefaultState()
                        : water ? (y <= 3 && flooded ? Blocks.WATER : Blocks.AIR).getDefaultState()
                        : y < top ? (top > 3 ? Blocks.STONE : Blocks.DIRT).getDefaultState()
                        : y == top ? Blocks.GRASS_BLOCK.getDefaultState()
                        : Blocks.AIR.getDefaultState();
                world.setBlockState(o.add(x, y, z), state);
            }
        }
    }

    private static void kit(net.minecraft.server.network.ServerPlayerEntity player, boolean fromDzA1) {
        var inventory = player.getInventory();
        inventory.clear();
        for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
        inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
        if (fromDzA1) {
            // dzA1's kit (NativeWaterOverGameTests' fetch case on 07716950) as it was after its fill.
            inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
            inventory.setStack(2, new ItemStack(Items.WATER_BUCKET));
            inventory.setStack(6, new ItemStack(Items.BUCKET));
            inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 30));
            inventory.setStack(4, new ItemStack(Items.IRON_INGOT, 2));
            inventory.setStack(5, new ItemStack(Items.BREAD, 16));
        } else inventory.setStack(1, new ItemStack(Items.BREAD, 8));
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
    }

    /** On dry ground: on its feet, out of the water, on the land round the basin (with cliffs, on the low east shore). */
    private static boolean ashore(net.minecraft.server.network.ServerPlayerEntity player, BlockPos o, boolean cliffs) {
        return player.isOnGround() && !player.isTouchingWater() && player.getBlockY() >= o.getY() + 4
                && (!cliffs || player.getBlockX() > o.getX() + HALF);
    }

    private static void run(TestContext context, String name, boolean homeUnderWater, boolean cliffs, int offEast, int limit) {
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
                    var player = f.player();
                    held[0] = player;
                    // What lies there now, put back at the end: kept once, before the basin is laid (and filled).
                    FixtureGround.keep(context, o.add(-30, -3, -30), o.add(30, 12, 30));
                    FixtureGround.simulated(context, o.add(-30, -3, -30), o.add(30, -3, 30));
                    if (homeUnderWater) {
                        // STAGED as dzA1 was: its first plan made on the floor where the basin's water will stand, so its home
                        // and the dry ground it last stood on are at the basin's middle, under the water once it fills.
                        basin(context, o, false, cliffs);
                        player.refreshPositionAndAngles(o.getX() + offEast + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                        player.setVelocity(Vec3d.ZERO);
                        kit(player, true);
                        context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    } else {
                        basin(context, o, true, cliffs);
                        // Afloat at the water's top, offEast east of the basin's middle: the east shore is HALF - offEast + 1 off.
                        BlockPos at = o.add(offEast, 3, 0);
                        player.refreshPositionAndAngles(at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, -90, 0);
                        player.setVelocity(Vec3d.ZERO);
                        kit(player, false);
                        // No dry ground remembered.
                        f.runtime.campaignForTest(f.id).forgetDry();
                        context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    }
                })
                .createAndAdd(() -> {
                    if (!homeUnderWater) return;
                    var campaign = f.runtime.campaignForTest(f.id);
                    var home = campaign.homeForTest();
                    context.assertTrue(home != null && Math.abs(home.getX() - o.getX() - offEast) <= 2 && Math.abs(home.getZ() - o.getZ()) <= 2
                            && home.getY() <= o.getY() + 1, "Its home set on the basin's floor where it stood: " + home);
                    // The basin fills, and it is afloat at the water's top over its home.
                    basin(context, o, true, cliffs);
                    var player = held[0];
                    player.refreshPositionAndAngles(o.getX() + offEast + 0.5, o.getY() + 3.2, o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = held[0];
                    String progress = progress(f);
                    if (watched[0]++ % 40 == 0) seen.append(watched[0]).append(": ").append(progress).append("; ");
                    context.assertTrue(player.isAlive() && !player.isRemoved() && f.player() == player, "It died: " + seen);
                    context.assertTrue(watched[0] <= limit, "Not ashore after " + limit + " ticks: at "
                            + player.getBlockPos().subtract(o).toShortString() + " from the basin's middle; " + seen + " now " + progress);
                    context.assertTrue(ashore(player, o, cliffs), "Not ashore yet");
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
     * STAGED, as dzA1 was (re-staged once at the lead's word: main passed the first staging 10 of 10 at dfb6bad9, the goal's
     * step an explore for stone, which swims across). In dzA1 (NativeWaterOverGameTests' fetch case on 07716950, reproduced in
     * Actions run 50946025439) its home (its first plan's cell) and the dry ground it last stood on were in its pocket under
     * the basin; afloat in the basin's middle after its fill its steps were "Up for wood while its last pickaxe still digs -
     * Head back up toward home" (blocked under the water), "Get out of the water: up for air" and "waiting for a feasible
     * step". Here: the basin 49 wide with its rim level with the water (LOOPS' correction of dzA1's rim one block over it),
     * empty at first; the player on its floor at the middle with dzA1's kit after its fill, its goal started there (its home
     * set there, that floor its last dry ground); then the basin filled and the player afloat at its top over that spot, the
     * nearest shore 25 off on every side, in sight across the open water; daylight. Passes when it stands on the land round
     * the basin, out of the water, within 1200 ticks; a death fails it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "seaShore", tickLimit = 1600)
    public void afloatBeyondItsDrySearchItSwimsForTheShoreItSees(TestContext context) {
        run(context, "Castaway", true, false, 0, 1200);
    }

    /**
     * CONTROL (unchanged from the first staging): the same basin, filled, the player afloat 13 east of the middle, the east
     * shore 12 off, inside its dry search's 16; a stone pickaxe and bread, no dry ground remembered. Ashore within 1200 ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "seaShoreNear", tickLimit = 1600)
    public void afloatWithTheShoreInsideItsDrySearchItReachesLand(TestContext context) {
        run(context, "Wader", false, false, 13, 1200);
    }

    /**
     * CLIFF (the lead's condition on the fix, 2026-12-22; committed before the fix): the same basin and the same start as
     * STAGED (its home and last dry ground under the water), but the land west, north and south a cliff 4 over the water's
     * top, its face in sight and too high to climb onto from a swim; the east land low as before. The player afloat 6 west
     * of the middle: the west cliff 19 off, north and south 25, the low east shore 31 off, inside its sight's 32. Passes when
     * it stands on the east land, out of the water, within 1200 ticks; a death fails it.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "seaShoreCliff", tickLimit = 1600)
    public void aCliffInSightItSwimsForTheLowShoreBeyond(TestContext context) {
        run(context, "Cliffwatch", true, true, -6, 1200);
    }
}
