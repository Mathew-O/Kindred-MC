package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * In plain terms: a player shut in rock on its way to its portal keeps to one way out, rather than dig a block along and a block up by
 * turns.
 *
 * Technical: F-25c4fm, STAGED after e40c14's circles. A pocket in a block of rock, its lit portal in a chamber of its own with no way
 * between them; the goal starts with the crossing kit, so that its Prepare is over, and as it first makes for the portal the case's own
 * pack is given and its spare pickaxe given up. Each case counts the changes between the climb for another way and the steps to the
 * portal in the player's goal.
 */
public final class NativeWalkOrClimbGameTests implements FabricGameTest {
    private static final int WATCH = 5_000;

    /** STAGED (a): with pickaxes, the portal twenty-four along on its own level through rock. Through it, with few changes. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkOrClimbRefused", tickLimit = WATCH + 400)
    public void itsWalkRefusedItMakesItsWayAndDoesNotClimb(TestContext context) {
        scene(context, "Tunneller", 24, 0, true, false, Blocks.STONE, false);
    }

    /** STAGED (b): no pickaxe and no makings, its portal above it and along. Up and out under the sky by hand, with few changes. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkOrClimbBare", tickLimit = WATCH + 400)
    public void bareHandedBelowItsPortalItClimbsOut(TestContext context) {
        scene(context, "Barehand", 24, 5, false, false, Blocks.DIRT, true);
    }

    /** STAGED (c), a guard: with pickaxes, obsidian all round but upward. No made way gains; the climb still gets it out. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkOrClimbNoGain", tickLimit = WATCH + 400)
    public void whereNoMadeWayGainsItStillClimbsOut(TestContext context) {
        scene(context, "Walled", 24, 0, true, true, Blocks.STONE, true);
    }

    /** STAGED (d): with pickaxes, seven blocks of rock between it and its portal's chamber. Through them, not up. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "walkOrClimbOpens", tickLimit = WATCH + 400)
    public void aFewBlocksFromItsPortalItGoesThroughNotUp(TestContext context) {
        scene(context, "Opener", 12, 0, true, false, Blocks.STONE, false);
    }

    private static void scene(TestContext context, String name, int along, int above, boolean pickaxes, boolean shell, Block rock, boolean out) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 200);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], switches = new int[1], highest = {0};
        String[] last = {""};
        boolean[] given = new boolean[1];
        StringBuilder trace = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    if (origin[0] != null) return; // A step is asked again until it passes: the rock is laid once.
                    var world = context.getWorld();
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(20, 9, 30)).toImmutable();
                    // Nine of rock over its floor, open sky above that.
                    for (BlockPos p : BlockPos.iterate(o.add(-16, -8, -20), o.add(48, 8, 20))) world.setBlockState(p, rock.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
                    if (shell) for (BlockPos p : BlockPos.iterate(o.add(-4, -4, -4), o.add(4, 8, 4))) {
                        BlockPos d = p.subtract(o);
                        if (Math.abs(d.getX()) == 4 || Math.abs(d.getZ()) == 4 || d.getY() == -4) world.setBlockState(p, Blocks.OBSIDIAN.getDefaultState());
                    }
                    for (BlockPos p : BlockPos.iterate(o.add(-1, 0, -1), o.add(1, 2, 1))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    BlockPos frame = o.add(along, above - 1, -2);
                    for (BlockPos p : BlockPos.iterate(frame.add(-1, 1, 0), frame.add(1, 4, 3))) world.setBlockState(p, Blocks.AIR.getDefaultState());
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its pocket"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Through the portal"),
                        "Its Prepare over and on its way to the portal: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    if (given[0]) return;
                    given[0] = true;
                    f.runtime.campaignForTest(f.id).followUps().spareGivenUpForTest();
                    var inventory = f.player().getInventory();
                    if (!pickaxes) for (int s = 0; s < inventory.size(); s++) if (inventory.getStack(s).isIn(ItemTags.PICKAXES)) inventory.setStack(s, ItemStack.EMPTY);
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Its body still there; " + trace);
                    int at = ticks[0]++;
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    String now = goal.contains("Climb to find another way") || goal.contains("Climb toward the surface") ? "up" : goal.contains("the portal") ? "on" : last[0];
                    if (!last[0].isEmpty() && !now.equals(last[0])) switches[0]++;
                    last[0] = now;
                    BlockPos where = player.getBlockPos().subtract(origin[0]);
                    if (!through) highest[0] = Math.max(highest[0], where.getY());
                    if (at % 500 == 0) trace.append(at).append(": ").append(where.toShortString()).append(' ').append(goal).append("; ");
                    boolean done = out ? !through && where.getY() >= 9 && context.getWorld().isSkyVisible(player.getBlockPos()) || through : through;
                    context.assertTrue(at <= WATCH && done, (out ? "Out under the sky" : "Through its portal") + " in " + WATCH + " ticks: at " + where.toShortString() + ", highest " + highest[0]
                            + ", changes " + switches[0] + "; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("WALKORCLIMB {} there in {}, {} changes, highest {}", name, ticks[0], switches[0], highest[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
