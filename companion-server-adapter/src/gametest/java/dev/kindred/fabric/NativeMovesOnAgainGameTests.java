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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: a player that cannot get into its portal and is counted stuck once does not stay there for the rest of
 * the run: it goes off somewhere else again every few minutes, another way each time, until one of them is open.
 *
 * Technical: F-25c4fu, STAGED after R1 of the 707 shaft runs, which had one move elsewhere for its one spell and then
 * 13,000 ticks in a pit over its portal. The caged scene of
 * {@link NativeSealedPortalGameTests#withinReachOfItsPortalAndUnableToStepInItEarnsOneStuckSpellAStall}: a descent to a
 * portal, then a cell 1.4 off the portal's foot. Here the cell is open to the east, onto a passage of bedrock
 * {@value #PASSAGE} long and closed at its end: one of the four ways a move elsewhere takes, by turns, is open. The move for its
 * spell takes another (its dig's heading is set to west as it is put there; in the trial that move was south). The criterion,
 * fixed before any count: within {@link #WATCH} ticks of its spell it stands {@value #ALONG} or more down the passage, and has
 * been counted stuck once, with the time of the move that took it there latched, still stuck time (the lead's review).
 */
public final class NativeMovesOnAgainGameTests implements FabricGameTest {
    /** How far the passage goes east of the cell: past the 24 of a move elsewhere. */
    static final int PASSAGE = 27;
    /** How far down it counts as gone elsewhere. */
    static final int ALONG = 12;
    /** From its spell: the three further clocks that bring it round all four ways, and 1,200 over. */
    static final int WATCH = 3 * (int) PortalRunCampaign.STUCK_TICKS + 1200;
    /** The descent, the spell's own clock and {@link #WATCH}. */
    static final int LIMIT = 19000;
    private static final int DEPTH = NativeSealedPortalGameTests.SHALLOW;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "movesOnAgain", tickLimit = LIMIT)
    public void stuckOnceAtItsPortalItGoesElsewhereAgainAnotherWay(TestContext context) {
        run(context, "Mover", false);
    }

    /**
     * The same, and its dig's heading turned about while it is stuck, as a step of its own had in 1 play of 24 of the first count: the third further
     * move then went the first one's way again, and the one open way was never tried. STAGED: from its second further move on the heading is
     * held at west.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "movesOnAgainTurned", tickLimit = LIMIT)
    public void withItsDigTurnedMeanwhileItStillTriesEveryWay(TestContext context) {
        run(context, "Turner", true);
    }

    private static void run(TestContext context, String name, boolean turned) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, LIMIT - 200);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], caged = {-1}, spell = {-1}, before = new int[1], most = new int[1];
        boolean[] said = new boolean[1];
        // Its last further move: its number, when it began and the ticks latched by then.
        long[] move = new long[3];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int floor = o.getY() - DEPTH;
                    FixtureGround.keep(context, new BlockPos(o.getX() - 6, floor - 2, o.getZ() - 6), new BlockPos(o.getX() + 4 + PASSAGE, o.getY() + 3, o.getZ() + 6));
                    for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                        for (int y = floor - 2; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
                        for (int y = o.getY(); y <= o.getY() + 3; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = floor; y <= floor + 4; y++) {
                        world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = new BlockPos(o.getX() + 1, floor, o.getZ() - 2);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var world = context.getWorld();
                    var player = f.player();
                    context.assertTrue(player != null, "Its body still there");
                    BlockPos o = origin[0];
                    BlockPos foot = new BlockPos(o.getX() + 1, o.getY() - DEPTH + 1, o.getZ() - 1);
                    BlockPos cell = foot.add(1, 0, -1);
                    if (caged[0] < 0) {
                        context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Not across before it is caged");
                        context.assertTrue(player.getBlockY() <= foot.getY() + 1 && Math.sqrt(player.getBlockPos().getSquaredDistance(foot)) <= 6,
                                "Dug down to the portal's level, near it: at " + player.getBlockPos().subtract(o).toShortString());
                        var rock = Blocks.BEDROCK.getDefaultState();
                        // The cell and its passage east: floor, roof and both sides, and the passage's far end.
                        for (int x = 0; x <= PASSAGE + 1; x++) {
                            BlockPos at = cell.east(x);
                            for (int y = -1; y <= 2; y++) for (int z = -1; z <= 1; z++) {
                                // The frame's own obsidian is the cell's south-west; nothing of it is touched.
                                if (x == 0 && z == 1 && y != 0 && y != 1) continue;
                                boolean inside = z == 0 && (y == 0 || y == 1) && x <= PASSAGE;
                                world.setBlockState(at.add(0, y, z), inside ? Blocks.AIR.getDefaultState() : rock);
                            }
                        }
                        player.refreshPositionAndAngles(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5, 0, 0);
                        player.setVelocity(Vec3d.ZERO);
                        f.runtime.campaignForTest(f.id).digHeading(Direction.WEST);
                        before[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                        caged[0] = ticks[0];
                        context.assertTrue(false, "Caged; now watching");
                    }
                    ticks[0]++;
                    context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Never across from its cage");
                    int along = player.getBlockX() - cell.getX();
                    int spells = f.runtime.campaignForTest(f.id).stuckSpells() - before[0];
                    if (spell[0] < 0 && spells > 0) {
                        spell[0] = ticks[0];
                        KindredMod.LOGGER.info("Moves on again ({}): its spell {} ticks after its cage, {} down the passage at most by then", name, ticks[0] - caged[0], most[0]);
                    }
                    most[0] = Math.max(most[0], along);
                    if (turned && f.runtime.campaignForTest(f.id).legClockForTest().movesAgain() == 2) f.runtime.campaignForTest(f.id).digHeading(Direction.WEST);
                    var campaign = f.runtime.campaignForTest(f.id);
                    int again = campaign.legClockForTest().movesAgain();
                    if (again != move[0]) {
                        move[0] = again;
                        move[1] = ticks[0];
                        move[2] = campaign.legLatchedTicks();
                    }
                    context.assertTrue(spell[0] >= 0 && (along >= ALONG || ticks[0] - spell[0] >= WATCH), "Watching on: "
                            + (spell[0] < 0 ? "no spell yet, " + (ticks[0] - caged[0]) + " ticks after its cage" : (ticks[0] - spell[0]) + " ticks after its spell")
                            + ", " + along + " down the passage, at most " + most[0] + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    if (!said[0]) KindredMod.LOGGER.info("Moves on again ({}): {} down the passage {} ticks after its spell, at most {}; {} spell(s)", name, along,
                            ticks[0] - spell[0], most[0], spells);
                    said[0] = true;
                    context.assertTrue(along >= ALONG, "Gone elsewhere, " + ALONG + " or more down the passage, within " + WATCH + " ticks of its spell: " + along + ", at most " + most[0]);
                    context.assertTrue(spells == 1, "Counted stuck once for the stall: " + spells);
                    // Its way down the passage is stuck time still: the stall is not over for it.
                    long took = ticks[0] - move[1], latched = campaign.legLatchedTicks() - move[2];
                    KindredMod.LOGGER.info("Moves on again ({}): further move {} took {} ticks so far, {} of them latched", name, move[0], took, latched);
                    context.assertTrue(move[0] > 0 && latched * 2 >= took, "Its further move's own time latched, still stuck time: " + latched + " of " + took);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
