package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player remembers what it has seen until it sees the place again or gets there. A log felled out
 * of its sight is still where it goes for logs; arriving, it finds it gone, forgets it and never goes back. One felled in
 * its sight is forgotten at once, no walk to it.
 *
 * Technical, STAGED (F-22c135j1): a stone floor, the player on it at {@code P}, three lone logs remembered as seen (the
 * fixture's word for its sightings) and the goal run with nothing in hand, so it goes for logs first. GHOSTS: a wall at
 * x 7 (a way round it at its south end) hides {@code A}, another at x 16 (a way round at its north end) hides {@code B}
 * from {@code A}; both logs taken away before the goal starts, out of its sight; {@code C}, beyond the second wall, stands.
 * Asserted: a walk to {@code A} and one to {@code B}, neither gone back to once it has let it go, and {@code C} cut. On
 * main a knowledge query read each felled log's cell from afar and pruned it, so it walked to neither: the failing case.
 * IN SIGHT: no walls, {@code A} taken away in its plain view; asserted, forgotten with no walk to it, and {@code C} cut.
 */
public final class NativeMemoryGhostGameTests implements FabricGameTest {
    static final BlockPos P = new BlockPos(3, 2, 8), A = new BlockPos(12, 2, 8), B = new BlockPos(21, 2, 8), C = new BlockPos(27, 2, 14);

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "memoryGhosts", tickLimit = 2400)
    public void twoLogsFelledOutOfItsSightAreEachWalkedToOnceAndForgottenThere(TestContext context) {
        run(context, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "memoryInSight", tickLimit = 2400)
    public void aLogFelledInItsSightIsForgottenWithNoWalkToIt(TestContext context) {
        run(context, false);
    }

    private static void ground(TestContext context, boolean walls) {
        var world = context.getWorld();
        BlockPos low = context.getAbsolutePos(new BlockPos(0, -2, 0)), high = context.getAbsolutePos(new BlockPos(30, 8, 16));
        FixtureGround.keep(context, low, high);
        for (BlockPos cell : BlockPos.iterate(low, high)) {
            int y = cell.getY() - context.getAbsolutePos(BlockPos.ORIGIN).getY();
            world.setBlockState(cell, y <= 1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
        }
        if (walls) {
            for (int y = 2; y <= 6; y++) {
                for (int z = 0; z <= 13; z++) world.setBlockState(context.getAbsolutePos(new BlockPos(7, y, z)), Blocks.STONE.getDefaultState());
                for (int z = 3; z <= 16; z++) world.setBlockState(context.getAbsolutePos(new BlockPos(16, y, z)), Blocks.STONE.getDefaultState());
            }
        }
        for (BlockPos log : List.of(A, B, C)) world.setBlockState(context.getAbsolutePos(log), Blocks.OAK_LOG.getDefaultState());
        world.setTimeOfDay(1_000);
    }

    private static void run(TestContext context, boolean ghosts) {
        String label = ghosts ? "GHOSTS" : "IN SIGHT";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2300);
        // Each log its plan named, in order, and when A and B were let go ("A forgotten").
        List<String> targets = new ArrayList<>();
        String[] last = {""};
        boolean[] felled = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Walker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    ground(context, ghosts);
                    var player = f.player();
                    BlockPos feet = context.getAbsolutePos(P);
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                    // Its first look round first: a first scan starts its memory afresh for the dimension.
                    knowledge.scan(player);
                    for (BlockPos log : List.of(A, B, C)) knowledge.remember(WorldKnowledge.Kind.LOG, context.getAbsolutePos(log));
                    // Felled: out of its sight behind the walls (GHOSTS), or in its plain view (IN SIGHT).
                    var world = context.getWorld();
                    world.setBlockState(context.getAbsolutePos(A), Blocks.AIR.getDefaultState());
                    if (ghosts) world.setBlockState(context.getAbsolutePos(B), Blocks.AIR.getDefaultState());
                    felled[0] = true;
                    KindredMod.LOGGER.info("Memory-ghost fixture ({}): STAGED, logs remembered at {}, {}, {}; felled {}", label,
                            context.getAbsolutePos(A).toShortString(), context.getAbsolutePos(B).toShortString(), context.getAbsolutePos(C).toShortString(),
                            ghosts ? "A and B, out of its sight" : "A, in its sight");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                    BlockPos a = context.getAbsolutePos(A), b = context.getAbsolutePos(B), c = context.getAbsolutePos(C);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    for (BlockPos log : List.of(a, b, c)) {
                        String at = "logs at " + log.toShortString();
                        String which = log.equals(a) ? "A" : log.equals(b) ? "B" : "C";
                        if (progress.contains(at) && !progress.equals(last[0])) {
                            // A ghost it has let go named again: it went back to it.
                            boolean known = knowledge.all(WorldKnowledge.Kind.LOG).contains(log);
                            if (!log.equals(c) && !known && targets.contains(which + " forgotten")) {
                                context.assertTrue(false, "Went back to the ghost " + which + " it had let go: " + targets + "; " + progress);
                            }
                            if (targets.isEmpty() || !targets.getLast().equals(which)) targets.add(which);
                        }
                    }
                    for (BlockPos log : ghosts ? List.of(a, b) : List.of(a)) {
                        String which = log.equals(a) ? "A" : "B";
                        if (!knowledge.all(WorldKnowledge.Kind.LOG).contains(log) && !targets.contains(which + " forgotten")) targets.add(which + " forgotten");
                    }
                    last[0] = progress;
                    boolean cut = !context.getWorld().getBlockState(c).isOf(Blocks.OAK_LOG)
                            && ItemMoves.count(player.getInventory(), Items.OAK_LOG) > 0;
                    if (!cut) throw new net.minecraft.test.GameTestException("Not yet C cut: " + targets + "; " + progress);
                    if (ghosts) {
                        context.assertTrue(targets.contains("A") && targets.contains("B"), "A walk to each felled log, out of its sight: " + targets);
                        context.assertTrue(targets.contains("A forgotten") && targets.contains("B forgotten"), "Each let go: " + targets);
                        context.assertTrue(targets.indexOf("A") < targets.indexOf("A forgotten") && targets.indexOf("B") < targets.indexOf("B forgotten"),
                                "Each walked to before it was let go: " + targets);
                    } else {
                        context.assertTrue(!targets.contains("A"), "No walk to the log felled in its sight: " + targets);
                        context.assertTrue(targets.contains("A forgotten"), "The log felled in its sight let go: " + targets);
                    }
                    KindredMod.LOGGER.info("Memory-ghost fixture ({}): targets {}", label, targets);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
