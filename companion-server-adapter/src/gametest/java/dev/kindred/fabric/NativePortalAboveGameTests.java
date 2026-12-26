package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player whose own lit portal is above it, or one step up from where it stands, gets into it.
 *
 * Technical, STAGED (F-25c6r): e40c9 (main 94f945d9) 303 Sol cast and lit its portal at 05:00:18 (frame in the plane
 * x 76, its bottom row 76, 88, its interior 76, 89..91, -95..-94, moulds behind it at x 75) standing at 77, 88: the
 * interior's foot one step up. "Walk into the portal" was refused from that level four times before night ("No walkable
 * route toward 76, 89, -95"), then it dug in for the night beside it, a staircase down to 81, 84, and for its last 46
 * minutes stood 4 to 7 below and 3 to 5 across inside rock: 225 refused walks in, every "Make a way to the portal" a
 * partial plan of 2,500 positions, the dig down to a portal (F-25c6k) never offered for one above it. e40c10 pair 2
 * (main 5de0ed68) 303 again, stuck 23.8% of its run: the portal cast at x -211 (bottom row 71, interior -211, 72..74,
 * 62..63); "Walk into the portal" refused from -210, 71, 63, one step down in front ("No walkable route toward -211, 72,
 * 63"), then Kindred, Echo and Sol, dug in and made ways below it: most of their goal lines 5 to 7 below and 3 to 6
 * across from the portal's foot, 5 below the commonest depth (Upfive, below). That pit, set block for block from the kept
 * world (RUNNER 2's dump) with no more than Kindred held there, was gone through by main in about 130 ticks, 10 of 10
 * (diagnostic only, not registered: 354f0519 on claude/portal-climb-1221); the walk-in refusals there are not the
 * ground's alone.
 *
 * Staged in a sealed block of stone round the test's plot, a hundred up, every block kept and put back; the portal
 * walled round, handed over as the player's own (as NativeSealedPortalGameTests hands it); the End goal's crossing kit (64
 * cobblestone, stone pickaxes, bread); day, no mobs. The layouts:
 * <ul>
 *   <li>Above (A): a lit 4x5 frame along Z on the stone's surface, its bottom row in the floor (the interior's foot at the
 *   surface), and the player in a pocket one wide and two high in the stone {@code depth} below the portal's foot and
 *   {@code across} east of its front. Upfive (5 below, 4 east of the front: 5 across from the foot) is e40c10 303's.</li>
 *   <li>Raised (B): the frame stood on the floor as 303's was cast, so its interior's foot is one step up from the stand
 *   east of it, moulds of stone behind it; the player on that stand. B1 with open head room; B2 with a stone ceiling over
 *   the stand at its feet + 2.</li>
 * </ul>
 * Fails if it is not through to the Nether within {@value #WATCH} ticks of the goal starting.
 */
public final class NativePortalAboveGameTests implements FabricGameTest {
    /** Ticks it has to be through, once its goal starts. */
    static final int WATCH = 1200;
    /** How far up from the plot the block is built: clear of the plot's own ground. */
    static final int UP = 100;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD4A1", tickLimit = WATCH + 600)
    public void aboveFourOneAcross(TestContext context) { above(context, "Upfour", 4, 1); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD4A3", tickLimit = WATCH + 600)
    public void aboveFourThreeAcross(TestContext context) { above(context, "Upfourx", 4, 3); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD6A1", tickLimit = WATCH + 600)
    public void aboveSixOneAcross(TestContext context) { above(context, "Upsix", 6, 1); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD6A3", tickLimit = WATCH + 600)
    public void aboveSixThreeAcross(TestContext context) { above(context, "Upsixx", 6, 3); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD8A1", tickLimit = WATCH + 600)
    public void aboveEightOneAcross(TestContext context) { above(context, "Upeight", 8, 1); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD8A3", tickLimit = WATCH + 600)
    public void aboveEightThreeAcross(TestContext context) { above(context, "Upeightx", 8, 3); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalAboveD5A4", tickLimit = WATCH + 600)
    public void aboveFiveFourAcross(TestContext context) { above(context, "Upfive", 5, 4); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalRaisedOpen", tickLimit = WATCH + 600)
    public void raisedOneStepUpWithHeadRoom(TestContext context) { raised(context, "Stepopen", false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalRaisedCeiling", tickLimit = WATCH + 600)
    public void raisedOneStepUpUnderACeiling(TestContext context) { raised(context, "Stepceil", true); }

    /** Layout A: the portal's foot at the surface, the player {@code depth} below it and {@code across} east of its front. */
    private static void above(TestContext context, String name, int depth, int across) {
        run(context, name, (world, o) -> {
            // Stone from 12 below the surface to it; air over it.
            block(world, o);
            BlockPos frame = o.add(0, -1, -2);
            litFrame(world, frame, 0);
            // The front cell of the portal's foot is (frame.x + 1, o.y, frame.z + 1); the pocket below and east of it.
            BlockPos pocket = new BlockPos(frame.getX() + 1 + across, o.getY() - depth, frame.getZ() + 1);
            world.setBlockState(pocket, Blocks.AIR.getDefaultState());
            world.setBlockState(pocket.up(), Blocks.AIR.getDefaultState());
            return new Staged(pocket, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
        });
    }

    /** Layout B: the frame stood on the floor, its interior's foot one up from the stand east of it; a ceiling at +2 if asked. */
    private static void raised(TestContext context, String name, boolean ceiling) {
        run(context, name, (world, o) -> {
            block(world, o);
            BlockPos frame = o.add(0, 0, -2);
            litFrame(world, frame, 1);
            BlockPos stand = new BlockPos(frame.getX() + 1, o.getY(), frame.getZ() + 1);
            if (ceiling) {
                for (int x = 1; x <= 4; x++) for (int z = -1; z <= 4; z++) world.setBlockState(new BlockPos(frame.getX() + x, o.getY() + 2, frame.getZ() + z), Blocks.STONE.getDefaultState());
            }
            return new Staged(stand.east(2), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
        });
    }

    private record Staged(BlockPos feet, PortalRunCampaign.PortalSite site) { }

    @FunctionalInterface
    private interface Scene {
        Staged build(net.minecraft.server.world.ServerWorld world, BlockPos origin);
    }

    private static void run(TestContext context, String name, Scene scene) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] started = {-1};
        BlockPos[] origin = new BlockPos[1];
        boolean[] logged = {false};
        var limit = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(UP).toImmutable();
                    FixtureGround.keep(context, o.add(-8, -14, -8), o.add(12, 8, 8));
                    Staged staged = scene.build(world, o);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(staged.feet().getX() + 0.5, staged.feet().getY(), staged.feet().getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(staged.site());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Set in place"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    long since = context.getTick() - started[0];
                    if (!through && since < WATCH) throw new net.minecraft.test.GameTestException("Not through yet, " + since + " ticks");
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Portal above ({}): through {} at {} ticks; at {} from the block's origin; {}", name, through, since,
                                through ? "-" : player.getBlockPos().subtract(origin[0]).toShortString(), f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    }
                    limit.holds(context, through, "Through its own portal within " + WATCH + " ticks: at " + player.getBlockPos().subtract(origin[0]).toShortString()
                            + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Stone from 12 below {@code o} to the block under it, over x -8..12, z -8..8; air above, up to 8. */
    private static void block(net.minecraft.server.world.ServerWorld world, BlockPos o) {
        for (int x = -8; x <= 12; x++) for (int z = -8; z <= 8; z++) {
            for (int y = -14; y <= -1; y++) world.setBlockState(o.add(x, y, z), y == -14 ? Blocks.BEDROCK.getDefaultState() : Blocks.STONE.getDefaultState());
            // Walled round, so no walk or jump leaves the block for the ground a hundred below (the first run's eight-deep
            // case climbed out and jumped off its edge).
            boolean wall = x == -8 || x == 12 || Math.abs(z) == 8;
            for (int y = 0; y <= 8; y++) world.setBlockState(o.add(x, y, z), wall ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        }
    }

    /**
     * A 4x5 obsidian frame along Z from {@code frame}, its portal lit; with {@code moulds} above 0, stone set behind it
     * (west) as a cast's moulds stand, the frame stood on the floor rather than in it.
     */
    private static void litFrame(net.minecraft.server.world.ServerWorld world, BlockPos frame, int moulds) {
        for (int a = 0; a <= 3; a++) {
            world.setBlockState(frame.south(a), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.up(up), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        if (moulds > 0) for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) world.setBlockState(frame.south(a).up(up).west(), Blocks.STONE.getDefaultState());
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }
}
