package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player beside its own lit portal, refused the walk in from where it stands, gets into it (F-25c6j7).
 *
 * Technical, STAGED on recorded ground: two scenes of e40c12r (main 6927f5d8), each cut from the stuck snapshot kept while
 * the player was refused there, ten blocks each way of the portal, eight down and seven up, in a shell of bedrock:
 * <ul>
 *   <li>Sealedfoot, seed 202 Kindred (snapshot 100360): it had stood in its portal at nightfall and sealed a shelter there,
 *   its blocks still in front of the portal's cell at x -72. Every later walk in aimed at that cell, its one way there
 *   through the portal's other cell at x -73, open in front: "No walkable route toward -72, -19, 55", 471 times in 158
 *   minutes. Here it stands at -73, -20, 57, its portal known by the x -72 cell, as recorded.</li>
 *   <li>Pitfoot, seed 101 Echo (snapshot 44920): beside the frame on a ledge at -446, -52, -139, one below the portal's foot,
 *   the floor in front of the portal two and three below that: refused 340 times in 116 minutes.</li>
 * </ul>
 * Sealedfoot's cave goes on past the cut, so open ground stands in for it ({@link #caveBeyond}).
 *
 * The guard, Passerby: a player sent past its own lit portal, standing across the middle of its way, goes round it.
 *
 * Not as recorded: day, no mobs, full health and food, and the End goal's crossing kit (64 cobblestone, a stone sword,
 * bread, 9 flint; Echo two stone pickaxes, Kindred none: its iron one broke after 73 of the 158 minutes, and with none is
 * the harder half, the lead's word).
 *
 * Criteria, fixed before any counted run: through to the Nether within {@value #WATCH} ticks of its plan first going for
 * it ("End: Nether"). Kept where main fails at least 7 of 10; the change at least 19 of 20 on each. The guard: at the far
 * side within {@value #PAST} ticks with no tick in a portal cell; main at least 9 of 10, the change at least 19 of 20.
 */
public final class NativePortalDoorstepGameTests implements FabricGameTest {
    static final int WATCH = 1200;
    /** The portal's lowest cell of the scene in the test (a structure is placed one above the test's origin). */
    private static final BlockPos PORTAL = new BlockPos(10, 9, 10);

    @GameTest(templateName = "kindred_gametest:doorstep-202", batchId = "portalDoorstepSealed", tickLimit = WATCH + 1800)
    public void itsPortalsOneCellSealedOffTheOtherOpen(TestContext context) {
        // Its site as it cast it: the frame's corner at x -71, along west, so its known cell is the one at x -72.
        run(context, "Sealedfoot", PORTAL.add(0, -1, 2), PORTAL.add(2, -1, 0), Direction.WEST, Direction.NORTH, false);
    }

    @GameTest(templateName = "kindred_gametest:doorstep-101", batchId = "portalDoorstepPit", tickLimit = WATCH + 600)
    public void aPitInFrontOfItsPortal(TestContext context) {
        run(context, "Pitfoot", PORTAL.add(1, -1, -1), PORTAL.add(0, -1, -1), Direction.SOUTH, Direction.WEST, true);
    }

    /**
     * The cave beyond the scene's south side, where the recorded one goes on: open ground {@value #CAVE} each way at its
     * floor, walled round, joined to the scene by the six cells it is open at there. The walk's search ran out in it at its
     * 6,000 positions, priced off the portal's other cell; in the scene alone, some hundred stands, it would come to the end
     * of them and take that cell after all (as F-25c6q1's box did in ground 21 by 21).
     */
    private static void caveBeyond(TestContext context) {
        var world = context.getWorld();
        BlockPos min = new BlockPos(-41, 7, 20), max = new BlockPos(CAVE - 40, 11, 21 + CAVE);
        FixtureGround.keep(context, context.getAbsolutePos(min), context.getAbsolutePos(max));
        for (int x = min.getX(); x <= max.getX(); x++) for (int z = min.getZ() + 1; z <= max.getZ(); z++) for (int y = min.getY(); y <= max.getY(); y++) {
            boolean wall = y == min.getY() || x == min.getX() || x == max.getX() || z == max.getZ() || z == min.getZ() + 1 && (x < 1 || x > 19);
            world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), wall ? Blocks.DEEPSLATE.getDefaultState() : Blocks.AIR.getDefaultState());
        }
        for (int x = 13; x <= 18; x++) for (int y = 8; y <= 9; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, 20)), Blocks.AIR.getDefaultState());
    }

    static final int CAVE = 101;

    private static void run(TestContext context, String name, BlockPos stand, BlockPos corner, Direction along, Direction toward, boolean pickaxe) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos feet = context.getAbsolutePos(stand), frame = context.getAbsolutePos(corner);
        var site = new PortalRunCampaign.PortalSite(frame, along, toward, feet);
        // The clock starts as its plan first says to go through.
        long[] started = {-1};
        Boolean[] verdict = {null};
        boolean[] logged = {false};
        int[] refused = {0};
        String[] last = {""};
        StringBuilder steps = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(context.getWorld().getBlockState(site.at(1, 1)).isOf(Blocks.NETHER_PORTAL), "Its portal stands lit in the scene");
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    // Flint for the End fight, as each held: without it gravel in the scene took it off its way in.
                    player.getInventory().setStack(5, new net.minecraft.item.ItemStack(net.minecraft.item.Items.FLINT, 9));
                    if (!pickaxe) {
                        player.getInventory().setStack(1, net.minecraft.item.ItemStack.EMPTY);
                        player.getInventory().setStack(2, net.minecraft.item.ItemStack.EMPTY);
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    f.runtime.campaignForTest(f.id).portalSiteForTest(site);
                    if (!pickaxe) {
                        f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                        caveBeyond(context);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(feet), "Set in place: at " + f.player().getBlockPos().subtract(feet)))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).stronghold().ownPortalForTest(site.at(1, 1));
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("End: Nether"), "Ready to go through: "
                            + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    long since = context.getTick() - started[0];
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!logged[0] && !progress.equals(last[0])) {
                        last[0] = progress;
                        if (progress.contains("Walk into the portal")) refused[0]++;
                        steps.append(since).append(" @").append(player.getBlockPos().subtract(frame).toShortString()).append(": ").append(progress).append("; ");
                    }
                    if (verdict[0] == null && !through && since < WATCH) throw new net.minecraft.test.GameTestException("Not through yet, " + since + " ticks");
                    // The verdict once: the timed runner asks a failed step again every tick, and a late way in is no pass.
                    if (verdict[0] == null) {
                        verdict[0] = through;
                        logged[0] = true;
                        KindredMod.LOGGER.info("Portal doorstep ({}): through {} at {} ticks; the walk in asked {} time(s)", name, through, since, refused[0]);
                        KindredMod.LOGGER.info("Portal doorstep ({}) steps, from the frame's corner: {}", name, steps);
                    }
                    context.assertTrue(verdict[0], GameTestMessages.cap(name + " not through its own portal in " + WATCH + " ticks: " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    static final int PAST = 400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "portalDoorstepPast", tickLimit = 1200)
    public void sentPastItsOwnLitPortalItGoesRound(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        // A floor 9 by 17 walled round, the frame across its middle, two cells open either side of it.
        BlockPos floor = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos from = floor.add(4, 1, 3), to = floor.add(4, 1, 13);
        long[] started = {-1};
        int[] inPortal = {0};
        Boolean[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Passerby"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, floor.add(-1, 0, -1), floor.add(9, 6, 17));
                    for (int x = -1; x <= 9; x++) for (int z = -1; z <= 17; z++) for (int y = 0; y <= 6; y++) {
                        boolean wall = y == 0 || x == -1 || x == 9 || z == -1 || z == 17;
                        world.setBlockState(floor.add(x, y, z), wall ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    BlockPos corner = floor.add(2, 0, 8);
                    for (int a = 0; a <= 3; a++) for (int up = 0; up <= 4; up++) {
                        boolean inside = a >= 1 && a <= 2 && up >= 1 && up <= 3;
                        world.setBlockState(corner.add(a, up, 0), inside ? Blocks.AIR.getDefaultState() : Blocks.OBSIDIAN.getDefaultState());
                    }
                    var lit = Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS, Direction.Axis.X);
                    for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
                        world.setBlockState(corner.add(a, up, 0), lit, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    var player = f.player();
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    f.runtime.campaignForTest(f.id).portalSiteForTest(new PortalRunCampaign.PortalSite(corner, Direction.EAST, Direction.SOUTH, corner.add(1, 1, -1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(from), "Set in place: at " + f.player().getBlockPos().subtract(floor)))
                .createAndAdd(() -> {
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", java.util.Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()),
                            "z", String.valueOf(to.getZ()), "range", "0.6"));
                    started[0] = context.getTick();
                    context.runAtEveryTick(() -> {
                        var player = f.player();
                        if (player == null || verdict[0] != null) return;
                        if (context.getWorld().getBlockState(player.getBlockPos()).isOf(Blocks.NETHER_PORTAL)) inPortal[0]++;
                    });
                })
                .createAndAdd(() -> {
                    long since = context.getTick() - started[0];
                    boolean there = f.player().getBlockPos().isWithinDistance(to, 1.1);
                    if (verdict[0] == null && !there && since < PAST) throw new net.minecraft.test.GameTestException("On its way, " + since + " ticks");
                    if (verdict[0] == null) {
                        verdict[0] = there && inPortal[0] == 0;
                        KindredMod.LOGGER.info("Portal doorstep (Passerby): there {} at {} ticks, {} of them in a portal cell", there, since, inPortal[0]);
                    }
                    context.assertTrue(verdict[0], "Past its portal and round it: at " + f.player().getBlockPos().subtract(floor).toShortString() + ", " + inPortal[0] + " ticks in a portal cell");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
