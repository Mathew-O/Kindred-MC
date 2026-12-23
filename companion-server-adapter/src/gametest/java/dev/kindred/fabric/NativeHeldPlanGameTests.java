package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/**
 * In plain terms: an AI player asked again and again for the same way, with nothing changed since it last worked it out,
 * gives the answer it has, instead of working out the same long way each time while the server waits.
 *
 * Technical, STAGED (F-25c6k1b): {@link NativeFutilePlanGameTests}' island in its lava moat, the player at its middle with no
 * blocks and no tool, the target across the moat: every plan is partial at {@link PortalRunCampaign#ROUTE_NODES} positions and
 * ends some 25 nearer, at the island's edge, so F-25c6k1's wait never begins. The way is asked for each tick straight from
 * the campaign, its step never dispatched. An ask of {@value #PLANNED_NANOS} ns or more planned: a capped plan takes
 * milliseconds, a kept answer microseconds. Passes when {@value #ASKED} asks plan {@value #MOST} times at most, every answer
 * the same. GUARDS, each of which must plan at the very next ask: a block set down on the way, a slot filled, the step over,
 * and {@value #HELD} ticks gone by; and after each, the answer kept again.
 */
public final class NativeHeldPlanGameTests implements FabricGameTest {
    static final int ASKED = 100, MOST = 10;
    /** {@code PortalRunCampaign.HELD_TICKS}, written out so that the case runs on main too. */
    static final int HELD = 200;
    static final long PLANNED_NANOS = 2_000_000;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "heldPlan", tickLimit = 1_200)
    public void askedForTheSameWayWithNothingChangedItPlansItOnce(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] o = new BlockPos[1];
        int[] phase = {0}, in = {0}, planned = {0}, slow = {0};
        String[] wrong = {null};
        boolean[] logged = {false};
        @SuppressWarnings("unchecked") Optional<PortalRunCampaign.Task>[] first = new Optional[1];
        StringBuilder told = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Keepsplan"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    int middle = NativeFutilePlanGameTests.ISLAND_MIDDLE;
                    o[0] = context.getAbsolutePos(new BlockPos(middle, 21, middle)).toImmutable();
                    NativeFutilePlanGameTests.island(context, o[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(o[0].getX() + 0.5, o[0].getY(), o[0].getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o[0]), "On the island"))
                .createAndAdd(() -> context.runAtEveryTick(() -> {
                    if (wrong[0] != null || phase[0] > 8 || f.player() == null || !f.player().isOnGround()) return;
                    // 0: asked over and over. 1, 3, 5, 7: something changed, so the very next ask plans. 2, 4, 6, 8: kept again.
                    if (in[0] == 0) switch (phase[0]) {
                        case 1 -> context.getWorld().setBlockState(o[0].add(10, 0, 0), Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                        case 3 -> f.player().getInventory().setStack(9, new ItemStack(Items.FEATHER));
                        case 5 -> f.runtime.campaignForTest(f.id).taskFinished(first[0].orElseThrow(), true, context.getTick());
                        case 7 -> { if (context.getTick() - planned[0] <= HELD) return; }
                        default -> { }
                    }
                    f.runtime.campaignForTest(f.id).observe(f.player());
                    long began = System.nanoTime();
                    var answer = ask(f, o[0]);
                    boolean plans = System.nanoTime() - began >= PLANNED_NANOS;
                    if (plans) planned[0] = (int) context.getTick();
                    in[0]++;
                    if (phase[0] == 0) {
                        if (first[0] == null) first[0] = answer;
                        if (plans) slow[0]++;
                        if (answer.isEmpty() || !answer.equals(first[0])) wrong[0] = "Ask " + in[0] + " gave " + answer + ", the first " + first[0];
                        if (in[0] < ASKED) return;
                        told.append(slow[0]).append(" of ").append(ASKED).append(" asks planned");
                    } else if (phase[0] % 2 == 1) {
                        told.append("; change ").append(phase[0] / 2 + 1).append(plans ? " planned" : " NOT planned");
                        if (!plans) wrong[0] = "Change " + (phase[0] / 2 + 1) + " did not plan at the next ask";
                        first[0] = answer;
                    } else if (in[0] < 5) {
                        if (plans) slow[0]++;
                        return;
                    }
                    phase[0]++;
                    in[0] = 0;
                }))
                .createAndAdd(() -> context.assertTrue(wrong[0] != null || phase[0] > 8, "Asked: phase " + phase[0]))
                .createAndAdd(() -> {
                    String said = told + "; " + slow[0] + " plans with nothing changed in all" + (wrong[0] == null ? "" : "; " + wrong[0]);
                    if (!logged[0]) KindredMod.LOGGER.info("Held plan fixture: {}", said);
                    logged[0] = true;
                    context.assertTrue(wrong[0] == null && slow[0] <= MOST, said);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static Optional<PortalRunCampaign.Task> ask(NativePaidSkillsGameTests.Fixture f, BlockPos o) {
        BlockPos target = o.add(42, 0, 0);
        return f.runtime.campaignForTest(f.id).buildRoute(f.runtime.nativeBodyForTest(f.id), target,
                at -> at.getSquaredDistance(target) <= 3 * 3, false, "Make a way over");
    }
}
