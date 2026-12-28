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
        run(context, "Shorer", POOL_DEEP, UNDER_POOL, false, 5100);
    }

    /**
     * In plain terms: where the sea is deep right up to its shore, a player digs down to its portal from a few steps back from
     * the water, since at the water's edge every step down has the sea beside it.
     *
     * Technical: F-25c6k4b, STAGED and scaled from e40c13's 606 Kindred (build 2fc0e752). There the portal was at 285, -51,
     * -126, the sea 13 to 26 deep to within two blocks of the shore; its start, the nearest dry cell, was the waterline, all four
     * sides refused, for the sea or for want of a tool, in each of three tries, and it was by there to the run's end. Here a
     * sheer sea {@link #SEA_DEEP} deep with a spit one wide run {@link #SPIT} out into it, its tip the nearest dry cell, and the
     * portal {@link #UNDER_SEA} below. Its goal begins inland, so it has stood back from the water, and it swims out by the spit.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dryStartDeepSea", tickLimit = SEA_WATCH + 200)
    public void byASeaDeepToItsShoreItDigsFromAFewStepsBack(TestContext context) {
        run(context, "Backer", SEA_DEEP, UNDER_SEA, false, SEA_WATCH);
    }

    /**
     * In plain terms: on its way back to the shore to dig down to its portal, a player does not go off for gravel it sees there.
     *
     * Technical: F-25c6k4b's other half, from the same player: seven of its 12 walks back were left for gravel for flint, and
     * it was in the sea over the portal again after each. The first scene, whose shore the dig is begun from without this change,
     * so that only the errand can stop it; gravel along the shore, flint wanted for the End fight. Fails if a walk back is left for it; void, neither
     * a pass nor a miss, if it never set out on one.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "dryStartGravel", tickLimit = 5200)
    public void onItsWayBackToTheShoreItTakesUpNoErrand(TestContext context) {
        run(context, "Errander", POOL_DEEP, UNDER_POOL, true, 5100);
    }

    /** The sea's depth, sheer from its shore; the portal's foot below its surface; the watch; the spit; and how far past the pool's edge its goal begins. */
    private static final int SEA_DEEP = 18, UNDER_SEA = 60, SEA_WATCH = 9000, SPIT = 4, INLAND = 14;

    private static void run(TestContext context, String name, int deep, int under, boolean gravel, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch);
        java.util.List<String> left = new java.util.ArrayList<>();
        boolean[] back = {false}, walked = {false};
        boolean sea = deep > POOL_DEEP;
        int from = sea ? INLAND : 7;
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
                    pool(context, o, deep, under);
                    BlockPos frame = o.add(0, -under - 1, -1);
                    NativeSealedPortalGameTests.litFrame(context.getWorld(), frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(POOL + from, 0, 0), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(POOL + from, 0, 0)), "On the shore"))
                .createAndAdd(() -> context.assertTrue(sea || f.runtime.nativeGoto(f.source, f.id, origin[0].add(POOL + 1, 0, 0), 0.4) == 1, "Its walk to the shoreline"))
                .createAndAdd(() -> context.assertTrue(sea || f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(POOL + 1, 0, 0))
                        && f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("IDLE"), "At the shoreline by its own walk"))
                .createAndAdd(() -> {
                    if (!sea) return;
                    // STAGED: it came ashore by the spit's tip, kept as a plan of its own there would keep it (F-22c227). A cell is kept only as it plans, and
                    // on its way out it is off the tip in four or five ticks, now and then between two plans.
                    BlockPos tip = origin[0].add(POOL + 1, 0, 0);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.wayInForTest(f.player().getBlockPos(), java.util.List.of(tip));
                    campaign.waterItWasIn().note(context.getWorld().getRegistryKey(), NativeNavigator.cell(tip), false, true);
                })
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
                                .filter(c -> Math.max(Math.abs(c.getX()), Math.abs(c.getZ())) > POOL && (!sea || c.getZ() == 0 || c.getX() > POOL + SPIT)).mapToDouble(c -> Math.hypot(c.getX(), c.getZ())).min().orElse(99);
                        // Gravel on the shore's top once it is out over the water, off its way in, in its sight as it swims back: laid
                        // before, it took the whole of it for flint first, and the watch went on that.
                        if (gravel) for (int x = POOL + 1; x <= POOL + 4; x++) for (int z = 4; z <= 6; z++) for (int side : new int[] {-1, 1}) {
                            context.getWorld().setBlockState(origin[0].add(x, -1, side * z), Blocks.GRAVEL.getDefaultState());
                        }
                        KindredMod.LOGGER.info("STAGING {}: nearest dry cell stood in {} across", name, String.format(java.util.Locale.ROOT, "%.1f", dry[0]));
                    }
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    // Its walk back under way, then an errand's step in its place: left for it.
                    if (gravel && back[0] && goal.contains("flint")) left.add(ticks[0] + ": " + goal);
                    back[0] = goal.contains("Back to dry ground to dig down");
                    walked[0] |= back[0];
                    context.assertTrue(left.isEmpty(), "Its walk back left for an errand, " + left);
                    if (ticks[0]++ % 500 == 0 && !through) {
                        trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ')
                                .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    }
                    if (gravel && ticks[0] == watch - 100 && !walked[0]) KindredMod.LOGGER.info("VOID {}: it never set out back to the shore", name);
                    context.assertTrue(ticks[0] <= watch && (through || at.getY() <= -under + 1),
                            "Dug down to the portal's level, " + under + " under the pool: at " + at.toShortString() + ", nearest its column "
                                    + String.format(java.util.Locale.ROOT, "%.1f", nearest[0]) + "; trace " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("DRYSTART {} at the portal's level in {} ticks", name, ticks[0]);
                    if (gravel && !walked[0]) KindredMod.LOGGER.info("VOID {}: it never set out back to the shore", name);
                    context.assertTrue(!gravel || walked[0], "VOID: it never set out back to the shore, so nothing was tested");
                    context.assertTrue(dry[0] == POOL + 1, "STAGING: the shoreline its nearest dry cell, not " + dry[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The pool over solid stone, round {@code o}: dry ground from {@link #POOL} + 1 out, the portal's tight chamber under its middle. */
    private static void pool(TestContext context, BlockPos o, int deep, int under) {
        var world = context.getWorld();
        boolean sea = deep > POOL_DEEP;
        // The sea's scene is wide to the east and along the shore: the way down from there runs beside the sea till it is under it.
        int out = POOL + (sea ? 3 : 9), east = POOL + (sea ? 21 : 9), along = sea ? POOL + 20 : out, floor = -under - 1, shore = sea ? POOL + SPIT : POOL;
        FixtureGround.keep(context, o.add(-out, floor - 2, -along), o.add(east, 4, along));
        for (int x = -out; x <= east; x++) for (int z = -along; z <= along; z++) for (int y = floor - 2; y <= 4; y++) {
            boolean spit = sea && z == 0 && x > POOL;
            boolean water = x >= -POOL && x <= shore && Math.abs(z) <= (sea ? along : POOL) && y >= -deep && !spit;
            world.setBlockState(o.add(x, y, z), (y >= 0 ? Blocks.AIR : water ? Blocks.WATER : Blocks.STONE).getDefaultState(),
                    net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 2; z++) for (int y = floor; y <= floor + 4; y++) {
            world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
        }
    }
}
