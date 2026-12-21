package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.HashSet;

/**
 * In plain terms: gathering the stone for its Nether trip from ground where stone lies only under three of dirt, a player
 * digs so that it can always walk back up to open sky, never breaks the crafting table it set down, and then makes its spare
 * pickaxe and a sword at that table.
 *
 * Technical: F-25c6q5 (and F-25c6q4), from the classes x3 and x6 under load (runs 50829558536, 50833659926: Rearm red in 3
 * of 9 rounds): the trip's 48-block stone gather ate down round its feet into a closed, roofed pit and shaft beside its table,
 * then looped on "Make a way to the portal" (A) or jumped down its own shaft after a climb began (B); and once it broke its
 * own table from under its feet clearing the way to the stone below (F-25c6q4). STAGED, the start and not the failure: grass
 * over three dirt over twelve stone, its own crafting table set down beside it (registered as its own, as one it placed),
 * the End goal with its portal lit and adopted, one stone pickaxe, sticks and bread, no sword: the trip's next steps are the
 * stone gather, then a spare pickaxe and a sword at its table. Passes, within 6000 ticks, when (1) it holds two stone
 * pickaxes and a stone sword; (2) its table stands where it was set and it never held a crafting table; and (3) at every
 * sample, every 20 ticks from the goal's start, a walk from its feet reaches a stand open to the sky at or above the
 * platform's surface: the fixture's own
 * search, not the fix's predicate (a step up of one with two clear over it, level, or down by at most three onto a stand;
 * at most 4,096 nodes).
 */
public final class NativeGatherWayUpGameTests implements FabricGameTest {
    /** The search's node budget: past it with no open stand found, the sample has no way up. */
    static final int NODES = 4096;

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "stopped" : bots.getFirst().goalProgress();
    }

    private static boolean solid(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).blocksMovement();
    }

    private static boolean clear(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return !state.blocksMovement() && state.getFluidState().isEmpty();
    }

    private static boolean stand(ServerWorld world, BlockPos feet) {
        return solid(world, feet.down()) && clear(world, feet) && clear(world, feet.up());
    }

    /**
     * Nodes used to reach a stand open to the sky at or above {@code surface} (the platform's grass top plus one, known to the
     * fixture) from {@code feet}, or the negated count when none was reached within the budget. At or above the surface: the
     * floor of a pit or shaft dug open is open to the sky too, and is no way back up. The fixture's own search: no code of
     * the player's is read.
     */
    static int wayUp(ServerWorld world, BlockPos feet, int surface) {
        var seen = new HashSet<Long>();
        var open = new ArrayDeque<BlockPos>();
        open.add(feet);
        seen.add(feet.asLong());
        int nodes = 0;
        while (!open.isEmpty() && nodes < NODES) {
            BlockPos at = open.poll();
            nodes++;
            if (at.getY() >= surface && stand(world, at) && world.isSkyVisible(at.up())) return nodes;
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos level = at.offset(side);
                BlockPos next = null;
                if (stand(world, level)) {
                    next = level;
                } else if (stand(world, level.up()) && clear(world, at.up(2))) {
                    next = level.up();
                } else if (clear(world, level) && clear(world, level.up())) {
                    for (int d = 1; d <= 3 && next == null; d++) {
                        if (stand(world, level.down(d))) next = level.down(d);
                        else if (solid(world, level.down(d))) break;
                    }
                }
                if (next != null && seen.add(next.asLong())) open.add(next);
            }
        }
        return -nodes;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "gatherWayUp", tickLimit = 6000)
    public void gatheringStoneUnderDirtItKeepsAWayUpAndItsTable(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] table = new BlockPos[1];
        int[] surface = new int[1];
        String[] enclosed = new String[1];
        String[] tableLost = new String[1];
        // Far back, not Long.MIN_VALUE: now minus that overflowed, and no sample was ever taken (main x10, run 50837884869, void).
        long[] lastSample = {-1_000_000L};
        int[] samples = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Gatherer"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Real ground's order, on a platform clear of the flat world: twelve of stone, three of dirt, grass, air.
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-2, 1, -2)), context.getAbsolutePos(new BlockPos(24, 26, 14)));
                    for (int x = -2; x <= 24; x++) for (int z = -2; z <= 14; z++) {
                        for (int y = 1; y <= 12; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.STONE.getDefaultState());
                        for (int y = 13; y <= 15; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.DIRT.getDefaultState());
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, 16, z)), Blocks.GRASS_BLOCK.getDefaultState());
                        for (int y = 17; y <= 26; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // The surface's stands: on the grass top, y 16, so feet at y 17 (a fixture known value, not read from the world).
                    surface[0] = context.getAbsolutePos(new BlockPos(0, 17, 0)).getY();
                    // Its own crafting table, set down beside where it stands.
                    table[0] = context.getAbsolutePos(new BlockPos(8, 17, 6));
                    world.setBlockState(table[0], Blocks.CRAFTING_TABLE.getDefaultState());
                    // Its own portal, lit, at the platform's east end.
                    BlockPos base = context.getAbsolutePos(new BlockPos(20, 17, 4));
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
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.portalSiteForTest(new PortalRunCampaign.PortalSite(base, Direction.SOUTH, Direction.EAST, base.south(1).west(1)));
                    // STAGED: its own table, as one it set down itself (q's case: it crafted and placed it).
                    campaign.placedWorkstation(table[0]);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(6, 17, 6));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    // STAGED: one stone pickaxe (its spare the step after the stone), sticks, bread; no sword, no stone.
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STICK, 8));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body in the world: " + progress(f));
                    // (3) Every 20 ticks: a walk from its feet to a stand open to the sky, by the fixture's own search.
                    long now = world.getTime();
                    if (enclosed[0] == null && now - lastSample[0] >= 20 && player.getServerWorld() == world) {
                        lastSample[0] = now;
                        samples[0]++;
                        int nodes = wayUp(world, player.getBlockPos(), surface[0]);
                        if (nodes < 0) {
                            enclosed[0] = "no walk up to open sky at sample " + samples[0] + ", tick " + now + ", at "
                                    + player.getBlockPos().subtract(table[0]).toShortString() + " from its table, after " + (-nodes)
                                    + " nodes - " + progress(f);
                        }
                    }
                    context.assertTrue(enclosed[0] == null, "Always a way up: " + enclosed[0]);
                    // (2) Its table where it was set, never held: the first pass that sees otherwise fails the test for good.
                    if (tableLost[0] == null && (!world.getBlockState(table[0]).isOf(Blocks.CRAFTING_TABLE)
                            || player.getInventory().count(Items.CRAFTING_TABLE) > 0)) {
                        tableLost[0] = "at tick " + now + ": " + world.getBlockState(table[0]) + " where it was set, "
                                + player.getInventory().count(Items.CRAFTING_TABLE) + " held, at "
                                + player.getBlockPos().subtract(table[0]).toShortString() + " from it - " + progress(f);
                    }
                    context.assertTrue(tableLost[0] == null, "Its table where it set it, never taken up: " + tableLost[0]);
                    // (1) Its spare pickaxe and a sword, made at that table.
                    int picks = player.getInventory().count(Items.STONE_PICKAXE), swords = player.getInventory().count(Items.STONE_SWORD);
                    context.assertTrue(picks >= 2 && swords >= 1, "Its spare pickaxe and a sword: " + picks + " stone pickaxes, "
                            + swords + " stone swords, " + samples[0] + " samples with a way up - " + progress(f));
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
