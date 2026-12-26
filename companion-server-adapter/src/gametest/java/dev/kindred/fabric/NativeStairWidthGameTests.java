package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a player going up its own stairs does not knock its head on a block beside the way because it stands off the
 * middle of its step, does not walk on off its step when the next was never put down, and does not say it climbed what it did
 * not (F-25c6n17).
 *
 * Technical: F-25c6n17, STAGED. On 31102026 Echo stood 0.35 off its step's middle, its jump rose 0.20 with its head on the brick
 * of the next column, and it walked on over a landing block never set, about 30 down into lava, twice of two; the stair ended
 * COMPLETED. On e40c13 and e40c14 32 of 427 stairs had a jump stopped so. Here a flight goes east from one block in the air,
 * {@value #UP} up, with a block beside each step's cell to set it against, so no filler goes in under it: under each step is
 * nothing. The player has 16 cobblestone and is given the stair as a task, its feet at the start's level.
 *
 * Criteria, committed before any run:
 * <ul>
 *   <li>(a) Beside: two steps; it stands {@value #ASIDE} off to the side, a brick at its head's height in that column. Pass: it
 *   stands on the second step, and was never below where it began. Main is expected to fail at least 7 of 10, the branch
 *   passes at least 19 of 20.</li>
 *   <li>(b) Behind: as (a), {@value #BACK} back from the middle, the brick over the block behind. The same bars.</li>
 *   <li>(c) Short: two steps, and once the first is set its legs are weakened (jump strength {@value #WEAK} of 0.42), so its
 *   second jump falls short of the step, whatever was looked at before it. Pass: {@value #AFTER} ticks after the task's end it is
 *   still at its first step's level, and the task ended COMPLETED with "climbed 1 of 2" in its words. The same bars.</li>
 *   <li>(d) Free, a guard: six steps, nothing near its head, stood in the middle. Pass: it stands on the sixth and was never
 *   below where it began. Main at least 9 of 10, the branch at least 19 of 20, each no more than 2 ticks slower than main's
 *   slowest of ten.</li>
 *   <li>(e) Nothing: two steps, no block beside the first cell, so a filler goes in under it; its legs weakened from the start.
 *   Pass: it was never below where it began, and the task ended BLOCKED: it climbed nothing. The same bars as (a).</li>
 * </ul>
 * (c)'s words and (e) are the lead's, set before any run: a stair that gained a step is progress to who asked for it, one that
 * gained none is not.
 */
public final class NativeStairWidthGameTests implements FabricGameTest {
    static final int UP = 20, AFTER = 40;
    static final double ASIDE = 0.35, BACK = 0.4, WEAK = 0.3;

    private enum Kind { BESIDE, BEHIND, SHORT, FREE, NOTHING }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairWidthBeside", tickLimit = 600)
    public void aBrickBesideItsHeadDoesNotStopItsStair(TestContext context) { climb(context, "Beside", Kind.BESIDE, 2); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairWidthBehind", tickLimit = 600)
    public void aBrickBehindItsHeadDoesNotStopItsStair(TestContext context) { climb(context, "Behind", Kind.BEHIND, 2); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairWidthShort", tickLimit = 600)
    public void aJumpThatFallsShortLeavesItOnItsStepAndSaysSo(TestContext context) { climb(context, "Shortfall", Kind.SHORT, 2); }

    @GameTest(templateName = FixtureGround.FIELD, batchId = "stairWidthFree", tickLimit = 600)
    public void withNothingNearItsHeadItsStairIsAsBefore(TestContext context) { climb(context, "Freely", Kind.FREE, 6); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stairWidthNothing", tickLimit = 600)
    public void aStairThatClimbedNothingSaysSo(TestContext context) { climb(context, "Nothing", Kind.NOTHING, 2); }

    private static void climb(TestContext context, String name, Kind kind, int steps) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] at = {null};
        int[] ticks = {0}, top = {-1}, ended = {-1};
        double[] low = {0};
        String[] told = {null}, result = {""}, task = {""}, words = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = at[0] = f.player().getBlockPos().up(UP).toImmutable();
                    FixtureGround.keep(context, o.add(-2, -UP, -2), o.add(steps + 2, steps + 4, 2));
                    for (BlockPos cell : BlockPos.iterate(o.add(-2, -UP + 1, -2), o.add(steps + 2, steps + 4, 2))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
                    world.setBlockState(o.down(), Blocks.NETHER_BRICKS.getDefaultState());
                    for (int k = kind == Kind.NOTHING ? 2 : 1; k <= steps; k++) world.setBlockState(o.add(k, k - 1, -1), Blocks.NETHER_BRICKS.getDefaultState());
                    if (kind == Kind.BESIDE) world.setBlockState(o.add(0, 2, 1), Blocks.NETHER_BRICKS.getDefaultState());
                    if (kind == Kind.BEHIND) world.setBlockState(o.add(-1, 2, 0), Blocks.NETHER_BRICKS.getDefaultState());
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 16));
                    player.refreshPositionAndAngles(o.getX() + 0.5 - (kind == Kind.BEHIND ? BACK : 0), o.getY(), o.getZ() + 0.5 + (kind == Kind.BESIDE ? ASIDE : 0), -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    if (kind == Kind.NOTHING) player.getAttributeInstance(EntityAttributes.GENERIC_JUMP_STRENGTH).setBaseValue(WEAK);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "On its block"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_stair", Map.of("x", String.valueOf(at[0].getX()),
                        "y", String.valueOf(at[0].getY()), "z", String.valueOf(at[0].getZ()), "dirs", String.join(",", Collections.nCopies(steps, "east")),
                        "slot", "0")) == 1, "Stair accepted"))
                .createAndAdd(() -> {
                    ticks[0]++;
                    var player = f.player();
                    low[0] = Math.min(low[0], player.getY() - at[0].getY());
                    // STAGED: its first step set, its legs weakened for the next.
                    if (kind == Kind.NOTHING || kind == Kind.SHORT && !context.getWorld().getBlockState(at[0].east()).isAir()) {
                        player.getAttributeInstance(EntityAttributes.GENERIC_JUMP_STRENGTH).setBaseValue(WEAK);
                    }
                    BlockPos last = at[0].add(steps, steps, 0);
                    if (top[0] < 0 && player.isOnGround() && player.getBlockPos().equals(last)) top[0] = ticks[0];
                    // Closed, the runner lets its task go: the stair's own, or none, with the runner at an end.
                    String[] now = f.runtime.nativeTaskForTest(f.id);
                    if (task[0].isEmpty()) task[0] = now[0];
                    if (ended[0] < 0 && !task[0].isEmpty() && (now[0].isEmpty() || now[0].equals(task[0])) && Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(now[1])) {
                        ended[0] = ticks[0];
                        result[0] = now[1];
                        words[0] = String.valueOf(f.runtime.nativeLastResult(f.id));
                    }
                    context.assertTrue(ended[0] >= 0 && ticks[0] >= ended[0] + AFTER || ticks[0] >= 400, "Climbing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    if (told[0] == null) {
                        told[0] = "on the top step at " + top[0] + ", ended at " + ended[0] + " (" + result[0] + " " + words[0] + "), lowest " + String.format(java.util.Locale.ROOT, "%.2f", low[0])
                                + ", now " + String.format(java.util.Locale.ROOT, "%.2f", f.player().getY() - at[0].getY()) + " from where it began";
                        KindredMod.LOGGER.info("Stair width fixture {}: {}", name, told[0]);
                        ticks[0] = (int) Math.floor(f.player().getY() - at[0].getY() + 0.01);
                        f.runtime.stop();
                    }
                })
                .createAndAdd(() -> {
                    context.assertTrue(ended[0] >= 0, "It ended: " + told[0]);
                    context.assertTrue(low[0] > -0.5, "Never below where it began: " + told[0]);
                    if (kind == Kind.SHORT) {
                        context.assertTrue(ticks[0] == 1, "Still on its first step: " + told[0]);
                        context.assertTrue(result[0].equals("COMPLETED") && words[0].contains("climbed 1 of 2"), "It says how far it climbed: " + told[0]);
                    } else if (kind == Kind.NOTHING) context.assertTrue(result[0].equals("BLOCKED"), "It doesn't say it climbed: " + told[0]);
                    else context.assertTrue(top[0] >= 0, "On its last step: " + told[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
