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
 * In plain terms: on the End trip with its crafting table carried and none put down, a player puts it down to make its spare
 * pickaxe, instead of waiting for a table that is not there.
 *
 * Technical: F-25c6q3, from F-25c6q's fixture (2 of 20 on b12e04f3 + q + q1 + q2, run 50824753127): its table lost to its
 * own stone gather and picked up, then "steps: CRAFT (A spare pickaxe): no task; CRAFT (A sword): no task" and "waiting
 * for a feasible step" to the limit: the End trip's CRAFT is realized only at a table in the world, and nothing puts a
 * carried one down (the portal's own steps do, PortalRunPlanner's PLACE_TABLE). STAGED, the carried table and not the
 * failure: a platform of sixteen stone under grass, the player on it on the End goal with its portal lit and adopted, one
 * stone pickaxe (so its spare is the step), cobblestone, sticks, a stone sword and bread (so nothing else is due), and one
 * crafting table in its inventory, none placed. Passes when it holds two stone pickaxes.
 */
public final class NativeCarriedTableGameTests implements FabricGameTest {

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "carriedTable", tickLimit = 3600)
    public void withItsTableCarriedAndNonePlacedItPutsItDownForItsSparePickaxe(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] stand = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Carrier"))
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
                    // On the surface, its feet on the grass; no table anywhere in the world.
                    stand[0] = context.getAbsolutePos(new BlockPos(5, 18, 6));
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
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(stand[0].getX() + 0.5, stand[0].getY(), stand[0].getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 64));
                    inventory.setStack(3, new ItemStack(Items.STICK, 8));
                    inventory.setStack(4, new ItemStack(Items.BREAD, 16));
                    // STAGED: its table carried, none placed, as after F-25c6q's gather took it up.
                    inventory.setStack(5, new ItemStack(Items.CRAFTING_TABLE));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body in the world: " + progress(f));
                    int picks = player.getInventory().count(Items.STONE_PICKAXE);
                    context.assertTrue(picks >= 2, "Its spare pickaxe made at the table it carried: " + picks + " stone pickaxes, at "
                            + player.getBlockPos().subtract(stand[0]).toShortString() + " from where it stood - " + progress(f));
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
