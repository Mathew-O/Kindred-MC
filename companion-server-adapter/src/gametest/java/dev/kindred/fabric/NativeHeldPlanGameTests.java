package dev.kindred.fabric;

import dev.kindred.core.EditPolicy;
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
                        case 5 -> f.runtime.campaignForTest(f.id).taskFinished(first[0].orElseThrow(), true, context.getWorld().getServer().getTicks());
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

    /**
     * STAGED: a kept answer's bridge stops short, after another way was planned in between: the cell it stopped at is set
     * aside, as when the way was planned again at each ask. A player on a pillar between two others, cobblestone in hand; a
     * bridge east asked for, one west, the one east again (kept), and its run over, stuck three cells out. Only the
     * campaign's note of its last edit ties that report to this way: a run is asked for by the cell it starts from.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "heldPlanAside", tickLimit = 600)
    public void aKeptAnswersStepThatFailsHasItsCellSetAside(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40)).toImmutable();
        String[] result = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Keepsaside"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-12, -6, -12), o.add(12, 6, 12));
                    for (BlockPos at : BlockPos.iterate(o.add(-12, -6, -12), o.add(12, 6, 12))) context.getWorld().setBlockState(at, Blocks.AIR.getDefaultState());
                    for (int y = -6; y < 0; y++) context.getWorld().setBlockState(o.add(0, y, 0), Blocks.STONE.getDefaultState());
                    for (int x : new int[] {-6, 6}) for (int y = -6; y < 0; y++) context.getWorld().setBlockState(o.add(x, y, 0), Blocks.STONE.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 64));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(o), "Between the pillars"))
                .createAndAdd(() -> {
                    // Once: a step that fails is run again each tick, and a second try, its plans made afresh, tells nothing.
                    if (result[0] != null) return;
                    result[0] = "";
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.observe(f.player());
                    var east = edit(f, o.add(6, 0, 0));
                    var west = edit(f, o.add(-6, 0, 0));
                    context.assertTrue(east.isPresent() && west.isPresent() && !east.equals(west) && east.get().skill().equals("native_bridge"), "Two bridges: " + east + ", " + west);
                    long given = campaign.heldPlansGiven;
                    context.assertTrue(edit(f, o.add(6, 0, 0)).equals(east), "The way east again, the same");
                    context.assertTrue(campaign.heldPlansGiven == given + 1, "The way east again, kept and not planned");
                    BlockPos cell = o.add(3, 0, 0);
                    boolean before = campaign.blocked(cell);
                    campaign.bridgeEnded(java.util.Map.of("stopped_at", cell.toShortString(), "reason", "stuck"));
                    // On the server's clock, the campaign's own: on the test's, a set-aside is long over once the server has run a minute.
                    campaign.taskFinished(east.get(), false, context.getWorld().getServer().getTicks());
                    result[0] = !before && campaign.blocked(cell) ? "set aside" : before ? "set aside before it failed" : "NOT set aside";
                    KindredMod.LOGGER.info("Held plan fixture: the cell the kept bridge stopped at, {}: {}", cell.toShortString(), result[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue("set aside".equals(result[0]), "The cell the kept bridge stopped at: " + result[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static Optional<PortalRunCampaign.Task> edit(NativePaidSkillsGameTests.Fixture f, BlockPos target) {
        return f.runtime.campaignForTest(f.id).buildRoute(f.runtime.nativeBodyForTest(f.id), new EditPolicy.ServerPolicy(true, true), target,
                at -> at.equals(target), "Make a way over");
    }

    private static Optional<PortalRunCampaign.Task> ask(NativePaidSkillsGameTests.Fixture f, BlockPos o) {
        BlockPos target = o.add(42, 0, 0);
        return f.runtime.campaignForTest(f.id).buildRoute(f.runtime.nativeBodyForTest(f.id), target,
                at -> at.getSquaredDistance(target) <= 3 * 3, false, "Make a way over");
    }
}
