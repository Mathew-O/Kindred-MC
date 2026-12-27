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
 * budget: yes in all three. And F-27a22: a spell's verdict falls once, on the last tick of its budget.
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

    // ------------------------------------------------------------------ the verdict falls once (F-27a22)

    /** A spell scene's own budget: the last tick on which it is judged. */
    private static final int WHOLE = 3600;
    private static final long NEVER = Long.MAX_VALUE;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayOutLate", tickLimit = WHOLE + 600)
    public void outFromTick2200IsFailedAtTheEndOfItsBudget(TestContext context) { judge(context, "Outlate", 2200, NEVER, ReplayGameTests.Verdict.FAILED, WHOLE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayOutInTime", tickLimit = WHOLE + 600)
    public void outFromTick1700IsOutAtTheEndOfItsBudget(TestContext context) { judge(context, "Outintime", 1700, NEVER, ReplayGameTests.Verdict.OUT, WHOLE); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayGainInTime", tickLimit = WHOLE + 600)
    public void aGainAtTick3590Passes(TestContext context) { judge(context, "Gainintime", NEVER, 3590, ReplayGameTests.Verdict.GAINED, 3590); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayGainLate", tickLimit = WHOLE + 600)
    public void aGainAtTick3650IsTooLate(TestContext context) { judge(context, "Gainlate", NEVER, 3650, ReplayGameTests.Verdict.FAILED, WHOLE); }

    /**
     * A spell scene through the judge's own play, whole: its player, with no goal, is put 4 blocks from its start until tick
     * {@code outFrom} and 12 blocks from it after, and its goal is told to have gained at {@code gainAt}. The verdict has to be
     * {@code want}, once, at tick {@code at}.
     */
    private static void judge(TestContext context, String name, long outFrom, long gainAt, ReplayGameTests.Verdict want, long at) {
        var scene = ReplayGameTests.pennedScene(context, name, 4242, null);
        scene.addProperty("kind", "spell");
        scene.addProperty("goal", "NONE");
        scene.addProperty("ticks", WHOLE);
        Vec3d[] start = new Vec3d[1];
        int[] verdicts = {0};
        ReplayGameTests.STAGED.put(name, new ReplayGameTests.Staged() {
            @Override public void tick(net.minecraft.server.network.ServerPlayerEntity body, long played) {
                if (start[0] == null) start[0] = body.getPos();
                body.refreshPositionAndAngles(start[0].x - (played < outFrom ? 4 : -4), start[0].y + (played < outFrom ? 0 : 12), start[0].z, 0, 0);
                body.setVelocity(Vec3d.ZERO);
                body.fallDistance = 0;
            }
            @Override public boolean gained(long played) { return played >= gainAt; }
            @Override public void judged(ReplayGameTests.Verdict verdict, long played) {
                ReplayGameTests.STAGED.remove(name);
                verdicts[0]++;
                KindredMod.LOGGER.info("Replay verdict fixture {}: {} at tick {}", name, verdict, played);
                // Not assertTrue: a step that fails is tried again, and this one has been judged.
                if (verdict != want || played != at || verdicts[0] != 1) {
                    ReplayGameTests.failNow(context, name + " judged " + verdict + " at tick " + played + ", not " + want + " at " + at + "; " + verdicts[0] + " verdicts");
                }
            }
        });
        ReplayGameTests.play(context, scene, 1, WHOLE);
    }

    /**
     * A death scene played in a test of its own inside this one, on this one's ground, for a failed test cannot be seen from within:
     * its player is killed {@link #KILLED_AFTER} ticks after it stands in the scene, and that test has to be closed within
     * {@link #CLOSED_WITHIN} ticks of it, failed, in the words the gate's readers look for.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "replayDeathCloses", tickLimit = 1700)
    public void aReplayWhosePlayerDiesEndsWithItsDeath(TestContext context) {
        String name = "Diesearly";
        var scene = ReplayGameTests.pennedScene(context, name, 4242, null);
        scene.addProperty("goal", "NONE");
        scene.addProperty("cause", "Diesearly was slain by Zombie");
        var outer = ReplayGameTests.testOf(context);
        context.assertTrue(outer != null, "Its own test");
        var inner = new net.minecraft.test.GameTestState(new net.minecraft.test.TestFunction("replayDeathInner", "replaydeathinner", FixtureGround.FIELD,
                net.minecraft.util.BlockRotation.NONE, 1600, 0L, true, false, 1, 1, true, on -> ReplayGameTests.play(on, scene, 1, 1000)),
                net.minecraft.util.BlockRotation.NONE, context.getWorld(), net.minecraft.test.TestAttemptConfig.once());
        // Where this test stands, and its structure block.
        for (var field : net.minecraft.test.GameTestState.class.getDeclaredFields()) {
            if (field.getType() != BlockPos.class && field.getType() != net.minecraft.block.entity.StructureBlockBlockEntity.class) continue;
            try {
                field.setAccessible(true);
                field.set(inner, field.get(outer));
            } catch (ReflectiveOperationException unreadable) {
                throw new IllegalStateException(unreadable);
            }
        }
        inner.initializeImmediately().startCountdown(0);
        String played = ReplayGameTests.replayName(null, name, 4242, 1);
        long[] seen = {-1}, killed = {-1};
        context.createTimedTaskRunner().createAndAdd(() -> {
            long tick = context.getTick();
            inner.tick(null);
            var body = context.getWorld().getServer().getPlayerManager().getPlayer(played);
            if (killed[0] < 0 && body != null && body.squaredDistanceTo(Vec3d.of(context.getAbsolutePos(BlockPos.ORIGIN.up())).add(16.5, 4, 16.5)) < 1) {
                if (seen[0] < 0) seen[0] = tick;
                if (tick - seen[0] == KILLED_AFTER) {
                    context.assertTrue(!inner.isCompleted(), "Its test still open before it dies: " + inner.getThrowable());
                    body.damage(context.getWorld().getDamageSources().outOfWorld(), Float.MAX_VALUE);
                    killed[0] = tick;
                }
            }
            if (!inner.isCompleted() && tick < 1650) context.assertTrue(false, "Still running");
            String said = inner.getThrowable() == null ? "nothing" : inner.getThrowable().getMessage();
            long after = killed[0] < 0 ? -1 : tick - killed[0];
            KindredMod.LOGGER.info("Replay death fixture: closed {} ticks after its death, failed {}, saying: {}", after, inner.isFailed(), said);
            if (after < 0 || after > CLOSED_WITHIN || !inner.isFailed() || !said.equals("Replay 1: " + played + " fell out of the world; died again, as it did (Diesearly was slain by Zombie)")) {
                ReplayGameTests.failNow(context, "Closed " + after + " ticks after its death, failed " + inner.isFailed() + ", saying: " + said);
            }
        }).completeIfSuccessful();
    }

    private static final int KILLED_AFTER = 200, CLOSED_WITHIN = 20;
}
