package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.PortalRunPlanner;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player deep down with its last pickaxe and no wood goes up for wood, and the time it spends
 * climbing to the trees is not counted as time spent looking for them.
 *
 * Technical, STAGED (F-25c4cr2), after e40c10's Kindred on 31102026 (main `5de0ed68`): its iron pickaxe broke at Y=-14
 * on the cast's descent, it made a stone pickaxe from its last sticks, and the reserve turn sent it up for wood; it
 * climbed its staircase from "depth 53 from its way in", and at Y=15, 41 seconds in, "found no wood for its reserve in
 * 2401 ticks; set aside for this descent, on to the lava", no wood search made. Staged: a ridge of stone raised clear of
 * the world's floor, deepslate in its lower part, open ground on top under the sky with oak trees on it; its way in an open stair from a top cell
 * under the sky down {@value #DEPTH}, then a winding passage at its foot, recorded as its trail, so its way up is the
 * staircase first, as Kindred's was; the heading its staircase digs along set along the ridge, toward the trees. The
 * depth {@value #DEPTH}, not 50: a fresh stone pickaxe digs 131 blocks, a staircase about three a step, and at 50 it
 * would break on the way up (another scene). The kit the reserve-bound fixture gives: a fresh stone pickaxe and a stone
 * sword, a water bucket and an empty one, cobblestone, two iron ingots, bread, an iron chestplate and a shield; no
 * sticks, planks or logs, no lava seen. Daylight held. Passes when it holds a log before the reserve is set aside: no
 * step of the cast shown before its first log. Fails when the cast's step is shown before it holds a log, or no log
 * within the limit. The staging check: the reserve turn shown first.
 */
public final class NativeReserveClimbGameTests implements FabricGameTest {
    /** How far its way in comes down from open sky to the passage's floor. */
    static final int DEPTH = 40;
    /** The ridge's reach west of the stair's top (where the staircase up comes out) and east of it (the stair down). */
    static final int WEST = 52, EAST = DEPTH + 6, HALF = 6;
    /**
     * The climb's first {@value #DEEPSLATE} layers are deepslate, as Kindred's from Y=-14 was below Y=0: in stone alone a
     * climb of {@value #DEPTH} took about 2,350 ticks on main (the fixture's first run on `750ec7a6`), under the bound.
     */
    static final int DEEPSLATE = 20;
    /** Ticks it waits once the ground is set, for the sky light to settle. */
    static final int SETTLE = 60;

    /**
     * The test's limit, and the tick its runtime is stopped at: the same. Staging correction: the fixture's runtime was
     * stopped at the fixture default's 8,000 ticks, under its 12,000-tick limit, and a slow run on F-25c4cr3's branch ran
     * past it and failed on "Its panel and body", not on its criteria.
     */
    static final int LIMIT = 12_000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "reserveClimb", tickLimit = LIMIT)
    public void deepDownForWoodItsClimbIsNotCountedAsSearchAndItCutsALog(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LIMIT);
        BlockPos[] top = new BlockPos[1];
        List<BlockPos> way = new ArrayList<>();
        long[] built = {-1}, started = {-1};
        boolean[] reserveFirst = {false};
        String[] setAside = {null};
        StringBuilder steps = new StringBuilder();
        String[] lastStep = {""};
        int[] highest = {Integer.MIN_VALUE};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Delver"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null && f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // e: the stair's top cell, on the ridge's top under open sky; the ridge's stone from DEPTH + 6 below it.
                    BlockPos e = top[0] = f.player().getBlockPos().up(DEPTH + 16).toImmutable();
                    BlockPos low = e.add(-WEST, -DEPTH - 6, -HALF), high = e.add(EAST, 12, HALF);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos cell : BlockPos.iterate(low, high)) {
                        var rock = cell.getY() < e.getY() - DEPTH + DEEPSLATE ? Blocks.DEEPSLATE.getDefaultState() : Blocks.STONE.getDefaultState();
                        world.setBlockState(cell, cell.getY() < e.getY() ? rock : Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    // Its stair down, east along z = 0: feet at (x, -x), three cells clear over each.
                    for (int x = 1; x <= DEPTH; x++) for (int y = -x; y <= -x + 2; y++) world.setBlockState(e.add(x, y, 0), Blocks.AIR.getDefaultState());
                    // The passage at its foot, two high: x 0 to DEPTH, z -2 to 0.
                    for (int x = 0; x <= DEPTH; x++) for (int z = -2; z <= 0; z++) for (int y = -DEPTH; y <= -DEPTH + 1; y++)
                        world.setBlockState(e.add(x, y, z), Blocks.AIR.getDefaultState());
                    // Its way in: the top, the stair, then the passage winding west, east and west again to (0, -2).
                    way.add(e);
                    for (int x = 1; x <= DEPTH; x++) way.add(e.add(x, -x, 0));
                    for (int x = DEPTH - 1; x >= 0; x--) way.add(e.add(x, -DEPTH, 0));
                    for (int x = 0; x <= DEPTH; x++) way.add(e.add(x, -DEPTH, -1));
                    for (int x = DEPTH; x >= 0; x--) way.add(e.add(x, -DEPTH, -2));
                    // Oak trees on top past where a staircase west from (0, -2) comes out, and one beside it.
                    for (BlockPos foot : List.of(e.add(-WEST + 6, 0, -3), e.add(-WEST + 6, 0, 3), e.add(-WEST + 12, 0, 4))) tree(world, foot);
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = way.getLast();
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(2, new ItemStack(Items.WATER_BUCKET));
                    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 30));
                    inventory.setStack(4, new ItemStack(Items.IRON_INGOT, 2));
                    inventory.setStack(5, new ItemStack(Items.BREAD, 16));
                    inventory.setStack(6, new ItemStack(Items.BUCKET));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    world.setTimeOfDay(1_000);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.knowledge().scan(player);
                    started[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // STAGED: its way in as its trail, and its digs heading west along the ridge, toward the trees.
                    campaign.wayInForTest(feet, way);
                    campaign.groundStoodInForTest(feet, feet, Direction.WEST);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1_000);
                    var bots = f.runtime.panelBots(Actor.console());
                    var player = f.player();
                    context.assertTrue(!bots.isEmpty() && player != null && player.isAlive(), "Its panel and body");
                    String progress = bots.getFirst().goalProgress();
                    long at = context.getTick() - started[0];
                    highest[0] = Math.max(highest[0], player.getBlockY() - top[0].getY());
                    if (!progress.equals(lastStep[0])) {
                        lastStep[0] = progress;
                        steps.append(" @").append(at).append(" y").append(player.getBlockY() - top[0].getY()).append(" ").append(progress).append(";");
                    }
                    reserveFirst[0] |= progress.contains(PortalRunPlanner.RESERVE_WHY);
                    int logs = 0;
                    for (int slot = 0; slot < player.getInventory().size(); slot++) {
                        ItemStack stack = player.getInventory().getStack(slot);
                        if (stack.isIn(ItemTags.LOGS)) logs += stack.getCount();
                    }
                    if (logs == 0 && setAside[0] == null && progress.contains("Cast the portal frame from lava and water")) {
                        setAside[0] = "set aside at " + at + " ticks, " + (player.getBlockY() - top[0].getY()) + " from the top";
                    }
                    String tail = steps.length() > 1200 ? "..." + steps.substring(steps.length() - 1200) : steps.toString();
                    context.assertTrue(logs > 0 || setAside[0] != null, "A log, or the reserve set aside; highest "
                            + highest[0] + " from the top: " + tail);
                    if (logs > 0) KindredMod.LOGGER.info("Reserve climb: a log after {} ticks; {}", at, tail);
                })
                .createAndAdd(() -> {
                    String tail = steps.length() > 1200 ? "..." + steps.substring(steps.length() - 1200) : steps.toString();
                    context.assertTrue(reserveFirst[0], "Up for wood first, as staged: " + tail);
                    context.assertTrue(setAside[0] == null, "A log before the reserve was set aside, not " + setAside[0] + ": " + tail);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** An oak: five logs and persistent leaves round its top. */
    private static void tree(net.minecraft.server.world.ServerWorld world, BlockPos foot) {
        var leaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 3; y <= 5; y++) {
            if (Math.abs(x) + Math.abs(z) <= (y == 5 ? 1 : 3)) world.setBlockState(foot.add(x, y, z), leaves);
        }
        for (int y = 0; y < 5; y++) world.setBlockState(foot.up(y), Blocks.OAK_LOG.getDefaultState());
    }
}
