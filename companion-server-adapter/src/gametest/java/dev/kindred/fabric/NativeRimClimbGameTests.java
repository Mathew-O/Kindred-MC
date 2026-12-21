package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: at the bottom of a quarry it dug, three deep and open to the sky, with its crafting table up on the
 * rim, a player climbs out to the table and makes its spare pickaxe, instead of waiting at the bottom for ever.
 *
 * Technical: F-25c6q2, from F-25c6q's fixture (3 of 20 on main b12e04f3 + q + q1, run 50799981750): in its own quarry 2 to
 * 4 below the surface, "A spare pickaxe - Walk to the crafting table" refused ("No walkable route"), then "waiting for a
 * feasible step" to the limit; the last resort's climb is asked for only "underground", and under open sky it is not.
 * STAGED, the pit and not the failure: a platform of sixteen stone under grass, a quarry three by three and three deep in
 * it, the player at its bottom on the End goal with its portal lit and adopted, one stone pickaxe (so its spare is the
 * step), cobblestone, sticks, a stone sword and bread (so nothing else is due), and its own crafting table on the rim. Passes
 * when it holds two stone pickaxes.
 */
public final class NativeRimClimbGameTests implements FabricGameTest {

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rimClimb", tickLimit = 3600)
    public void atTheBottomOfItsOwnQuarryItClimbsOutToItsTableForItsSparePickaxe(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] pit = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Quarrier"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-2, 1, -2)), context.getAbsolutePos(new BlockPos(24, 26, 14)));
                    for (int x = -2; x <= 24; x++) for (int z = -2; z <= 14; z++) {
                        for (int y = 1; y <= 16; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.STONE.getDefaultState());
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 17, z)), Blocks.GRASS_BLOCK.getDefaultState());
                        for (int y = 18; y <= 26; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // The quarry: three by three, its floor at y 14, so the grass rim stands three over its feet.
                    for (int x = 4; x <= 6; x++) for (int z = 5; z <= 7; z++) for (int y = 15; y <= 17; y++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    pit[0] = context.getAbsolutePos(new BlockPos(5, 15, 6));
                    // Its crafting table on the rim, four from the quarry's edge: out of reach from the floor and the first stair
                    // (at two, 4 of 20 crafted from there, F-25c6q2's third attempt).
                    BlockPos table = context.getAbsolutePos(new BlockPos(11, 18, 6));
                    world.setBlockState(table, Blocks.CRAFTING_TABLE.getDefaultState());
                    // Its own portal, lit, at the platform's east end, as F-25c6q's fixture has it.
                    BlockPos base = context.getAbsolutePos(new BlockPos(20, 18, 4));
                    for (int a = 0; a <= 3; a++) {
                        world.setBlockState(base.south(a), Blocks.OBSIDIAN.getDefaultState());
                        world.setBlockState(base.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
                    }
                    for (int up = 1; up <= 3; up++) {
                        world.setBlockState(base.up(up), Blocks.OBSIDIAN.getDefaultState());
                        world.setBlockState(base.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
                    }
                    var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
                    for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
                        world.setBlockState(base.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(base, Direction.SOUTH, Direction.EAST, base.south(1).west(1)));
                    // STAGED: its own table, as in q's case (it crafted and placed it there); a table it did not place is walked to
                    // by no step, only crafted at within reach.
                    f.runtime.campaignForTest(f.id).placedWorkstation(table);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(pit[0].getX() + 0.5, pit[0].getY(), pit[0].getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.STICK, 8));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body in the world: " + progress(f));
                    int picks = player.getInventory().count(Items.STONE_PICKAXE);
                    context.assertTrue(picks >= 2, "Its spare pickaxe made at its table on the rim: " + picks + " stone pickaxes, at "
                            + player.getBlockPos().subtract(pit[0]).toShortString() + " from the quarry's floor - " + progress(f));
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
