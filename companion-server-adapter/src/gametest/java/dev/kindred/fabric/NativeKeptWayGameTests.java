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

/**
 * In plain terms: a player walking to its portal just walks there. It does not plan to dig or bridge its way while the walk goes
 * well; walled in, it does so at once.
 *
 * Technical: F-35c2, STAGED: a stone deck raised clear of the ground, rails at its sides, the lit portal handed over as the
 * player's own, the crossing kit and two iron picks, none of it earned here. Each tick what it asks for is read off its goal line.
 */
public final class NativeKeptWayGameTests implements FabricGameTest {
    /** Beside the portal, where the walk into it takes over. */
    private static final double BESIDE = 7;

    /** Twenty-four blocks off on open ground: there by its walk alone, and no made way asked for on the way. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "keptWayNear", tickLimit = 1600)
    public void aWalkGoingWellToANearPortalMakesNoWay(TestContext context) {
        run(context, "Strider", 24, false);
    }

    /** A hundred off, farther than one leg: the same. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "keptWayFar", tickLimit = 2600)
    public void aWalkGoingWellToAFarPortalMakesNoWay(TestContext context) {
        run(context, "Hiker", 100, false);
    }

    /** The guard: shut in a stone room on that ground, it makes its way out within {@value #SOON} ticks of being asked to walk. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "keptWayWalled", tickLimit = 2600)
    public void shutInItMakesItsWayAtOnce(TestContext context) {
        run(context, "Shutter", 24, true);
    }

    private static final int SOON = 40;

    private static void run(TestContext context, String name, int far, boolean shut) {
        int limit = 600 + far * 12;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, limit + 600);
        BlockPos[] origin = new BlockPos[1], portal = new BlockPos[1];
        int[] n = {0, -1, -1, 0, 0}; // Ticks; the first of either asked for; the first made way; ticks a made way was asked for; swaps.
        String[] was = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Far off the test grid, clear of the ground.
                    BlockPos o = origin[0] = f.player().getBlockPos().add(4000, 105, 0).toImmutable();
                    BlockPos min = o.add(-4, -4, -5), max = o.add(far + 5, 5, 5);
                    for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        for (BlockPos cell : BlockPos.iterate(min, max)) world.setBlockState(cell, Blocks.AIR.getDefaultState(), 2 | 16);
                        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    for (int x = -4; x <= far + 5; x++) for (int z = -5; z <= 5; z++) {
                        for (int y = -4; y <= -1; y++) world.setBlockState(o.add(x, y, z), Blocks.STONE.getDefaultState());
                        for (int y = 0; y <= 5; y++) {
                            boolean rail = Math.abs(z) == 5 || x == -4 || x == far + 5;
                            boolean wall = shut && y <= 3 && Math.abs(x) <= 2 && Math.abs(z) <= 2 && (Math.abs(x) == 2 || Math.abs(z) == 2 || y == 3);
                            world.setBlockState(o.add(x, y, z), (rail ? Blocks.BARRIER : wall ? Blocks.STONE : Blocks.AIR).getDefaultState());
                        }
                    }
                    BlockPos frame = o.add(far, -1, -2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    portal[0] = frame.south(1).up();
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the deck"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    n[0]++;
                    var bots = f.runtime.panelBots(Actor.console());
                    String goal = bots.isEmpty() ? "" : bots.getFirst().goalProgress();
                    String is = goal.contains("Walk to the portal") ? "walk" : goal.contains("Make a way to the portal") ? "make" : was[0];
                    // A walk refused in the tick it was asked for leaves only the made way on the goal line: the first of either.
                    if (!is.isEmpty() && n[1] < 0) n[1] = n[0];
                    if (is.equals("make") && n[2] < 0) n[2] = n[0];
                    if (goal.contains("Make a way to the portal")) n[3]++;
                    if (!was[0].isEmpty() && !is.equals(was[0])) n[4]++;
                    was[0] = is;
                    double off = Math.sqrt(f.player().getBlockPos().getSquaredDistance(portal[0]));
                    context.assertTrue(f.player().getServerWorld() == context.getWorld() && off > BESIDE ? n[0] >= limit : true,
                            "On its way: " + String.format(java.util.Locale.ROOT, "%.1f", off) + " off after " + n[0] + " - " + goal);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("KEPT WAY {}: {} ticks, first asked at {}, first made way at {}, a made way asked for in {} ticks, {} swaps, at {} of {}", name,
                            n[0], n[1], n[2], n[3], n[4], f.player().getBlockPos().subtract(origin[0]).toShortString(), far);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> {
                    context.assertTrue(n[1] > 0, "Asked for its way to the portal at all");
                    context.assertTrue(n[0] < limit, "There in " + limit + " ticks");
                    if (shut) context.assertTrue(n[2] > 0 && n[2] - n[1] <= SOON, "Its way made within " + SOON + " ticks: asked at " + n[1] + ", made way at " + n[2]);
                    else context.assertTrue(n[3] == 0, "No way made on a walk going well: asked for in " + n[3] + " ticks, " + n[4] + " swaps");
                })
                .completeIfSuccessful();
    }
}
