package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.VineBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/**
 * In plain terms: a player hanging on a vine high above the ground does not cut that vine to get at a stone behind it.
 *
 * STAGED (F-25c4ii): a stone wall {@value #HIGH} blocks high with a plant down its face, and a player with a stone pickaxe put on the plant {@value #UP} blocks up,
 * left to its own goal, its first want being stone. It is moved by nothing but itself. Vine holds to the wall, so what is below a cut stays; a cave vine hangs
 * from above, so all below a cut goes with it. The control has no goal: it slides down.
 * Good: no plant gone from its own two cells while its feet are off the ground, and no harm from a fall.
 */
public final class NativeVineItHangsOnGameTests implements FabricGameTest {
    static final int HIGH = 24, UP = 20, WATCHED = 400;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "hangsOnVine", tickLimit = WATCHED + 400)
    public void hangingOnAVineItsPlanDoesNotCutIt(TestContext context) { hang(context, "Viner", false, true); }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "hangsOnCaveVine", tickLimit = WATCHED + 400)
    public void hangingOnACaveVineItsPlanDoesNotCutIt(TestContext context) { hang(context, "Caver", true, true); }

    /** The control: the same cave vine with no goal. What a fall costs it, if anything, is not the plant's own doing. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "hangsIdle", tickLimit = WATCHED + 400)
    public void withNoGoalItSlidesDownUnharmed(TestContext context) { hang(context, "Idler", true, false); }

    private static void hang(TestContext context, String name, boolean cave, boolean goal) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 500);
        BlockPos foot = context.getAbsolutePos(new BlockPos(20, 4, 20)).toImmutable();
        int[] n = {0}, cuts = {0}, waited = {0};
        double[] fell = {0}, cutAt = {Double.NaN};
        float[] least = {20};
        boolean[] stood = {false};
        String[] said = {"", ""};
        BlockPos[] own = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                // A player just joined takes no harm for its first 60 ticks: a fall then would say nothing.
                .createAndAdd(() -> context.assertTrue(++waited[0] > 100, "Its first ticks' immunity over"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, foot.add(-3, -2, -3), foot.add(3, HIGH + 4, 3));
                    for (BlockPos at : BlockPos.iterate(foot.add(-2, -1, -2), foot.add(2, HIGH + 2, 2)))
                        world.setBlockState(at, (at.getY() < foot.getY() || at.getZ() < foot.getZ() || at.getY() >= foot.getY() + HIGH ? Blocks.STONE : Blocks.AIR).getDefaultState(), Block.NOTIFY_LISTENERS);
                    for (int k = HIGH - 1; k >= 0; k--) world.setBlockState(foot.up(k), !cave ? Blocks.VINE.getDefaultState().with(VineBlock.NORTH, true)
                            : k > 0 ? Blocks.CAVE_VINES_PLANT.getDefaultState() : Blocks.CAVE_VINES.getDefaultState(), Block.NOTIFY_LISTENERS);
                    var player = f.player();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.refreshPositionAndAngles(foot.getX() + 0.5, foot.getY() + UP, foot.getZ() + 0.4, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    if (goal && f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) != 1) throw new GameTestException("Goal not accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    var world = context.getWorld();
                    int t = ++n[0];
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "It died after " + t + " ticks, its plant cut " + cuts[0] + " time(s) from " + cutAt[0] + " up; " + said[0]);
                    double up = player.getY() - foot.getY();
                    // Its own two cells of the tick before, a plant in them then: gone now, and its feet still in the air, it was cut from under it.
                    if (own[0] != null && !stood[0] && !player.isOnGround()) for (int k = 0; k < 2; k++) {
                        BlockPos at = own[0].up(k);
                        if (at.getY() < foot.getY() + HIGH && !world.getBlockState(at).isIn(BlockTags.CLIMBABLE)) {
                            if (cuts[0]++ == 0) {
                                cutAt[0] = up;
                                said[1] = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                            }
                            own[0] = null;
                            break;
                        }
                    }
                    stood[0] |= player.isOnGround() && up < 1;
                    BlockPos feet = player.getBlockPos();
                    own[0] = world.getBlockState(feet).isIn(BlockTags.CLIMBABLE) && world.getBlockState(feet.up()).isIn(BlockTags.CLIMBABLE) ? feet.toImmutable() : null;
                    fell[0] = Math.max(fell[0], player.fallDistance);
                    least[0] = Math.min(least[0], player.getHealth());
                    said[0] = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                    String now = String.format(Locale.ROOT, "%d ticks, %.1f up, its plant cut %d time(s), the first %.1f up, longest fall %.1f, least health %.1f", t, up, cuts[0], cutAt[0], fell[0], least[0]);
                    context.assertTrue(t >= WATCHED, now);
                    KindredMod.LOGGER.info("HANGSON {} {}: {}; as it was cut: {}; last: {}", name, cuts[0] == 0 && least[0] >= 20 ? "held" : "FAILED", now, said[1], said[0]);
                    if (cuts[0] > 0 || least[0] < 20) FixtureGround.failNow(context, now + "; as it was cut: " + said[1]);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
