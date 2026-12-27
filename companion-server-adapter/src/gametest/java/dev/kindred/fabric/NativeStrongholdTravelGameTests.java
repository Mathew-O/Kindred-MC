package dev.kindred.fabric;

import dev.kindred.core.Actor;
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
 * In plain terms: on its way to the stronghold, a player that can never get any nearer to where its eyes pointed, or
 * can never dig down to it, is counted stuck once after a while of getting nowhere, sets aside the line it was taking
 * or the spot it was digging round, and tries elsewhere; it is not counted stuck again and again for the same stall.
 *
 * Technical: F-25c6k3, slice e. The travel to the stronghold ({@code StrongholdLeg.travel}: its walk legs, its made way,
 * its crossing by boat) and the dig down to it ({@code StrongholdLeg.descend}: its dig down, its tunnel toward, inland,
 * its tunnel round the spot) had no bound of their own, and on the way to the End the campaign's watchdog is off; now
 * the leg's headway clock ({@link LegHeadwayClock}) counts each, one spell a stall (the clock spent until headway), and
 * the time it goes on with no headway after that is latched, still stuck time
 * ({@link PortalRunCampaign#legLatchedTicks}). What each asks for: a stuck spell on its stage, counted where the metrics
 * see it, within {@link PortalRunCampaign#STUCK_TICKS} and some of the goal; then, watched for two more clocks, no second
 * spell; never through the portal.
 *
 * <p>What a stall is tried with (F-25c4fu; the lead's ruling, 2026-12-23): before, one set-aside and one move elsewhere for the spell, and nothing after
 * them however long the stall went on. Now each further clock of it brings another move elsewhere, and what the step was at is set aside again: the next
 * leg end, the next corner of the dig, the next cut. So, over the two more clocks: one spell and one "Goal made no progress" move as before; one or two
 * further moves, never one a tick; and one set-aside for the spell and one for each further move.
 *
 * STAGED, in both: the scene raised 105 above the test's floor, on stone, inside a closed shell of barrier (floor, walls,
 * roof), which nothing may dig or earn and no mob spawns on; a lit portal handed over as its own inside it (the leg is
 * under way from a lit portal on); the End fight's kit handed over, so its gate is not due; and the stronghold's
 * estimate set as if two eyes thrown earlier had crossed there ({@code StrongholdLeg.strongholdEstimateForTest}), since
 * the test world has no stronghold. Every block set is put back as the case ends ({@link FixtureGround#keep}).
 */
public final class NativeStrongholdTravelGameTests implements FabricGameTest {
    /** The tick limit: the goal, its first spell within {@code STUCK_TICKS} and some, then two more clocks. */
    static final int TICKS = 14000;
    /** Half the inside of the shell, each way across: its walls one past this. */
    static final int REACH = 6;
    /** How far west the travel test's estimate lies: well past {@code StrongholdLeg.NEAR}, short of 300. */
    static final int FAR = 200;

    /** Travel: the estimate far west, past the shell's wall. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdTravel", tickLimit = TICKS)
    public void aStrongholdItCanNeverTravelNearerStillEndsInOneStuckSpell(TestContext context) {
        run(context, "Wayfarer", StrongholdLeg.TRAVEL_TO_STRONGHOLD, "the leg end at ", -FAR, 0);
    }

    /**
     * The dig: the estimate a dozen off, within {@code StrongholdLeg.NEAR}, so it is there and digs down; the shell's
     * barrier floor refuses every step down and its walls every tunnel.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdDig", tickLimit = TICKS)
    public void aStrongholdItCanNeverDigDownToStillEndsInOneStuckSpell(TestContext context) {
        run(context, "Delver", StrongholdLeg.DIG_TO_STRONGHOLD, "the spot dug round at ", -12, -12);
    }

    private static void run(TestContext context, String name, String stage, String setAsidePrefix, int estimateX, int estimateZ) {
        // Its runtime kept on to the limit, not stopped at the fixtures' default 8,000: two clocks after the first spell.
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        java.util.List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        watch(context, name, lines);
        BlockPos[] origin = new BlockPos[1];
        int[] spellsBefore = {-1};
        long[] latchedBefore = {-1}, latchedAtSpell = {-1};
        int[] ticks = {-1};
        int[] firstSpell = {-1};
        boolean[] across = {false};
        String spellLine = name + " leg made no headway: " + stage + ", ";
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 8, r + 1));
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 7, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 7 || Math.abs(x) == r || Math.abs(z) == r;
                        world.setBlockState(cell, face ? barrier : y == -1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    // Its own lit portal, east inside the shell, away from either estimate: the leg under way.
                    BlockPos frame = o.add(5, -1, -2);
                    litFrame(world, frame);
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 16), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    stockedForTheEnd(player);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.portalSiteForTest(site);
                    campaign.stronghold().strongholdEstimateForTest(o.getX() + 0.5 + estimateX, o.getZ() + 0.5 + estimateZ);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its shell"))
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    spellsBefore[0] = campaign.stuckSpells();
                    latchedBefore[0] = campaign.legLatchedTicks();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || ticks[0] < 0) return;
                        ticks[0]++;
                        if (pl.getServerWorld().getRegistryKey() != World.OVERWORLD) across[0] = true;
                    });
                })
                .createAndAdd(() -> {
                    // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
                    context.assertTrue(f.player() != null, "Its body still there, " + ticks[0] + " ticks after the goal");
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(!across[0], "Never across: the shell is closed");
                    context.assertTrue(count(lines, spellLine) > 0, "A stuck spell on " + stage + ", within " + (PortalRunCampaign.STUCK_TICKS + 2400)
                            + " ticks of the goal: " + ticks[0] + " so far, stage " + f.runtime.campaignForTest(f.id).stronghold().stage() + ", lines " + lines
                            + " - " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    firstSpell[0] = ticks[0];
                    latchedAtSpell[0] = f.runtime.campaignForTest(f.id).legLatchedTicks();
                })
                .createAndAdd(() -> {
                    context.assertTrue(firstSpell[0] <= PortalRunCampaign.STUCK_TICKS + 2400, "Within the bound: " + firstSpell[0] + " ticks");
                    context.assertTrue(f.player() != null, "Its body still there, " + (ticks[0] - firstSpell[0]) + " ticks after its first spell");
                    context.getWorld().setTimeOfDay(1000);
                    // Two more clocks after the first spell: one spell a stall, not one every clock.
                    context.assertTrue(count(lines, spellLine) == 1, "One spell on " + stage + ", not one every clock: " + lines);
                    context.assertTrue(ticks[0] - firstSpell[0] >= 2 * PortalRunCampaign.STUCK_TICKS, "Watching on: "
                            + (ticks[0] - firstSpell[0]) + " of " + 2 * PortalRunCampaign.STUCK_TICKS + " ticks after the first spell");
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    long setAside = count(lines, name + " sets aside " + setAsidePrefix);
                    long rescues = lines.stream().filter(l -> l.startsWith("Goal made no progress for ") && near(l, origin[0])).count();
                    long stillLines = count(lines, name + " leg still without headway ");
                    int counted = campaign.stuckSpells() - spellsBefore[0];
                    long latched = campaign.legLatchedTicks() - latchedAtSpell[0];
                    KindredMod.LOGGER.info("Stronghold {} spells ({}): first at {} ticks of the goal, watched {} more; {} spell(s), {} counted in stuckSpells, "
                                    + "{} set aside, {} move(s) elsewhere, {} latched tick(s) after the spell ({} before it), {} still-without-headway line(s); lines {}",
                            stage, name, firstSpell[0], ticks[0] - firstSpell[0], count(lines, spellLine), counted, setAside, rescues, latched,
                            latchedAtSpell[0] - latchedBefore[0], stillLines, lines);
                    context.assertTrue(counted == 1, "One stuck spell counted in stuckSpells over the three clocks: " + counted);
                    furtherMoves(context, name, setAside, lines);
                    context.assertTrue(rescues == counted, "One move elsewhere for each spell: " + rescues + " for " + counted);
                    context.assertTrue(stillLines <= 1, "The stall past its spell logged at most once: " + lines);
                    context.assertTrue(!across[0], "Never across");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Half the inside of the portal room test's box of stone, each way across: its barrier walls one past this. */
    static final int ROOM_REACH = 20;
    /** How far east of its feet the portal room test's remembered brick lies, outside its box. */
    static final int BRICK_OFF = 40;

    /**
     * In plain terms: at the stronghold, a player that never comes on any more of its bricks, cutting through rock that
     * never opens into it, is counted stuck once after a while of finding nothing, turns its cut, and is not counted stuck
     * again and again for the same stall.
     *
     * Technical: F-25c6k3, slice f. The search for the portal room ({@code StrongholdLeg.findRoom}: its walks to bricks
     * and, once they are spent, its cut through the stronghold with the heading turned) had no bound; now its headway is
     * brick cells walked to ({@code StrongholdLeg.roomCells}). The criterion fixed before any run: a stuck spell on the
     * search for the portal room within {@link PortalRunCampaign#STUCK_TICKS} + 2,400 ticks of the goal; then, over two
     * more clocks, exactly one, one set-aside (the cut turned) and one move elsewhere for it and for each further move (F-25c4fu). STAGED: raised 105 above the test's
     * floor, a box of stone {@value #ROOM_REACH} out each way inside a closed shell of barrier, a pocket of air round its
     * feet with its lit portal in it, handed over as its own; the End fight's kit; the stronghold's estimate set at its
     * feet ({@code strongholdEstimateForTest}); and one stone brick written into its knowledge as seen
     * ({@code WorldKnowledge.remember}; the block set there and put back), {@value #BRICK_OFF} east and outside the box, where no sight line reaches it, so
     * the plan's stage is the portal room and the search has no brick it can see to walk to. Every block set is put back.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdRoom", tickLimit = TICKS)
    public void aPortalRoomSearchThatNeverComesOnABrickStillEndsInOneStuckSpell(TestContext context) {
        String name = "Seeker";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        java.util.List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        watch(context, name, lines);
        BlockPos[] origin = new BlockPos[2];
        Clocks clocks = new Clocks();
        String spellLine = name + " leg made no headway: " + StrongholdLeg.SEARCH_FOR_ROOM + ", ";
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = origin[0] = f.player().getBlockPos().up(105).toImmutable();
                    int r = ROOM_REACH + 1;
                    FixtureGround.keep(context, o.add(-r - 1, -3, -r - 1), o.add(r + 1, 7, r + 1));
                    var barrier = Blocks.BARRIER.getDefaultState();
                    for (BlockPos cell : BlockPos.iterate(o.add(-r, -2, -r), o.add(r, 6, r))) {
                        int x = cell.getX() - o.getX(), y = cell.getY() - o.getY(), z = cell.getZ() - o.getZ();
                        boolean face = y == -2 || y == 6 || Math.abs(x) == r || Math.abs(z) == r;
                        boolean pocket = Math.abs(x) <= 3 && Math.abs(z) <= 3 && y >= 0 && y <= 4;
                        world.setBlockState(cell, face ? barrier : pocket ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                    }
                    BlockPos frame = o.add(3, -1, -2);
                    litFrame(world, frame);
                    var site = new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1));
                    world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, new net.minecraft.util.math.Box(o).expand(r + 16), e -> true)
                            .forEach(net.minecraft.entity.mob.MobEntity::discard);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    player.getInventory().clear();
                    stockedForTheEnd(player);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.portalSiteForTest(site);
                    campaign.stronghold().strongholdEstimateForTest(o.getX() + 0.5, o.getZ() + 0.5);
                    // The brick itself, put back as the case ends: what is remembered is checked against the world before use.
                    BlockPos brick = o.add(BRICK_OFF, -1, 0);
                    FixtureGround.keep(context, brick, brick);
                    world.setBlockState(brick, Blocks.STONE_BRICKS.getDefaultState());
                    origin[1] = brick.toImmutable();
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0]), "In its box"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    // Remembered once the goal's knowledge has had its first look round, which would forget it, and again
                    // until the plan reads it: its stage the portal room.
                    var campaign = f.runtime.campaignForTest(f.id);
                    campaign.knowledge().remember(WorldKnowledge.Kind.STONE_BRICK, origin[1]);
                    context.assertTrue(String.valueOf(campaign.stronghold().stage()).equals(SEARCH_STAGE),
                            "At the portal room: " + campaign.stronghold().stage());
                    clocks.start(f);
                    clocks.tick(context, f, World.OVERWORLD);
                })
                .createAndAdd(() -> clocks.firstSpell(context, f, lines, spellLine, SEARCH_STAGE))
                .createAndAdd(() -> clocks.twoMore(context, f, lines, spellLine))
                .createAndAdd(() -> clocks.report(context, f, lines, spellLine, StrongholdLeg.SEARCH_FOR_ROOM, name, name + " sets aside the cut ", origin[0],
                        2 * ROOM_REACH, " room cells " + f.runtime.campaignForTest(f.id).stronghold().roomCellsForTest()))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The leg's clock as it stands, for the report. */
    private static String clockState(NativePaidSkillsGameTests.Fixture f) {
        var c = f.runtime.campaignForTest(f.id).legClockForTest();
        return " clock key " + c.key() + ", working " + c.working() + ", waiting " + c.waiting() + ", spent " + c.spent() + ", worked " + c.worked()
                + ", waited " + c.waited() + ", best " + c.best() + "; progress " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
    }

    /** How far east the stranded test is moved in the Nether before its hall, away from the other Nether tests. */
    static final int FAR_OFF = 4000;

    /** The stage the portal room test's plan is to be at: the search, not travel or the dig. */
    private static final String SEARCH_STAGE = "PORTAL_ROOM";

    /**
     * In plain terms: in the Nether with what it went for, a player that has lost its way home and has nothing it can do
     * is counted stuck once after a while of getting nowhere, says what it could not do, and tries elsewhere; it is not
     * counted stuck again and again while nothing changes.
     *
     * Technical: F-25c6k3, slice f. "End: … waiting for a feasible step": {@code StrongholdLeg.next} gives nothing, and the
     * campaign's fallbacks ran with the watchdog off and no bound. Now such a pass has a clock of its own (its stage, its
     * dimension), its headway the campaign's own progress: something gained or new ground
     * ({@code PortalRunCampaign.progressMarks}). The criterion fixed before any run: a stuck spell on
     * {@code waiting for a feasible step (Return)} within {@link PortalRunCampaign#STUCK_TICKS} + 2,400 ticks of its shell;
     * then, over two more clocks, exactly one, one set-aside line (nothing of its own: its steps) and one move elsewhere for it and for each further move (F-25c4fu).
     * STAGED: across on its own End goal through a lit portal as the fortress test crosses; then, at the height it came
     * out at, a closed hall of bedrock ({@link NetherHall#build}, the portal it came out of cleared, every block put back),
     * which nothing may dig and no sight line crosses;
     * the eyes it went for handed over (twelve: the plan's stage is the way home, Return); and the portals it knew
     * forgotten ({@code StrongholdLeg.forgetPortalsForTest}) once the leg has noted its arrival, as after a portal broken
     * unseen, and every portal it saw forgotten with them (another test's, seen on the way in), so the way home has nothing
     * to walk to.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "strongholdStranded", tickLimit = TICKS)
    public void withNothingItCanDoOnTheWayToTheEndItStillEndsInOneStuckSpell(TestContext context) {
        String name = "Stranded";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, TICKS - 200);
        java.util.List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        watch(context, name, lines);
        BlockPos[] origin = new BlockPos[1];
        Clocks clocks = new Clocks();
        String spellLine = name + " leg made no headway: " + StrongholdLeg.WAITING_FOR_A_STEP + " (Return), ";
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
                    // STAGED: moved 4,000 east first, away from the other Nether tests, which come out close together; one's
                    // arrival portal kept reaching its way home in class runs (fK1, fM1 to fM3, fQ3) however it was forgotten.
                    BlockPos away = player.getBlockPos().add(FAR_OFF, 0, 0);
                    player.getServerWorld().getChunk(away.getX() >> 4, away.getZ() >> 4);
                    player.refreshPositionAndAngles(away.getX() + 0.5, away.getY(), away.getZ() + 0.5, player.getYaw(), 0);
                    // Bedrock, not barrier: barrier stops no sight line, and another test's portal 20 off was seen through it and walked at.
                    origin[0] = NetherHall.build(context, player, REACH, 6, 1, Blocks.BEDROCK.getDefaultState(), null, false).toImmutable();
                    player.getInventory().insertStack(new ItemStack(Items.ENDER_EYE, 12));
                })
                .createAndAdd(() -> {
                    // Once the leg has seen it across (its arrival noted, the way home its stage), the portals forgotten.
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign.stronghold().stage() == dev.kindred.core.survival.StrongholdRunPlanner.Stage.RETURN,
                            "On its way home: " + campaign.stronghold().stage());
                    campaign.stronghold().forgetPortalsForTest();
                    // STAGED: nor any other portal seen here. Another test's portal 42 off, seen on the way in before the hall
                    // went up, was walked at instead (class run fH2: three spells on "the walk to the portal").
                    var known = campaign.knowledge();
                    known.all(WorldKnowledge.Kind.PORTAL).forEach(known::forget);
                    // STAGED, for the whole watch: the Nether tests come out close together, and another test's arrival
                    // portal 30 off was learnt again after the forgetting and walked at (class run fK1, "Drifted"'s portal).
                    // Its own portals too: recalled from its saved memory, which outlasts a run in the shared test world, a
                    // portal of an earlier run's came back (class runs fM1 to fM3).
                    context.runAtEveryTick(() -> {
                        // Looked up each tick, not held: the campaign's knowledge may be another object by then.
                        var c = f.runtime.campaignForTest(f.id);
                        if (c == null) return;
                        var k = c.knowledge();
                        k.all(WorldKnowledge.Kind.PORTAL).forEach(k::forget);
                        c.stronghold().forgetPortalsForTest();
                    });
                    clocks.start(f);
                    clocks.tick(context, f, World.NETHER);
                })
                .createAndAdd(() -> clocks.firstSpell(context, f, lines, spellLine, "RETURN"))
                .createAndAdd(() -> clocks.twoMore(context, f, lines, spellLine))
                .createAndAdd(() -> clocks.report(context, f, lines, spellLine, StrongholdLeg.WAITING_FOR_A_STEP, name, name + " sets aside nothing", origin[0],
                        REACH + 4, clockState(f)))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** One case's watch from its start: the ticks since, its first spell, and its counts before (F-25c6k3, slice f). */
    private static final class Clocks {
        int spellsBefore = -1;
        long latchedAtSpell = -1;
        int ticks = -1;
        int firstSpell = -1;
        boolean left;

        void start(NativePaidSkillsGameTests.Fixture f) {
            spellsBefore = f.runtime.campaignForTest(f.id).stuckSpells();
        }

        /** Counts ticks from now, and whether it ever leaves {@code home}'s dimension. */
        void tick(TestContext context, NativePaidSkillsGameTests.Fixture f, net.minecraft.registry.RegistryKey<World> home) {
            ticks = 0;
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl == null || ticks < 0) return;
                ticks++;
                if (pl.getServerWorld().getRegistryKey() != home) left = true;
            });
        }

        void firstSpell(TestContext context, NativePaidSkillsGameTests.Fixture f, java.util.List<String> lines, String spellLine, String stage) {
            // At the batch's tick limit its body is taken away before this last pass: a failure, not a crash.
            context.assertTrue(f.player() != null, "Its body still there, " + ticks + " ticks after the start");
            context.assertTrue(!left, "Never through a portal");
            var leg = f.runtime.campaignForTest(f.id).stronghold();
            context.assertTrue(count(lines, spellLine) > 0, "A stuck spell (" + spellLine.trim() + ") within " + (PortalRunCampaign.STUCK_TICKS + 2400)
                    + " ticks: " + ticks + " so far, stage " + leg.stage() + " (wanted " + stage + "), lines " + lines + " - "
                    + f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
            firstSpell = ticks;
            latchedAtSpell = f.runtime.campaignForTest(f.id).legLatchedTicks();
        }

        void twoMore(TestContext context, NativePaidSkillsGameTests.Fixture f, java.util.List<String> lines, String spellLine) {
            context.assertTrue(firstSpell <= PortalRunCampaign.STUCK_TICKS + 2400, "Within the bound: " + firstSpell + " ticks");
            context.assertTrue(f.player() != null, "Its body still there, " + (ticks - firstSpell) + " ticks after its first spell");
            context.assertTrue(count(lines, spellLine) == 1, "One spell, not one every clock: " + lines);
            context.assertTrue(ticks - firstSpell >= 2 * PortalRunCampaign.STUCK_TICKS, "Watching on: "
                    + (ticks - firstSpell) + " of " + 2 * PortalRunCampaign.STUCK_TICKS + " ticks after the first spell");
        }

        void report(TestContext context, NativePaidSkillsGameTests.Fixture f, java.util.List<String> lines, String spellLine, String stage, String name,
                    String setAsidePrefix, BlockPos shell, int reach, String extra) {
            var campaign = f.runtime.campaignForTest(f.id);
            long setAside = count(lines, setAsidePrefix);
            long rescues = lines.stream().filter(l -> l.startsWith("Goal made no progress for ") && near(l, shell, reach)).count();
            long stillLines = count(lines, name + " leg still without headway ");
            int counted = campaign.stuckSpells() - spellsBefore;
            long latched = campaign.legLatchedTicks() - latchedAtSpell;
            KindredMod.LOGGER.info("Stronghold {} spells ({}): first at {} ticks of its start, watched {} more; {} spell(s), {} counted in stuckSpells, "
                            + "{} set aside, {} move(s) elsewhere, {} latched tick(s) after the spell, {} still-without-headway line(s);{} lines {}",
                    stage, name, firstSpell, ticks - firstSpell, count(lines, spellLine), counted, setAside, rescues, latched, stillLines, extra, lines);
            context.assertTrue(counted == 1, "One stuck spell counted in stuckSpells over the three clocks: " + counted);
            furtherMoves(context, name, setAside, lines);
            context.assertTrue(rescues == counted, "One move elsewhere for each spell: " + rescues + " for " + counted);
            context.assertTrue(stillLines <= 1, "The stall past its spell logged at most once: " + lines);
            context.assertTrue(!left, "Never through a portal");
            f.runtime.stop();
        }
    }

    /** The End fight's kit (bow, arrows, blocks, water, food, a bed), so its gate is not due, with a sword and two pickaxes. */
    static void stockedForTheEnd(net.minecraft.server.network.ServerPlayerEntity player) {
        var inventory = player.getInventory();
        inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
        inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(2, new ItemStack(Items.STONE_PICKAXE));
        inventory.setStack(3, new ItemStack(Items.BREAD, 32));
        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 64));
        inventory.setStack(5, new ItemStack(Items.BOW));
        inventory.setStack(6, new ItemStack(Items.ARROW, 64));
        inventory.setStack(7, new ItemStack(Items.WATER_BUCKET));
        inventory.setStack(8, new ItemStack(Items.WHITE_BED));
        inventory.setStack(9, new ItemStack(Items.COBBLESTONE, 64));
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

    private static long count(java.util.List<String> lines, String prefix) {
        return lines.stream().filter(l -> l.startsWith(prefix)).count();
    }

    /** Whether a "Goal made no progress for N ticks near X, Y, Z" line (which names no player) is this test's: near its shell. */
    private static boolean near(String line, BlockPos shell) {
        return near(line, shell, REACH + 4);
    }

    private static boolean near(String line, BlockPos shell, int reach) {
        var m = java.util.regex.Pattern.compile(" near (-?\\d+), (-?\\d+), (-?\\d+) ").matcher(line);
        if (!m.find()) return false;
        BlockPos at = new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        return at.getSquaredDistance(shell) <= (double) reach * reach;
    }

    /** {@code name}'s F-25c6k3 lines, and the campaign's "Goal made no progress … on its way to the End" lines, as logged. */
    /** Over the two more clocks (F-25c4fu): one or two further moves elsewhere, and a set-aside for the spell and for each of them. */
    private static void furtherMoves(TestContext context, String name, long setAside, java.util.List<String> lines) {
        long further = count(lines, name + " leg moves elsewhere again, ");
        context.assertTrue(further >= 1 && further <= 2, "One or two further moves over two more clocks: " + further + " - " + lines);
        context.assertTrue(setAside == 1 + further, "Set aside once for the spell and once for each further move: " + setAside + " for " + further + " - " + lines);
    }

    private static void watch(TestContext context, String name, java.util.List<String> lines) {
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("strongholdLeg-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " leg ") || line.startsWith(name + " leg's ") || line.startsWith(name + " sets aside ")
                        || line.startsWith("Goal made no progress for ") && line.contains(" on its way to the End")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
