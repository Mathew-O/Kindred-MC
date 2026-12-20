package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * In plain terms: a GameTest of a lit portal far straight below with no way down to it (F-25c6k). The team's portal
 * was cast at the lava's level and its caster's way down is gone; the player stands on the surface right above it,
 * with picks. It digs its way down to the portal and goes through, rather than walking about on the surface for the
 * rest of the run.
 *
 * Technical: F-25c6k, STAGED after e40c8-2933f74's 8675309 Echo and 606 Sol (and e40c7's 303, 8675309 and 20261030
 * Echo). Echo stood at 48, 89, 219 over its portal at 47, -8, 219 (Sol at 301, 68, -65 over 301, -29, -65): "Walk to
 * the portal" completed where it stood (2,226 times; 360 "No walkable route"), and "Make a way to the portal" planned a
 * partial way (2,500 positions) that only walked, since the route planner has no step that digs down; then "no way on
 * from here - Climb to find another way", and again (14,857 and 11,881 "Walk to the portal" goal lines). Staged: a
 * sealed block of stone raised clear of the world's floor, the chamber and the frame lit in it 48 below the surface,
 * no stair or shaft to it, the portal handed over as the player's own (as a cast or a teammate's adopted one is), and
 * the kit the End goal's crossing fixture gives.
 */
public final class NativeSealedPortalGameTests implements FabricGameTest {
    /** How far below the surface the chamber's floor is: past the walk into the portal's six, as on the seeds. */
    static final int DEPTH = 48;
    /** The shallow scene's: the portal's foot (a block over the floor) eight below the feet, one past the trigger's seven. */
    static final int SHALLOW = 9;

