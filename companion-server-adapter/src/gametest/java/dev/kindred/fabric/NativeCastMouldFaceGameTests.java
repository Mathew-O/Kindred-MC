package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * The mould behind a frame cell is judged by the pour's own rule for a face, not by whether the cell can be walked through
 * (F-25c4dv). In E-40 iteration 32, on 8675309's second batch Sol's mould cell held a mineshaft rail: walkable, so taken for
 * open, but no block can be put in it, and the cast was refused "No reachable face to pour against" 14 times; Sol lit no portal
 * in the run's last 29 minutes. On 303's second batch Kindred's water cell, in a birch tree, had only leaves round it: solid, so
 * taken for a face, but a bucket waterlogs leaves rather than pouring beside them; refused 21 times from every spot, it gave its
 * site up with 9 of 10 cast.
 */
public final class NativeCastMouldFaceGameTests implements FabricGameTest {
    /** How long it has to cast the next cell: its moulds, a pour, and a step aside if one spot is refused. */
    private static final int BUDGET = 1600;
    /** The most of a failure's text kept: a failed test's text goes onto one lectern page, which holds 1,024 characters. */
    private static final int MESSAGE_MOST = 900;

    private static String within(String message) {
        return message.length() <= MESSAGE_MOST ? message : message.substring(0, MESSAGE_MOST - 3) + "...";
    }

    /**
     * In plain terms: an AI player building its portal frame from lava and water in an old mineshaft finds a rail lying where it
     * would put the block its water rests against; it knocks the rail out, puts its block there and pours the next obsidian.
     *
     * Technical: F-25c4dv, from Sol-36620 (e40a32r, 8675309). STAGED: open ground on a stone floor; the frame along east, facing
     * north, its bottom corners cobblestone and four of its ten obsidian cast (the bottom two, and the lowest of each side), so the
     * next cell is the first side's second, two over the floor; cobblestone moulds behind the cast cells and the cell over each, as
     * its casts left them; behind the side's fourth cell, where the third's water goes, a rail on the rock under it; nothing else
     * round that water cell; the frame taken as the player's own; the cast route's kit; daylight held; the player in the row in
     * front, before the next cell. Fails if within {@value #BUDGET} ticks the side's third cell is not obsidian, or if the frame
     * site is given up. Staged a cell before the third, while the cell under that mould is still open: once the side below it is
     * cast, that mould cell is out of sight from the floor, and nothing clears it from there (its evidence).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castMouldRail", tickLimit = BUDGET + 400)
    public void aRailInTheMouldCellBehindTheWaterItClearsItAndCasts(TestContext context) {
        mould(context, false, "Rail");
    }

    /**
     * In plain terms: the same frame in the crown of a tree, leaves all round the cell its water goes in: it cuts the leaf behind
     * that cell, puts its block there and pours.
     *
     * Technical: F-25c4dv, from Kindred-47460 and -51120 (e40a32r, 303). STAGED as the test above, that water cell's behind, top
     * and outer side persistent birch leaves in place of the rail and its rock. Fails and passes as above.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "castMouldLeaves", tickLimit = BUDGET + 400)
    public void leavesRoundTheWaterCellItCutsTheMouldCellAndCasts(TestContext context) {
        mould(context, true, "Leaves");
    }

    private void mould(TestContext context, boolean leaves, String name) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BUDGET + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(30, 8, 40));
        BlockPos stand = o.add(0, 0, 2);
        var site = new PortalRunCampaign.PortalSite(o.add(-1, 0, 0), Direction.EAST, Direction.NORTH, stand);
        BlockPos next = site.at(0, 3), water = site.at(0, 4), start = site.front(0, 0);
        int[][] cast = {{1, 0}, {2, 0}, {0, 1}, {3, 1}};
        int[] watched = new int[1];
        String[] verdict = {null};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos min = o.add(-12, -6, -12), max = o.add(12, 10, 12);
                    FixtureGround.keep(context, min, max);
                    FixtureGround.simulated(context, min, max);
                    for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = -6; y <= 10; y++) {
                        world.setBlockState(o.add(x, y, z), (y < 0 ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    world.setBlockState(site.at(0, 0), Blocks.COBBLESTONE.getDefaultState());
                    world.setBlockState(site.at(3, 0), Blocks.COBBLESTONE.getDefaultState());
                    for (int[] c : cast) world.setBlockState(site.at(c[0], c[1]), Blocks.OBSIDIAN.getDefaultState());
                    // The moulds its casts left: behind each cast cell and the one over it, the next cell's among them; nothing
                    // behind the opening above them.
                    for (int[] c : cast) for (int up = c[1]; up <= c[1] + 1; up++) {
                        world.setBlockState(site.at(c[0], up).offset(site.toward()), Blocks.COBBLESTONE.getDefaultState());
                    }
                    BlockPos behind = water.offset(site.toward());
                    if (leaves) {
                        BlockState leaf = Blocks.BIRCH_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
                        world.setBlockState(behind, leaf);
                        world.setBlockState(water.up(), leaf);
                        world.setBlockState(water.offset(site.along().getOpposite()), leaf);
                    } else {
                        // The rail on the rock under it, as on the mineshaft's floor.
                        world.setBlockState(behind.down(), Blocks.STONE.getDefaultState());
                        world.setBlockState(behind, Blocks.RAIL.getDefaultState());
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    for (var slot : EquipmentSlot.values()) if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) player.equipStack(slot, ItemStack.EMPTY);
                    // The cast route's kit, its lava filled and a bucket of water.
                    inventory.setStack(0, new ItemStack(Items.IRON_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(4, new ItemStack(Items.LAVA_BUCKET));
                    inventory.setStack(5, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(6, new ItemStack(Items.TORCH, 8));
                    inventory.setStack(7, new ItemStack(Items.IRON_CHESTPLATE));
                    inventory.setStack(8, new ItemStack(Items.IRON_INGOT, 3));
                    inventory.setStack(9, new ItemStack(Items.FLINT));
                    // Three casts to the cell the test looks at, the far side's between: two more buckets of lava, STAGED (no lava in
                    // the scene to refill from).
                    inventory.setStack(10, new ItemStack(Items.LAVA_BUCKET));
                    inventory.setStack(11, new ItemStack(Items.LAVA_BUCKET));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At its start: at "
                        + f.player().getBlockPos().subtract(o).toShortString()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                })
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), within("The player died; " + seen));
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    String at = player.getBlockPos().subtract(o).toShortString();
                    var held = f.runtime.campaignForTest(f.id).portalSiteForTest();
                    if (watched[0]++ % 100 == 0) seen.append(watched[0]).append(": ").append(progress.replaceAll("^.* - ", "")).append(" @ ").append(at).append("; ");
                    if (verdict[0] == null && held != site) {
                        verdict[0] = within("It gave the frame site up at " + at + " after " + watched[0] + " ticks: " + seen + " now " + progress);
                    }
                    context.assertTrue(verdict[0] == null, String.valueOf(verdict[0]));
                    context.assertTrue(watched[0] <= BUDGET || world.getBlockState(next).isOf(Blocks.OBSIDIAN),
                            within("The next cell not cast after " + BUDGET + " ticks: " + seen + " now " + progress + " @ " + at));
                    context.assertTrue(world.getBlockState(next).isOf(Blocks.OBSIDIAN), "Not cast yet");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("Cast mould face ({}): the next cell cast after {} ticks; {}", name, watched[0], seen);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
