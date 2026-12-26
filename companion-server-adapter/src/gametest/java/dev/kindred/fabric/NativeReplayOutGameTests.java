package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a replayed player is not "out" of where it was stuck while it stands somewhere else with nothing to do. One
 * that works there, or waits there for the night to pass, is.
 *
 * Technical: F-27a21, {@link ReplayGameTests.Out}. STAGED: a real player with its goal stands 16 blocks from the place the judge
 * is told it was caught at, from the first tick to the last. Each case also asks what the rule before it said, out for half the
 * budget: yes in all three.
 */
public final class NativeReplayOutGameTests implements FabricGameTest {
    /** A spell scene's budget is {@link DeathReplays#SPELL_TICKS}; a third of it here. */
    private static final int BUDGET = 1200;

    private enum Kind { NO_STEP, WORKING, RESTING }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "replayOutNoStep", tickLimit = BUDGET + 600)
    public void standingWithNoStepSixteenBlocksOffIsNotOut(TestContext context) { run(context, "Nostep", Kind.NO_STEP); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "replayOutWorking", tickLimit = BUDGET + 600)
    public void workingSixteenBlocksOffIsOut(TestContext context) { run(context, "Working", Kind.WORKING); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "replayOutResting", tickLimit = BUDGET + 600)
    public void waitingForDaylightSixteenBlocksOffIsOut(TestContext context) { run(context, "Resting", Kind.RESTING); }

    private static void run(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BUDGET + 500);
        var out = new ReplayGameTests.Out[1];
        long[] began = {-1};
        var states = new java.util.TreeMap<String, Integer>();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos feet = f.player().getBlockPos();
                    // Walled in where nothing it has breaks the wall: bedrock leaves it no step by day. By night it waits there for
                    // the morning, in stone. At work it is in the open.
                    if (kind != Kind.WORKING) {
                        int thick = kind == Kind.NO_STEP ? 1 : 3;
                        for (int dx = -thick; dx <= thick; dx++) for (int dz = -thick; dz <= thick; dz++) for (int dy = -1; dy <= 1 + thick; dy++) {
                            if (dx == 0 && dz == 0 && (dy == 0 || dy == 1)) continue;
                            world.setBlockState(feet.add(dx, dy, dz), (kind == Kind.NO_STEP ? Blocks.BEDROCK : Blocks.STONE).getDefaultState());
                        }
                    }
                    world.setTimeOfDay(kind == Kind.RESTING ? 14000 : 1000);
                    f.player().getInventory().clear();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // Where it "was caught": sixteen blocks off, and out of its reach.
                    out[0] = new ReplayGameTests.Out(f.player().getPos().subtract(new Vec3d(0, kind == Kind.WORKING ? 16 : 0, kind == Kind.WORKING ? 0 : 16)));
                    began[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    boolean none = ReplayGameTests.withoutStep(f.runtime, f.id);
                    out[0].tick(f.player().getPos(), context.getTick(), none);
                    states.merge((none ? "NO STEP " : "") + f.runtime.campaignForTest(f.id).progress().replaceAll("-?\\d+", "#") + " [" + f.runtime.nativeSkillForTest(f.id) + " " + f.runtime.nativeTaskForTest(f.id)[1] + "]", 1, Integer::sum);
                    context.assertTrue(context.getTick() - began[0] >= BUDGET, "Still running");
                    long tick = context.getTick(), ticks = out[0].ticks(tick);
                    boolean before = ticks >= BUDGET / 2, now = out[0].passes(tick, BUDGET);
                    KindredMod.LOGGER.info("Replay out fixture {}: out {} ticks, {} with no step; before: {}, now: {}; {}", kind, ticks, out[0].noStep(), before, now, states);
                    context.assertTrue(before, "Out for half the budget: " + ticks);
                    context.assertTrue(now == (kind != Kind.NO_STEP), "Judged " + (now ? "out" : "not out") + ": " + out[0].noStep() + " of " + ticks + " ticks with no step; " + states);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
