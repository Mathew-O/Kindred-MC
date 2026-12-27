package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** What it dug down to its portal it can walk back up, with nothing to dig or place with (F-25c6k24a). */
public final class NativeStairsBackUpGameTests implements FabricGameTest {
    /** The portal's foot below the surface: within one walk's length back up. */
    static final int DEPTH = 40;
    private static final int DOWN = 5000, UP = 1500;

    /**
     * In plain terms: a player that dug down to its portal and lost its tools can walk back up its own stairs.
     *
     * Technical: F-25c6k24a. STAGED: F-25c6k6's ground with the portal {@value #DEPTH} down, its goal begun over the portal's
     * column. At the portal's level the goal is stopped, everything it holds is taken, and it is sent to where it began. The
     * next two come from 12 off to the west and to the east, and begin the dig some way out.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stairsBackUpOver", tickLimit = DOWN + UP + 300)
    public void fromRightOverItsPortalItCanWalkBackUp(TestContext context) {
        run(context, "Stairover", 0, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stairsBackUpWest", tickLimit = DOWN + UP + 300)
    public void fromTheWestItCanWalkBackUp(TestContext context) {
        run(context, "Stairwest", -12, 0);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stairsBackUpEast", tickLimit = DOWN + UP + 300)
    public void fromTheEastItCanWalkBackUp(TestContext context) {
        run(context, "Staireast", 12, 0);
    }

    private static void run(TestContext context, String name, int east, int south) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, DOWN + UP + 200);
        BlockPos[] origin = new BlockPos[1], foot = new BlockPos[1];
        int[] ticks = new int[1], begun = {-1}, dug = new int[1], up = new int[1], walks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).up(100).toImmutable();
                    int wide = NativeDigBudgetGameTests.WIDE;
                    FixtureGround.keep(context, o.add(-wide, -DEPTH - 3, -wide), o.add(wide, 8, wide));
                    NativeDigBudgetGameTests.ground(context, o, false, DEPTH);
                    BlockPos frame = o.add(1, -DEPTH - 1, -2);
                    NativeSealedPortalGameTests.litFrame(context.getWorld(), frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(east, 0, south), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    for (int slot : new int[] {1, 2}) f.player().getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(east, 0, south)), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    BlockPos at = f.player().getBlockPos().subtract(origin[0]);
                    if (begun[0] < 0 && at.getY() < 0) begun[0] = ticks[0];
                    context.assertTrue(at.getY() <= -DEPTH + 1, "STAGING: down at the portal's level within " + DOWN + " ticks, at " + at.toShortString());
                    f.runtime.startGoal(f.source, f.id, SurvivalGoal.NONE);
                    f.player().getInventory().clear();
                    foot[0] = at.toImmutable();
                    int wide = NativeDigBudgetGameTests.WIDE;
                    for (BlockPos p : BlockPos.iterate(-wide, -DEPTH + 4, -wide, wide, -1, wide)) if (context.getWorld().getBlockState(origin[0].add(p)).isAir()) dug[0]++;
                    KindredMod.LOGGER.info("STAIRS {} down at {} in {} ticks from its first step down, {} blocks dug above the portal's chamber", name, foot[0].toShortString(), ticks[0] - begun[0], dug[0]);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos to = origin[0].add(east, 0, south), at = f.player().getBlockPos().subtract(origin[0]);
                    if (up[0]++ % 40 == 0) walks[0] += f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(to.getX()),
                            "y", String.valueOf(to.getY()), "z", String.valueOf(to.getZ()), "range", "1"));
                    context.assertTrue(at.getY() >= -1, "Back up its own stairs within " + UP + " ticks: at " + at.toShortString() + " after " + up[0] + ", from " + foot[0].toShortString() + ", "
                            + walks[0] + " walks asked");
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("STAIRS {} back up in {} ticks, {} walks asked", name, up[0], walks[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
