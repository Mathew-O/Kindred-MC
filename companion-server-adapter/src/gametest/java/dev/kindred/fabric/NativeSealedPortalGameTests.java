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
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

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
     * Within a block and a half of its portal after a descent and never able to step in (F-25c6k3): the body falls to the
     * plain walk into the portal, and before F-25c6k3 nothing ended it (this failed on F-25c6k's 1c775829, 3 of 3). On the
     * way to the End the campaign's watchdog is off ({@code PortalRunCampaign.nextTask}) and the leg's walk into the portal
     * had no bound of its own; now the leg's headway clock ({@code PortalRunCampaign.legHeadway}) counts it. What it asks for: a stuck spell, counted where the metrics see it, within
     * {@link PortalRunCampaign#STUCK_TICKS} and some, never across. STAGED: once its descent has ended at the
     * portal's level, the body is put in a cell of barrier diagonally beside the portal's foot, 1.4 off, the frame's
     * obsidian on one side, barrier on the others: nothing it may dig, so no step in ever lands.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalCaged", tickLimit = 9000)
    public void withinReachOfItsPortalAndUnableToStepInItsGoalStillEndsInAStuckSpell(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        int[] caged = {-1};
        int[] spellsBefore = new int[1];
        int[] ticks = new int[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Caged"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int floor = o.getY() - SHALLOW;
                    FixtureGround.keep(context, new BlockPos(o.getX() - 6, floor - 2, o.getZ() - 6), new BlockPos(o.getX() + 6, o.getY() + 3, o.getZ() + 6));
                    for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                        for (int y = floor - 2; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
                        for (int y = o.getY(); y <= o.getY() + 3; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = floor; y <= floor + 4; y++) {
                        world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = new BlockPos(o.getX() + 1, floor, o.getZ() - 2);
                    litFrame(world, frame);
                    stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var world = context.getWorld();
                    var player = f.player();
                    // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(player != null, "Its body still there, " + (caged[0] < 0 ? "not yet caged" : (ticks[0] - caged[0]) + " ticks after its cage"));
                    BlockPos o = origin[0];
                    int floor = o.getY() - SHALLOW;
                    // The portal's foot (its lowest block, along Z at x + 1), and the cell diagonally beside it at that level.
                    BlockPos foot = new BlockPos(o.getX() + 1, floor + 1, o.getZ() - 1);
                    BlockPos cell = foot.add(1, 0, -1);
                    if (caged[0] < 0) {
                        context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Not across before it is caged");
                        // Its descent over: down at the portal's level, near it.
                        context.assertTrue(player.getBlockY() <= foot.getY() + 1 && Math.sqrt(player.getBlockPos().getSquaredDistance(foot)) <= 6,
                                "Dug down to the portal's level, near it: at " + player.getBlockPos().subtract(o).toShortString());
                        var barrier = Blocks.BARRIER.getDefaultState();
                        world.setBlockState(cell.down(), barrier);
                        world.setBlockState(cell.up(2), barrier);
                        for (BlockPos side : new BlockPos[] {cell.south(), cell.east(), cell.north()}) {
                            world.setBlockState(side, barrier);
                            world.setBlockState(side.up(), barrier);
                        }
                        world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        world.setBlockState(cell.up(), Blocks.AIR.getDefaultState());
                        player.refreshPositionAndAngles(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5, 0, 0);
                        player.setVelocity(Vec3d.ZERO);
                        caged[0] = ticks[0];
                        spellsBefore[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                        context.assertTrue(false, "Caged; now watching");
                    }
                    ticks[0]++;
                    context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Never across from its cage");
                    context.assertTrue(f.runtime.campaignForTest(f.id).stuckSpells() > spellsBefore[0],
                            "A stuck spell, bounded, within " + (PortalRunCampaign.STUCK_TICKS + 1200) + " ticks of its cage: " + (ticks[0] - caged[0]) + " so far, at "
                                    + player.getBlockPos().subtract(o).toShortString() + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    context.assertTrue(ticks[0] - caged[0] <= PortalRunCampaign.STUCK_TICKS + 1200, "Within the bound: " + (ticks[0] - caged[0]) + " ticks");
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() != World.NETHER, "Never across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * A lit portal twenty off on its own level, inside a closed shell it can never get into (F-25c6k3, slice b): the walk
     * to it, its 96-block legs and its made ways, comes to a stop at the shell's wall ten off, past the walk into the
     * portal's reach, and before F-25c6k3's slice b nothing ended it. On the way to the End the campaign's watchdog is off
     * and the far walk had no bound of its own; now the leg's headway clock ({@link LegHeadwayClock}) counts it. What it
     * asks for: a stuck spell, counted where the metrics see it, within {@link PortalRunCampaign#STUCK_TICKS} and some of
     * the goal's start, and never across. STAGED: the shell is barrier, which nothing may dig or earn, closed all round:
     * floor, walls and roof, so neither a pillar nor a dig gets in.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalShelled", tickLimit = 9000)
    public void aFarPortalItCanNeverReachStillEndsInAStuckSpell(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] origin = new BlockPos[1];
        int[] spellsBefore = {-1};
        int[] ticks = new int[1];
        double[] nearest = {Double.MAX_VALUE};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Shelled"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    FixtureGround.keep(context, new BlockPos(o.getX() - 6, o.getY() - 8, o.getZ() - 14), new BlockPos(o.getX() + 34, o.getY() + 10, o.getZ() + 14));
                    for (int x = -6; x <= 34; x++) for (int z = -14; z <= 14; z++) {
                        for (int y = o.getY() - 6; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
                        for (int y = o.getY(); y <= o.getY() + 10; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = new BlockPos(o.getX() + 20, o.getY() - 1, o.getZ() - 2);
                    litFrame(world, frame);
                    // The shell: a hollow box of barrier round the portal, its faces at x 11 and 29, z -10 and 9, y -7 and 8.
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (int x = 11; x <= 29; x++) for (int z = -10; z <= 9; z++) for (int y = -7; y <= 8; y++) {
                        if (x == 11 || x == 29 || z == -10 || z == 9 || y == -7 || y == 8) world.setBlockState(o.add(x, y, z), barrier);
                    }
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    stage(context, f, o, site);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> {
                    spellsBefore[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(player != null, "Its body still there, " + ticks[0] + " ticks after the goal");
                    ticks[0]++;
                    BlockPos foot = origin[0].add(20, 0, -1);
                    nearest[0] = Math.min(nearest[0], Math.sqrt(player.getBlockPos().getSquaredDistance(foot)));
                    context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Never across: the shell is closed");
                    context.assertTrue(f.runtime.campaignForTest(f.id).stuckSpells() > spellsBefore[0],
                            "A stuck spell, bounded, within " + (PortalRunCampaign.STUCK_TICKS + 2400) + " ticks of the goal: " + ticks[0] + " so far, nearest "
                                    + String.format(java.util.Locale.ROOT, "%.1f", nearest[0]) + ", at " + player.getBlockPos().subtract(origin[0]).toShortString()
                                    + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                })
                .createAndAdd(() -> {
                    context.assertTrue(ticks[0] <= PortalRunCampaign.STUCK_TICKS + 2400, "Within the bound: " + ticks[0] + " ticks");
                    context.assertTrue(nearest[0] > 6, "Never within the walk into the portal's reach: the far walk's spell, nearest "
                            + String.format(java.util.Locale.ROOT, "%.1f", nearest[0]));
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() != World.NETHER, "Never across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: within reach of its portal and unable to step in, a player is counted stuck once for the stall, not
     * once every three minutes for as long as it lasts; the time after that spell still counts as stuck time.
     *
     * Technical: F-25c6k3a1. The caged scene of {@link #withinReachOfItsPortalAndUnableToStepInItsGoalStillEndsInAStuckSpell}
     * (STAGED as there: the shallow sealed scene, then, once its descent has ended at the portal's level, a barrier cell
     * 1.4 off the portal's foot), watched for two more clocks after its first spell. Slice (a)'s walk into the portal
     * restarted its clock at each spell, so a stall it could never end earned a spell every clock: 303 Sol, 21 of them in
     * e40c9. The criterion, fixed before any code: exactly one spell on the walk to the portal over its first spell and two
     * more clocks, its first within {@link PortalRunCampaign#STUCK_TICKS} + 1,200 ticks of the cage, and the time after it
     * latched: {@code legLatchedTicks} up by at least {@link PortalRunCampaign#STUCK_TICKS}.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalCagedStall", tickLimit = FORTRESS_TICKS)
    public void withinReachOfItsPortalAndUnableToStepInItEarnsOneStuckSpellAStall(TestContext context) {
        String name = "Penned";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FORTRESS_TICKS - 200);
        java.util.List<String> spells = new java.util.concurrent.CopyOnWriteArrayList<>();
        watchSpells(context, name, spells);
        BlockPos[] origin = new BlockPos[1];
        int[] caged = {-1};
        int[] ticks = new int[1];
        int[] firstSpell = {-1};
        long[] latchedAtSpell = {-1};
        String spellLine = name + " leg made no headway: " + StrongholdLeg.WALK_TO_PORTAL + ", ";
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int floor = o.getY() - SHALLOW;
                    FixtureGround.keep(context, new BlockPos(o.getX() - 6, floor - 2, o.getZ() - 6), new BlockPos(o.getX() + 6, o.getY() + 3, o.getZ() + 6));
                    for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                        for (int y = floor - 2; y <= o.getY() - 1; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.STONE.getDefaultState());
                        for (int y = o.getY(); y <= o.getY() + 3; y++) world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    for (int x = 0; x <= 2; x++) for (int z = -2; z <= 1; z++) for (int y = floor; y <= floor + 4; y++) {
                        world.setBlockState(new BlockPos(o.getX() + x, y, o.getZ() + z), Blocks.AIR.getDefaultState());
                    }
                    BlockPos frame = new BlockPos(o.getX() + 1, floor, o.getZ() - 2);
                    litFrame(world, frame);
                    stage(context, f, o, new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    f.player().getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var world = context.getWorld();
                    var player = f.player();
                    // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(player != null, "Its body still there, " + (caged[0] < 0 ? "not yet caged" : (ticks[0] - caged[0]) + " ticks after its cage"));
                    BlockPos o = origin[0];
                    int floor = o.getY() - SHALLOW;
                    BlockPos foot = new BlockPos(o.getX() + 1, floor + 1, o.getZ() - 1);
                    BlockPos cell = foot.add(1, 0, -1);
                    if (caged[0] < 0) {
                        context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Not across before it is caged");
                        context.assertTrue(player.getBlockY() <= foot.getY() + 1 && Math.sqrt(player.getBlockPos().getSquaredDistance(foot)) <= 6,
                                "Dug down to the portal's level, near it: at " + player.getBlockPos().subtract(o).toShortString());
                        var barrier = Blocks.BARRIER.getDefaultState();
                        world.setBlockState(cell.down(), barrier);
                        world.setBlockState(cell.up(2), barrier);
                        for (BlockPos side : new BlockPos[] {cell.south(), cell.east(), cell.north()}) {
                            world.setBlockState(side, barrier);
                            world.setBlockState(side.up(), barrier);
                        }
                        world.setBlockState(cell, Blocks.AIR.getDefaultState());
                        world.setBlockState(cell.up(), Blocks.AIR.getDefaultState());
                        player.refreshPositionAndAngles(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5, 0, 0);
                        player.setVelocity(Vec3d.ZERO);
                        caged[0] = ticks[0];
                        context.assertTrue(false, "Caged; now watching");
                    }
                    ticks[0]++;
                    context.assertTrue(player.getServerWorld().getRegistryKey() != World.NETHER, "Never across from its cage");
                    context.assertTrue(spells.stream().anyMatch(l -> l.startsWith(spellLine)), "A stuck spell on the walk to the portal: "
                            + (ticks[0] - caged[0]) + " ticks after its cage - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    firstSpell[0] = ticks[0] - caged[0];
                    latchedAtSpell[0] = f.runtime.campaignForTest(f.id).legLatchedTicks();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    context.assertTrue(f.player() != null, "Its body still there, " + (ticks[0] - caged[0] - firstSpell[0]) + " ticks after its first spell");
                    context.assertTrue(ticks[0] - caged[0] - firstSpell[0] >= 2 * PortalRunCampaign.STUCK_TICKS, "Watching on: "
                            + (ticks[0] - caged[0] - firstSpell[0]) + " of " + 2 * PortalRunCampaign.STUCK_TICKS + " ticks after the first spell");
                })
                .createAndAdd(() -> {
                    long onWalk = spells.stream().filter(l -> l.startsWith(spellLine)).count();
                    long latched = f.runtime.campaignForTest(f.id).legLatchedTicks() - latchedAtSpell[0];
                    KindredMod.LOGGER.info("Caged stall ({}): first spell {} ticks after its cage; over the two clocks after, {} spell(s) on the walk to the portal, "
                            + "{} latched tick(s); lines {}", name, firstSpell[0], onWalk, latched, spells);
                    context.assertTrue(firstSpell[0] <= PortalRunCampaign.STUCK_TICKS + 1200, "Within the bound: " + firstSpell[0] + " ticks");
                    context.assertTrue(onWalk == 1, "One spell on the walk to the portal for the stall, not one every clock: " + onWalk + " - " + spells);
                    context.assertTrue(latched >= PortalRunCampaign.STUCK_TICKS, "The time after it latched, still stuck time: " + latched + " ticks");
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() != World.NETHER, "Never across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Half the inside of the fortress test's shell, each way across: its walls one past this. */
    static final int SHELL_REACH = 6;
    /** The fortress test's tick limit: across, its first spell within {@code STUCK_TICKS} and some, then two more clocks. */
    static final int FORTRESS_TICKS = 14000;
    /** How far east of its feet the fortress's bricks stand, outside its shell: from its wall, still past the blaze search's own 24. */
    static final int FORTRESS_OFF = 34;

    /**
     * In plain terms: in the Nether, a player that has seen a fortress it can never get to, sealed in where it came
     * out, is counted stuck after a while of getting no nearer, rather than walking, building and exploring at it for
     * the rest of the run.
     *
     * Technical: F-25c6k3, slice c. The walk to a fortress it saw ({@code StrongholdLeg.toFortress}: its walk, its made
     * way, its explore on toward it) had no bound of its own, and on the way to the End the campaign's watchdog is off;
     * now the leg's headway clock ({@link LegHeadwayClock}) counts it, and the spell sets that fortress aside. What it
     * asks for: a stuck spell on the walk to that fortress, counted where the metrics see it, within
     * {@link PortalRunCampaign#STUCK_TICKS} and some of the shell; then, watched for two more clocks, no second spell on
     * it (the fortress set aside once, one move elsewhere for the one spell, not a spell every clock); never within 24 of
     * the brick or back across. STAGED: across on its own End goal through a lit portal (stocked as
     * {@link NativeStrongholdGameTests#stockedForTheNether} stocks it), then, at the height it came out at, a closed
     * shell of barrier round its feet (floor, walls, roof; the portal it came out of cleared inside it), which nothing
     * may dig or earn and no mob spawns on; nether bricks {@value #FORTRESS_OFF} east, outside it. STAGED: the remembered
     * brick, one of them written into its knowledge as seen ({@code WorldKnowledge.remember}), since the shell cuts every
     * sight line to it. Every block set is put back as the case ends ({@link FixtureGround#keep}), so no shell or bricks
     * are left for the next Nether test.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalFortress", tickLimit = FORTRESS_TICKS)
    public void aFortressItSawAndCanNeverReachStillEndsInAStuckSpell(TestContext context) {
        String name = "Walled";
        // Its runtime kept on to the limit, not stopped at the fixtures' default 8,000: two clocks after the first spell.
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FORTRESS_TICKS - 200);
        java.util.List<String> spells = new java.util.concurrent.CopyOnWriteArrayList<>();
        watchSpells(context, name, spells);
        BlockPos[] at = new BlockPos[2];
        int[] spellsBefore = {-1};
        int[] ticks = {-1};
        int[] firstSpell = {-1};
        boolean[] across = {false};
        double[] nearest = {Double.MAX_VALUE};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos start = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    BlockPos feet = at[0] = player.getBlockPos().toImmutable();
                    int r = SHELL_REACH + 1;
                    context.assertTrue(feet.getY() - 1 > nether.getBottomY() + NETHER_BEDROCK && feet.getY() + 6 < nether.getLogicalHeight() - NETHER_BEDROCK,
                            "The shell fits between the bedrock floor and roof: at y " + feet.getY());
                    BlockPos min = feet.add(-r, -1, -r), max = feet.add(r, 6, r);
                    BlockPos bricksMin = feet.add(FORTRESS_OFF, 0, -2), bricksMax = feet.add(FORTRESS_OFF, 2, 2);
                    FixtureGround.keep(context, nether, min, max);
                    FixtureGround.keep(context, nether, bricksMin, bricksMax);
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (BlockPos cell : BlockPos.iterate(min, max)) {
                        int x = cell.getX() - feet.getX(), y = cell.getY() - feet.getY(), z = cell.getZ() - feet.getZ();
                        boolean face = y == -1 || y == 6 || Math.abs(x) == r || Math.abs(z) == r;
                        // Without updates to neighbours: a portal block cleared with them breaks the rest of its portal as it goes.
                        nether.setBlockState(cell, face ? barrier : Blocks.AIR.getDefaultState(),
                                net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE);
                    }
                    for (BlockPos cell : BlockPos.iterate(bricksMin, bricksMax)) nether.setBlockState(cell, Blocks.NETHER_BRICKS.getDefaultState());
                    BlockPos brick = at[1] = feet.add(FORTRESS_OFF, 1, 0);
                    nether.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(feet).expand(r + 8), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    f.runtime.campaignForTest(f.id).knowledge().remember(WorldKnowledge.Kind.NETHER_BRICK, brick);
                    player.extinguish();
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 0);
                    spellsBefore[0] = f.runtime.campaignForTest(f.id).stuckSpells();
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0) return;
                        ticks[0]++;
                        if (pl.getServerWorld().getRegistryKey() != World.NETHER) across[0] = true;
                        else nearest[0] = Math.min(nearest[0], Math.sqrt(pl.getBlockPos().getSquaredDistance(at[1])));
                    });
                })
                .createAndAdd(() -> {
                    // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(f.player() != null, "Its body still there, " + ticks[0] + " ticks after its shell");
                    context.assertTrue(!across[0], "Never back across: the shell is closed");
                    context.assertTrue(onFortress(spells, at[1]) > 0,
                            "A stuck spell on the walk to the fortress at " + at[1].toShortString() + ", within " + (PortalRunCampaign.STUCK_TICKS + 2400)
                                    + " ticks of its shell: " + ticks[0] + " so far, nearest " + String.format(java.util.Locale.ROOT, "%.1f", nearest[0])
                                    + ", lines " + spells + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    firstSpell[0] = ticks[0];
                })
                .createAndAdd(() -> {
                    context.assertTrue(firstSpell[0] <= PortalRunCampaign.STUCK_TICKS + 2400, "Within the bound: " + firstSpell[0] + " ticks");
                    context.assertTrue(f.player() != null, "Its body still there, " + (ticks[0] - firstSpell[0]) + " ticks after its first spell");
                    // Two more clocks after the first spell: the fortress set aside, no spell on it again.
                    context.assertTrue(onFortress(spells, at[1]) == 1, "One spell on that fortress, not one every clock: " + spells);
                    context.assertTrue(ticks[0] - firstSpell[0] >= 2 * PortalRunCampaign.STUCK_TICKS, "Watching on: "
                            + (ticks[0] - firstSpell[0]) + " of " + 2 * PortalRunCampaign.STUCK_TICKS + " ticks after the first spell");
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    long setAside = spells.stream().filter(l -> l.startsWith(name + " sets aside the fortress at " + at[1].toShortString())).count();
                    long rescues = spells.stream().filter(l -> l.startsWith("Goal made no progress for ") && near(l, at[0])).count();
                    int counted = campaign.stuckSpells() - spellsBefore[0];
                    KindredMod.LOGGER.info("Fortress spells ({}): first at {} ticks of its shell, watched {} more; {} spell(s) on it, {} counted in stuckSpells, "
                                    + "{} set aside, {} move(s) elsewhere; nearest {}; lines {}", name, firstSpell[0], ticks[0] - firstSpell[0],
                            onFortress(spells, at[1]), counted, setAside, rescues, String.format(java.util.Locale.ROOT, "%.1f", nearest[0]), spells);
                    context.assertTrue(setAside == 1, "The fortress set aside once: " + spells);
                    context.assertTrue(counted == 1, "One stuck spell counted in stuckSpells over the three clocks: " + counted);
                    context.assertTrue(rescues == counted, "One move elsewhere for each spell: " + rescues + " for " + counted);
                    context.assertTrue(nearest[0] > 24, "Never within the blaze search's 24 of the brick: nearest "
                            + String.format(java.util.Locale.ROOT, "%.1f", nearest[0]));
                    context.assertTrue(!across[0], "Never back across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** How far above the Nether's bedrock floor, and below its bedrock roof, the fortress test's shell stays. */
    static final int NETHER_BEDROCK = 5;

    /**
     * Whether a "Goal made no progress for N ticks near X, Y, Z" line is this test's: near its shell. The line names no
     * player, and the class's other batches log it too.
     */
    private static boolean near(String line, BlockPos shell) {
        var m = java.util.regex.Pattern.compile(" near (-?\\d+), (-?\\d+), (-?\\d+) ").matcher(line);
        if (!m.find()) return false;
        BlockPos at = new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        return at.getSquaredDistance(shell) <= (SHELL_REACH + 4) * (SHELL_REACH + 4);
    }

    /** How many of {@code lines} are a stuck spell on the walk to the fortress at {@code brick}. */
    private static long onFortress(java.util.List<String> lines, BlockPos brick) {
        return lines.stream().filter(l -> l.contains(" leg made no headway: " + StrongholdLeg.WALK_TO_FORTRESS + ", " + brick.toShortString())).count();
    }

    /**
     * {@code name}'s "leg made no headway" and "sets aside the fortress" lines (F-25c6k3), and the campaign's "Goal made
     * no progress … on its way to the End" lines (its move elsewhere, which names no player: {@link #near} picks this
     * test's), as logged, until the case ends.
     */
    private static void watchSpells(TestContext context, String name, java.util.List<String> spells) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("legSpells-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " leg made no headway: ") || line.startsWith(name + " sets aside the fortress at ")
                        || line.startsWith("Goal made no progress for ") && line.contains(" on its way to the End")) spells.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }

    /**
     * The sealed scene, its chamber's floor {@code depth} below the surface, the player {@code name}; the chamber tight, or
     * {@code wide}. Its staircases' heading is set to west before the goal, and must be west again once it is across: the
     * descent's ring heading is put back, never left for the stronghold's own descent or a later dig (the lead's review).
     */
    /**
     * F-25c6k2: the sealed scene, 48 down in the tight chamber, with only the crossing kit's two stone picks. A staircase
     * of 48 breaks some 140 blocks, more than a stone pick's 131; on F-25c6k's check one pick wore out at Y 3 of the
     * portal's 0, the crossing's gate ({@code prepared()}, two picks) sent the goal back to its Prepare stage for a spare,
     * and it climbed back up the staircase. Asked of it: through to the Nether by the tick limit; once its descent is
     * under way (four below where it began), never back above that; and the descent begun exactly once (F-25c6k's own
     * "begun" line). STAGED, and only these: the sealed scene (its portal handed over as the player's own), the crossing
     * kit with its two stone picks, and an oak (five logs, its leaves) on the surface four off. All else is earned.
     * The limit, from the design: the staircase breaks some 144 blocks (three a step down: the step's two cells and the
     * one over its head, 2.98 a block on F-25c6k's check), a stone pick some 12 ticks a block of stone, so about 1,700
     * ticks and its steps about 2,500; a spare from the oak, two logs by hand at some 200 ticks each, planks, sticks, a
     * table placed and the pick, about 1,000 with its walks; the walk and made way that come first, the way into the
     * portal and the crossing, about 1,000. Some 4,500 in all; 12,000 leaves more than twice that.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sealedPortalStonePicks", tickLimit = 12000)
    public void withOnlyStonePicksASealedPortalFarBelowIsDugToWithoutClimbingBack(TestContext context) {
        // Its runtime kept to the test's own limit, not the fixture's default stop at 8,000.
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 12000);
        BlockPos[] origin = new BlockPos[1];
        StringBuilder trace = new StringBuilder();
        int[] ticks = new int[1];
        // The lowest Y it has reached since its descent began, and the first Y above start - 4 after it was under way.
        int[] lowest = {Integer.MAX_VALUE};
        int[] climbedTo = {Integer.MIN_VALUE};
        String name = "Hewer";
        List<String> begun = new CopyOnWriteArrayList<>();
        List<String> ends = new CopyOnWriteArrayList<>();
        watchDescent(context, name, begun, ends);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    scene(context, f, origin, DEPTH, false);
                    // The crossing kit's own picks back in place of the scene's iron ones.
                    f.player().getInventory().setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    f.player().getInventory().setStack(2, new ItemStack(Items.STONE_PICKAXE));
                    // An oak on the surface, four east and four south of the player.
                    var world = context.getWorld();
                    BlockPos trunk = origin[0].add(4, 0, 4);
                    FixtureGround.keep(context, trunk.add(-2, 0, -2), trunk.add(2, 7, 2));
                    var leaves = Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT, true);
                    for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 3; y <= 6; y++) {
                        if (Math.abs(x) + Math.abs(z) > (y >= 5 ? 1 : 3)) continue;
                        world.setBlockState(trunk.add(x, y, z), leaves);
                    }
                    for (int y = 0; y <= 4; y++) world.setBlockState(trunk.up(y), Blocks.OAK_LOG.getDefaultState());
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "On the surface"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    // At the limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(player != null, "Its body still there: begun " + begun.size() + ", ends " + ends
                            + (climbedTo[0] == Integer.MIN_VALUE ? "" : ", climbed back to " + climbedTo[0] + " after reaching " + (lowest[0] - origin[0].getY()))
                            + "; trace " + trace);
                    int start = origin[0].getY();
                    if (player.getServerWorld().getRegistryKey() != World.NETHER && !begun.isEmpty()) {
                        lowest[0] = Math.min(lowest[0], player.getBlockY());
                        if (lowest[0] < start - 4 && player.getBlockY() > start - 4 && climbedTo[0] == Integer.MIN_VALUE) {
                            climbedTo[0] = player.getBlockY() - start;
                        }
                    }
                    if (ticks[0]++ % 500 == 0 && player.getServerWorld().getRegistryKey() != World.NETHER) {
                        trace.append(ticks[0] - 1).append(": ").append(player.getBlockPos().subtract(origin[0]).toShortString()).append(' ')
                                .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    }
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER,
                            "With stone picks, dug down to the sealed portal " + DEPTH + " down and through, to the Nether: at "
                                    + player.getBlockPos().subtract(origin[0]).toShortString() + " - "
                                    + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()
                                    + (climbedTo[0] == Integer.MIN_VALUE ? "" : "; climbed back to " + climbedTo[0] + " after reaching " + (lowest[0] - start))
                                    + "; begun " + begun.size() + ", ends " + ends + "; trace " + trace);
                })
                .createAndAdd(() -> {
                    context.assertTrue(climbedTo[0] == Integer.MIN_VALUE,
                            "Never back above its start - 4 once its descent was under way: climbed to " + climbedTo[0] + " after reaching "
                                    + (lowest[0] - origin[0].getY()) + "; ends " + ends);
                    context.assertTrue(begun.size() == 1, "Its descent begun exactly once: " + begun);
                    var record = f.runtime.nativeActionStatus(Actor.console(), f.id).record();
                    context.assertTrue(record == null || record.state() != ActionRecord.State.UNCERTAIN, "No uncertain action: " + record);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** {@code name}'s descent lines (F-25c6k): its "begun" lines, and its ends and F-25c6k2 lines, as logged. */
    private static void watchDescent(TestContext context, String name, List<String> begun, List<String> ends) {
        var appender = new AbstractAppender("watch-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name + " ") && !line.startsWith("F-25c6k2: " + name)) return;
                if (line.startsWith(name + " dig down to the portal: begun")) begun.add(line);
                else if (line.startsWith(name + " dig down to the portal: from Y") || line.startsWith("F-25c6k2:")) ends.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }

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