    /**
     * The control: the same block and kit, the lit frame on the surface twenty off, a walk on the flat. Walked to and
     * entered, as before F-25c6k: it never goes below the surface it stands on, so no dig down to it.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalControl", tickLimit = 3000)
    public void aLitPortalOnTheSameLevelIsWalkedToAndEnteredWithoutDigging(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        int[] lowest = {Integer.MAX_VALUE};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Strider"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    FixtureGround.keep(context, new BlockPos(o.getX() - 6, o.getY() - 6, o.getZ() - 6), new BlockPos(o.getX() + 26, o.getY() + 6, o.getZ() + 6));
                    for (int x = -6; x <= 26; x++) for (int z = -6; z <= 6; z++) {
                        for (int y = o.getY() - 6; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
                        for (int y = o.getY(); y <= o.getY() + 6; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = new BlockPos(o.getX() + 20, o.getY() - 1, o.getZ() - 2);
                    litFrame(world, frame);
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    stage(context, f, o, site);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    if (player.getServerWorld().getRegistryKey() != World.NETHER) lowest[0] = Math.min(lowest[0], player.getBlockY());
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER,
                            "Walked to the portal on the same level and through: at " + player.getBlockPos().subtract(origin[0]).toShortString()
                                    + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    context.assertTrue(lowest[0] >= origin[0].getY(), "Never below the surface it stood on: lowest " + (lowest[0] - origin[0].getY()));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A 4x5 obsidian frame along Z from {@code frame}, its portal lit. */
    private static void litFrame(net.minecraft.server.world.ServerWorld world, BlockPos frame) {
        for (int a = 0; a <= 3; a++) {
            world.setBlockState(frame.south(a), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(a).up(4), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.up(up), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(frame.south(3).up(up), Blocks.OBSIDIAN.getDefaultState());
        }
        var portal = Blocks.NETHER_PORTAL.getDefaultState().with(NetherPortalBlock.AXIS, Direction.Axis.Z);
        for (int a = 1; a <= 2; a++) for (int up = 1; up <= 3; up++) {
            world.setBlockState(frame.south(a).up(up), portal, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    /** The player on the surface at {@code o}, the crossing kit, the portal handed over as its own. */
    private static void stage(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos o, PortalRunCampaign.PortalSite site) {
        context.getWorld().setTimeOfDay(1000);
        var player = f.player();
        player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, -90, 0);
        player.setVelocity(Vec3d.ZERO);
        player.getInventory().clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        f.runtime.campaignForTest(f.id).portalSiteForTest(site);
    }

    /** Forty-eight straight down through sealed stone: dug down to and entered, into the Nether. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortal", tickLimit = 6000)
    public void aLitPortalStraightBelowWithNoWayDownIsDugToAndEntered(TestContext context) {
        sealed(context, "Sinker", DEPTH, false);
    }

    /**
     * The first sealed scene's wider chamber (five across, seven along, six high), kept beside the tight one so both shapes
     * are covered: its open height is a drop no step down takes, so the staircase must stay off it, on its ring.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalWide", tickLimit = 6000)
    public void aLitPortalStraightBelowInAWideChamberIsDugToAndEntered(TestContext context) {
        sealed(context, "Delver", DEPTH, true);
    }

    /**
     * Shallow: the portal's foot eight below the feet and under a block and a half across, just past the trigger's seven
     * (the lead's review of F-25c6k: a descent begun seven below must not end on being near, five above it with stone
     * between). Dug down to its level and entered.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalShallow", tickLimit = 3000)
    public void aLitPortalJustPastTheTriggerBelowIsDugToItsLevelAndEntered(TestContext context) {
        sealed(context, "Shallow", SHALLOW, false);
    }

    /**
     * The sealed scene, its chamber's floor {@code depth} below the surface, the player {@code name}; the chamber tight, or
     * {@code wide}. Its staircases' heading is set to west before the goal, and must be west again once it is across: the
     * descent's ring heading is put back, never left for the stronghold's own descent or a later dig (the lead's review).
     */
    private static void sealed(TestContext context, String name, int depth, boolean wide) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        StringBuilder trace = new StringBuilder();
        int[] ticks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> scene(context, f, origin, depth, wide))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    // Where it was and what it was doing, every 500 ticks, for the failure's message.
                    if (ticks[0]++ % 500 == 0 && player.getServerWorld().getRegistryKey() != World.NETHER) {
                        trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(origin[0]).toShortString()).append(' ')
                                .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    }
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER,
                            "Dug down to the sealed portal " + depth + " down and through, to the Nether: at " + player.getBlockPos().subtract(origin[0]).toShortString()
                                    + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + "; trace " + trace);
                })
                .createAndAdd(() -> {
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    var heading = f.runtime.campaignForTest(f.id).digHeading();
                    context.assertTrue(heading == Direction.WEST, "Its staircases' heading put back after the descent: west, not " + heading);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The sealed scene built and the player staged on it at {@code origin[0]}: the chamber's floor {@code depth} below the
     * surface, tight or {@code wide}, the frame lit, its staircases' heading west.
     */
    private static void scene(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockPos[] origin, int depth, boolean wide) {
        var world = context.getWorld();
        // Raised clear of the world's floor, so the chamber is still above it.
        BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
        int floor = o.getY() - depth;
        // Put back as the test ends, passed or failed (as NativeDeepPortalGameTests does).
        FixtureGround.keep(context, new BlockPos(o.getX() - 6, floor - 2, o.getZ() - 6), new BlockPos(o.getX() + 6, o.getY() + 3, o.getZ() + 6));
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            for (int y = floor - 2; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
            for (int y = o.getY(); y <= o.getY() + 3; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
        }
        // The chamber, sealed: no stair, shaft or tunnel to it. As tight as a cast frame's pit: the frame's own
        // length and height, with a column to stand in on either side of it.
        // The wide one, the first scene's: five across, seven along, six high, on a stone floor.
        int x0 = wide ? -1 : 0, x1 = wide ? 3 : 2, z0 = wide ? -3 : -2, z1 = wide ? 3 : 1, top = wide ? 5 : 4;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = floor; y <= floor + top; y++) {
            world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
        }
        // The frame across the chamber at x 1, lit; its portal one east of the column under the player.
        BlockPos frame = new BlockPos(o.getX() + 1, floor, o.getZ() - 2);
        litFrame(world, frame);
        var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
        stage(context, f, o, site);
        // STAGED: two iron picks, not earned here. A staircase of 48 is some 140 blocks, more than a stone pick's
        // 131, and the crossing's gate wants a spare (two picks): with the crossing kit's two stone picks one wore
        // out at Y 3 of 0 and the goal went back to its Prepare stage for a spare (F-25c6k's evidence).
        f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
        f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
        f.runtime.campaignForTest(f.id).digHeading(Direction.WEST);
    }

    /**
     * A descent stopped half way (the lead's review of F-25c6k): the Sinker scene, its goal set to none once it has dug six
     * down with its descent open. The descent ends with it, and its staircases' heading is west again at once, not the ring
     * heading round the portal that a later dig would go along.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalStopped", tickLimit = 3000)
    public void aDescentToItsPortalStoppedHalfWayPutsItsHeadingBack(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        Direction[] ring = new Direction[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Stopper"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> scene(context, f, origin, DEPTH, false))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign.stronghold().descentOpenForTest() && f.player().getBlockY() <= origin[0].getY() - 6,
                            "A descent open and six down: at " + f.player().getBlockPos().subtract(origin[0]).toShortString() + " - "
                                    + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    ring[0] = campaign.digHeading();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NONE) == 1, "Goal set to none"))
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    var heading = campaign.digHeading();
                    context.assertTrue(!campaign.stronghold().descentOpenForTest(), "The descent ended with the goal");
                    context.assertTrue(heading == Direction.WEST, "Its staircases' heading put back when stopped half way: west, not " + heading
                            + " (the ring's was " + ring[0] + ")");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
