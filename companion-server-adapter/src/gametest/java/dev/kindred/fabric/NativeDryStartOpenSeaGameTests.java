package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Out over its portal on an open sea, a player knows it is in the water (F-25c6k21). */
public final class NativeDryStartOpenSeaGameTests implements FabricGameTest {
    /** The shore, this far from the portal's column; the sea's reach beyond it and along the shore; the land's. */
    private static final int SHORE = 40, BEYOND = 32, ALONG = 56, LAND = 14;
    /** The sea's depth, sheer from its shore; the portal's foot below its surface; and the watch, too short for a stuck spell first. */
    private static final int DEEP = 10, UNDER = 60, WATCH = 6000, IN_CHUNK = 14;

    /**
     * In plain terms: a player that swims out over its portal on an open sea finds it cannot dig in the water and goes straight
     * back to the shore to dig from there, rather than after three minutes stuck over it.
     *
     * Technical: F-25c6k21. What a player sees is swept at a bounded number of sight lines a tick, one for each block of water
     * at the surface, so over an open sea it comes within the dig's ring of the portal before the column it floats in is among
     * those seen as water. That column then counted as dry ground it had stood on by the portal: no start was chosen, the dig
     * was refused twice in the sea within a second, and nothing more was asked until its stuck spell 3,600 ticks on. STAGED:
     * an open sea {@value #DEEP} deep, the portal {@value #UNDER} under it and {@value #SHORE} from a straight shore, which can
     * be dug from as it is; its goal begun a few blocks inland. Nothing stages what it has seen. Passes at the portal's level,
     * or through, in {@value #WATCH} ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dryStartOpenSea", tickLimit = WATCH + 200)
    public void outOverItsPortalOnAnOpenSeaItGoesStraightBackToTheShore(TestContext context) {
        run(context, "Seafarer", false);
    }

    /**
     * In plain terms: a player that has stood on dry ground right by its portal's column is not sent back to a further shore.
     *
     * Technical: F-25c6k21's guard. The same sea with a causeway one wide to {@value #TIP} from the portal's column, inside the
     * dig's ring: walked along, its cells are dry ground it stood on by the portal, and no such start is chosen, as before. The
     * watch takes in the stuck spell, after which it is asked again with the player in the water.
     *
     * Since F-25c6k24 its dig, refused for water on all four sides there, is begun again from well clear of the water, and gets it
     * down. The goal's words for that walk are the same, and by them this guard was red in 10 of 10 on that branch. So it asks the
     * player whose start it is, and asks for more than before: at the portal's level within the watch, which main never was. The
     * choice is made afloat only, and its dig is now begun and refused from the causeway first; so STAGED: once it has noted the shore
     * it began on, it has stood on the causeway {@value #STOOD} from the column, when no way to the portal had failed it yet and no dig is begun, and
     * was set back ashore; and as it comes along the causeway, {@value #SET_OFF} from the column and short of the ring, it is set in the
     * water {@value #AFLOAT} from it. That the choice was asked is part of the staging. Set afloat only once in the ring, it had begun
     * its dig from the causeway in the same tick in 11 of 40, and the choice was never asked.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dryStartCauseway", tickLimit = WATCH + 200)
    public void havingStoodOnDryGroundByItsPortalItIsNotSentBackToAFurtherShore(TestContext context) {
        run(context, "Causeway", true);
    }

    private static final int TIP = 8, AFLOAT = 4, STOOD = 10, SET_OFF = 16;

    private static void run(TestContext context, String name, boolean causeway) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        boolean[] stood = {false}, afloat = {false}, put = {false}, ashore = {false}, set = {false};
        int[] asked = new int[1];
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], over = {-1}, back = {-1}, level = {-1};
        StringBuilder trace = new StringBuilder();
        BlockPos begin = new BlockPos(SHORE + 6, 0, 0);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Far off the test grid: its chunks are let go at the end, and the grid's own must not be.
                    // Its portal's column at one place in its chunk, as ground is looked over a chunk at a time: at some places
                    // the water by the ring has been seen by then, at others not.
                    BlockPos any = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 100, 0);
                    BlockPos o = origin[0] = new BlockPos((any.getX() & ~15) + IN_CHUNK, any.getY(), (any.getZ() & ~15) + IN_CHUNK).toImmutable();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS, floor = -UNDER - 1;
                    for (int x = o.getX() - BEYOND - 1 >> 4; x <= o.getX() + SHORE + LAND >> 4; x++) for (int z = o.getZ() - ALONG - 1 >> 4; z <= o.getZ() + ALONG + 1 >> 4; z++) world.setChunkForced(x, z, true);
                    BlockPos low = o.add(-BEYOND - 1, floor - 2, -ALONG - 1), high = o.add(SHORE + LAND, 4, ALONG + 1);
                    FixtureGround.whenDone(context, () -> {
                        for (BlockPos p : BlockPos.iterate(low, high)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    for (BlockPos p : BlockPos.iterate(low, o.add(SHORE + LAND, -1, ALONG + 1))) {
                        int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                        boolean sea = x >= -BEYOND && x < SHORE && Math.abs(z) <= ALONG && y >= -DEEP && !(causeway && z == 0 && x >= TIP);
                        world.setBlockState(p, (sea ? Blocks.WATER : Blocks.STONE).getDefaultState(), quiet);
                    }
                    for (int x = -1; x <= 1; x++) for (int z = -1; z <= 2; z++) for (int y = floor; y <= floor + 4; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    BlockPos frame = o.add(0, floor, -1);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(begin), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(begin)), "On the shore"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not at the portal's level by the watch's end: over it at " + over[0] + ", going back at " + back[0] + "; " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (over[0] < 0 && !through && Math.hypot(at.getX(), at.getZ()) <= StrongholdLeg.PORTAL_BELOW_ACROSS) over[0] = ticks[0];
                    if (back[0] < 0 && (causeway ? f.runtime.campaignForTest(f.id).stronghold().dryStartOfItsOwnForTest() : goal.contains("Back to dry ground to dig down"))) back[0] = ticks[0];
                    if (level[0] < 0 && (through || at.getY() <= -UNDER + 1)) level[0] = ticks[0];
                    // STAGING: it did stand on the causeway within the ring, and was in the water within it after.
                    boolean ring = !through && Math.hypot(at.getX(), at.getZ()) <= StrongholdLeg.PORTAL_BELOW_ACROSS;
                    BlockPos tip = origin[0].add(STOOD, 0, 0);
                    // Not before it has noted the shore as dry ground it stood on: moved in its first tick it knew of none, and swam out to sea.
                    if (causeway && !put[0]) {
                        BlockPos shore = origin[0].add(begin);
                        put[0] = f.runtime.campaignForTest(f.id).waterItWasIn().stoodDry(NativeNavigator.cell(shore));
                        BlockPos to = put[0] ? tip : shore;
                        if (put[0] || !player.getBlockPos().equals(shore)) player.teleport(player.getServerWorld(), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, player.getYaw(), player.getPitch());
                    }
                    stood[0] |= ring && player.isOnGround() && !player.isTouchingWater() && f.runtime.campaignForTest(f.id).stoodForTest().contains(tip);
                    afloat[0] |= ring && stood[0] && player.isTouchingWater();
                    if (causeway && stood[0] && !ashore[0]) {
                        ashore[0] = true;
                        BlockPos shore = origin[0].add(begin);
                        player.teleport(player.getServerWorld(), shore.getX() + 0.5, shore.getY(), shore.getZ() + 0.5, player.getYaw(), player.getPitch());
                    } else if (causeway && ashore[0] && !set[0] && at.getX() <= SET_OFF) {
                        set[0] = true;
                        BlockPos sea = origin[0].add(AFLOAT, -1, 0);
                        player.teleport(player.getServerWorld(), sea.getX() + 0.5, sea.getY(), sea.getZ() + 0.5, player.getYaw(), player.getPitch());
                    }
                    asked[0] = f.runtime.campaignForTest(f.id).stronghold().dryStartAskedForTest();
                    if (ticks[0]++ % 500 == 0 && !through) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ').append(goal).append("; ");
                    if (causeway) {
                        context.assertTrue(back[0] < 0, "Sent back to a further shore at " + back[0] + "; " + trace);
                        context.assertTrue(ticks[0] >= WATCH - 50, "Watched; at the portal's level at " + level[0] + "; " + trace);
                        return;
                    }
                    context.assertTrue(ticks[0] <= WATCH && (through || at.getY() <= -UNDER + 1), "At the portal's level, " + UNDER + " under the sea, in " + WATCH + " ticks: over it at "
                            + over[0] + ", going back at " + back[0] + "; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("OPENSEA {} {} in {} ticks, over it at {}, going back at {}; stood dry in the ring {}, afloat in it after {}; first at the portal's level at {}; a start asked for {} times", name,
                            causeway ? "watched" : "at the portal's level", ticks[0], over[0], back[0], stood[0], afloat[0], level[0], asked[0]);
                    context.assertTrue(level[0] >= 0, "At the portal's level, " + UNDER + " under the sea, in " + (WATCH - 50) + " ticks; " + trace);
                    context.assertTrue(!causeway || stood[0] && afloat[0] && asked[0] > 0, "STAGING: dry ground stood on in the ring " + stood[0] + ", then afloat in it " + afloat[0]
                            + ", a start asked for " + asked[0] + " times");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
