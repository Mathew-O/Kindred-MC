package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** A lit portal deep under wide water, dug down to from the shore (F-25c6k4). */
public final class NativeDryStartGameTests implements FabricGameTest {
    /** The pool's half width: every column within 16 across of the portal's is water at the surface (F-25c6k4). */
    private static final int POOL = 17;
    /** The portal's foot below the shore's feet: more than the shore is across, as 101's 112 is than its 34 (F-25c6k4). */
    private static final int UNDER_POOL = 32;
    /** The pool's depth. */
    private static final int POOL_DEEP = 3;

    /**
     * In plain terms: a player whose lit portal lies deep under a wide pool swims out over it, finds no way to dig down in
     * the water, goes back to the shore it came from and digs its way down from there.
     *
     * Technical: F-25c6k4, STAGED and scaled from e40c12's seed 101 Kindred (build 6927f5d8). There the portal was at
     * -404, -50, -24, 112 below the sea's surface, the shore about 34 across: respawned, it came over land, swam out, and
     * had its dig down refused twice over the portal's column ("liquid under the step") and given up; it walked to the
     * portal and made ways to it for the rest of the run. Here the pool's shore is {@link #POOL} + 1 across, the portal
     * {@link #UNDER_POOL} below, sealed in stone. The player starts six back from the shore, walks
     * itself to the shoreline, and with its goal swims out from there: the shoreline is in its trail by its own walk and is
     * its nearest dry cell, where only the step inland can be dug at first, the water seen by its own sight, and nothing stages
     * the refusal. Passes once it stands at the portal's level or is across, within the watch.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "sealedPortalUnderPool", tickLimit = 5200)
    public void aLitPortalDeepUnderAPoolIsDugToFromTheShoreItCameFrom(TestContext context) {
        String name = "Shorer";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 5100);
        BlockPos[] origin = new BlockPos[1];
        StringBuilder trace = new StringBuilder();
        int[] ticks = new int[1];
        double[] nearest = {Double.MAX_VALUE};
        double[] dry = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // o: the feet's level over the pool's middle, the portal's column.
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).up(80).toImmutable();
                    pool(context, o);
                    BlockPos frame = o.add(0, -UNDER_POOL - 1, -1);
                    NativeSealedPortalGameTests.litFrame(context.getWorld(), frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(POOL + 7, 0, 0), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(POOL + 7, 0, 0)), "On the shore"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeGoto(f.source, f.id, origin[0].add(POOL + 1, 0, 0), 0.4) == 1, "Its walk to the shoreline"))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(POOL + 1, 0, 0))
                        && f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("IDLE"), "At the shoreline by its own walk"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body still there, " + ticks[0] + " ticks after the goal; trace " + trace);
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    if (!through) nearest[0] = Math.min(nearest[0], Math.hypot(at.getX(), at.getZ()));
                    // Its nearest dry cell stood in as it first comes within the dig's own ring: 18.0 is the shoreline.
                    if (!through && dry[0] < 0 && nearest[0] <= StrongholdLeg.PORTAL_BELOW_ACROSS) {
                        dry[0] = f.runtime.campaignForTest(f.id).stoodForTest().stream().map(c -> c.subtract(origin[0]))
                                .filter(c -> Math.max(Math.abs(c.getX()), Math.abs(c.getZ())) > POOL).mapToDouble(c -> Math.hypot(c.getX(), c.getZ())).min().orElse(99);
                        KindredMod.LOGGER.info("STAGING {}: nearest dry cell stood in {} across", name, String.format(java.util.Locale.ROOT, "%.1f", dry[0]));
                    }
                    if (ticks[0]++ % 500 == 0 && !through) {
                        trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ')
                                .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    }
                    context.assertTrue(through || at.getY() <= -UNDER_POOL + 1,
                            "Dug down to the portal's level, " + UNDER_POOL + " under the pool: at " + at.toShortString() + ", nearest its column "
                                    + String.format(java.util.Locale.ROOT, "%.1f", nearest[0]) + "; trace " + trace);
                })
                .createAndAdd(() -> {
                    context.assertTrue(dry[0] == POOL + 1, "STAGING: the shoreline its nearest dry cell, not " + dry[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The pool over solid stone, round {@code o}: dry ground from {@link #POOL} + 1 out, the portal's tight chamber under its middle. */
    private static void pool(TestContext context, BlockPos o) {
        var world = context.getWorld();
        int out = POOL + 9, floor = -UNDER_POOL - 1;
        FixtureGround.keep(context, o.add(-out, floor - 2, -out), o.add(out, 4, out));
        for (int x = -out; x <= out; x++) for (int z = -out; z <= out; z++) for (int y = floor - 2; y <= 4; y++) {
            boolean water = Math.max(Math.abs(x), Math.abs(z)) <= POOL && y >= -POOL_DEEP;
            world.setBlockState(o.add(x, y, z), (y >= 0 ? Blocks.AIR : water ? Blocks.WATER : Blocks.STONE).getDefaultState(),
                    net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 2; z++) for (int y = floor; y <= floor + 4; y++) {
            world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
    }
}
