package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * The last blocks into a portal it has dug down to (F-25c6k18).
 *
 * In plain terms: a player that has dug down to its portal's level goes on into it, rather than giving up on the way in
 * while it is in the middle of a jump and climbing about beside it.
 *
 * Technical: e40c12's seed 20261030, the recorded ground of {@link NativeDeepWalkGameTests}. STAGED: the player in a cell cut
 * for it some 31 over the portal, where the second digs of F-25c6k5's end-to-end runs began, with two iron picks, by day. Its
 * dig is its own. Judged from the tick it is first a block or less over the portal's foot to the tick it is through:
 * {@value #IN_WITHIN} at most. The two far starts' digs end 5.7 off, their way in a step up first; the two near ones are the guard.
 *
 * Its ground is recorded again from the run's own kept world, {@value #WIDER} wider on each side: a dig that went aside from a danger
 * (F-25c6k20) came to the old box's edge 18 to 21 off, and one player drowned in the water running down outside it.
 */
public final class NativeWayInGameTests implements FabricGameTest {
    private static final int IN_WITHIN = 600, WATCH = 8000, WIDER = 16;
    private static final String BOX = "/fixtures/e40c12-20261030-way-in";

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wayInFar", tickLimit = WATCH + 200)
    public void fromTheFarSideItMakesItsWayInAtOnce(TestContext context) { run(context, "Wayfar", new BlockPos(-161, -19, -116)); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wayInWest", tickLimit = WATCH + 200)
    public void fromTheOtherFarStartItMakesItsWayInAtOnce(TestContext context) { run(context, "Waywest", new BlockPos(-158, -19, -119)); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wayInNear", tickLimit = WATCH + 200)
    public void fromTheNearSideItStillGetsIn(TestContext context) { run(context, "Waynear", new BlockPos(-153, -18, -112)); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wayInEast", tickLimit = WATCH + 200)
    public void fromTheOtherNearStartItStillGetsIn(TestContext context) { run(context, "Wayeast", new BlockPos(-153, -19, -113)); }

    private static void run(TestContext context, String name, BlockPos start) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 100);
        BlockPos[] portal = new BlockPos[1];
        int[] ticks = new int[1], level = {-1};
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos p = f.player().getBlockPos();
                    // Far off the test grid, as the boat's sea is, the run's own heights kept.
                    BlockPos shift = new BlockPos((p.getX() >> 4 << 4) + 4000 - NativeDeepWalkGameTests.X0, 0, (p.getZ() >> 4 << 4) + 137);
                    NativeDeepWalkGameTests.layCave(context, shift, BOX, WIDER);
                    BlockPos at = start.add(shift);
                    for (BlockPos cell : new BlockPos[] {at, at.up()}) context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
                    portal[0] = NativeDeepWalkGameTests.PORTAL.add(shift);
                    BlockPos frame = portal[0].west().down();
                    NativeDeepWalkGameTests.stand(context, f, at, new PortalRunCampaign.PortalSite(frame, Direction.EAST, Direction.NORTH, frame.east().south()));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not in by the watch's end: at its level at tick " + level[0] + "; from the portal " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(portal[0]);
                    ticks[0]++;
                    if (level[0] < 0 && !through && at.getY() <= 1) level[0] = ticks[0];
                    if (level[0] >= 0 && (ticks[0] - level[0]) % 100 == 0 && trace.length() < 3000) trace.append(ticks[0] - level[0]).append(": ").append(at.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(through && level[0] >= 0, "Into the portal: at its level at tick " + level[0] + ", now " + ticks[0] + "; from the portal " + trace);
                })
                .createAndAdd(() -> KindredMod.LOGGER.info("WAYIN {} in {} ticks after it came to its level (tick {})", name, ticks[0] - level[0], level[0]))
                .createAndAdd(() -> {
                    context.assertTrue(ticks[0] - level[0] <= IN_WITHIN, "In within " + IN_WITHIN + " ticks of coming to its level: " + (ticks[0] - level[0]) + "; from the portal " + trace);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
