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
import net.minecraft.world.World;

/**
 * In plain terms: after dying in the Nether, a player back in the Overworld with nothing makes itself a pickaxe again,
 * from the trees, and goes back through its own portal, instead of digging stone by hand, which gives nothing.
 *
 * Technical: F-25c6q, from e40c9's 202 Sol. Slain by a piglin in the Nether, it respawned in the Overworld with its kit
 * lost ("cannot make stone_pickaxe ... not the makings") and spent the rest of the run on "Gather 48 blocks for the Nether
 * trip - Dig for stone" by hand, never through again. STAGED, the condition and not the failure: a respawn after a Nether
 * death, so an empty inventory but for bread (the fixture is about tools, not food), blaze rods still short, the lit portal
 * it made adopted as its own (remembered), and trees and stone in reach on a raised platform, sixteen of stone under grass. Passes
 * when it is in the Nether, through that portal.
 */
public final class NativeRearmAfterDeathGameTests implements FabricGameTest {

    /** What stands on either side of the portal's opening and in it, for a failure's message: x-1, x, x+1 at feet, +1, +2. */
    private static String opening(TestContext context, BlockPos base) {
        var world = context.getWorld();
        var out = new StringBuilder();
        for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 2; dy++) {
            BlockPos c = base.south(1).add(dx, dy, 0);
            out.append(dx).append(',').append(dy).append('=').append(net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(c).getBlock()).getPath()).append(' ');
        }
        return out.toString().trim();
    }

    /** Its goal's progress, or "stopped" once its runtime has stopped (the panel is empty then). */
    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "rearmAfterDeath", tickLimit = 12000)
    public void backInTheOverworldWithNothingItMakesAPickaxeAndGoesBackThroughItsPortal(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] frame = new BlockPos[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Respawned"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // A platform raised clear of the flat world's thin floor: sixteen of stone, grass on top, air above. Sixteen, not six:
                    // on six the trip's 48 blocks, mined down a shaft, ran out at the flat world under it 1 to 2 short (F-25c6q1's x20,
                    // runs fix-3/1, fix-4/2, fix-4/4), a failure of the staging, where real ground has about sixty layers.
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-2, 1, -2)), context.getAbsolutePos(new BlockPos(24, 26, 14)));
                    for (int x = -2; x <= 24; x++) for (int z = -2; z <= 14; z++) {
                        for (int y = 1; y <= 16; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.STONE.getDefaultState());
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 17, z)), Blocks.GRASS_BLOCK.getDefaultState());
                        for (int y = 18; y <= 26; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // Three oaks within a few steps: trunks four high, a cap of leaves.
                    for (BlockPos trunk : new BlockPos[]{new BlockPos(8, 18, 2), new BlockPos(8, 18, 10), new BlockPos(12, 18, 6)}) {
                        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 3; dy <= 4; dy++) {
                            world.setBlockState(context.getAbsolutePos(trunk.add(dx, dy, dz)), Blocks.OAK_LEAVES.getDefaultState());
                        }
                        for (int dy = 0; dy < 4; dy++) world.setBlockState(context.getAbsolutePos(trunk.up(dy)), Blocks.OAK_LOG.getDefaultState());
                    }
                    // Its own portal, lit, at the platform's east end: the frame along z, as the deep-portal fixture's.
                    BlockPos base = frame[0] = context.getAbsolutePos(new BlockPos(20, 18, 4));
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
                    // As it respawned: its kit lost over there, bread so that food is not what this tests.
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(2, 18, 6));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.BREAD, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body in the world: " + progress(f) + "; at the opening: " + opening(context, frame[0]));
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER,
                            "Back through its own portal to the Nether: at " + player.getBlockPos().subtract(frame[0]).toShortString()
                                    + " from the frame, pickaxes " + player.getInventory().count(Items.WOODEN_PICKAXE) + " wooden, "
                                    + player.getInventory().count(Items.STONE_PICKAXE) + " stone - "
                                    + progress(f) + "; at the opening: " + opening(context, frame[0]));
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
