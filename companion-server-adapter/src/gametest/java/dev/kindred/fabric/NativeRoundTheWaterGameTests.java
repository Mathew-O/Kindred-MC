package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** A flooded cave between a player and its portal: dug down past, further off (F-25c6k24). */
public final class NativeRoundTheWaterGameTests implements FabricGameTest {
    /** The portal's foot this far below the ground; its goal begun this far from the portal's column; the watch: ten minutes. */
    private static final int UNDER = 88, INLAND = 96, WATCH = 12_000;
    /** The flooded cave: from its roof to its bed below the ground, and its reach either way from the portal's column. */
    private static final int ROOF = 17, BED = 37, LAKE = 30;
    /** The solid ground beyond the lake on the far side and along; the portal's dry cave toward the player, along, and high. */
    private static final int ROCK = 12, CAVE_TOWARD = 30, CAVE_ALONG = 8, CAVE_HIGH = 7;

    /**
     * In plain terms: digging down to its portal a player breaks into a flooded cave. It starts again well clear of the water,
     * goes down through dry rock, and across to the portal from there.
     *
     * Technical: F-25c6k24. In e40c14 505 two players stood 231 minutes over a portal at -79, -25, 2: water from 17 to 37 below
     * the ground they stood on, over 40 wide, and the portal in a dry cave below; each dig from within 12 across broke into
     * it, two were refused and the dig was given up. STAGED with those depths: solid ground, the flooded cave {@value #LAKE}
     * either way of the portal's column, the portal at the end of a dry cave {@value #UNDER} down; its goal begun
     * {@value #INLAND} off, so it has stood on dry ground all the way out. It has seen no water when it digs. Passes at the
     * portal's level and by it, or through, within {@value #WATCH} ticks.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWater", tickLimit = WATCH + 200)
    public void aFloodedCaveOverItsPortalIsDugDownPastFromFurtherOff(TestContext context) {
        run(context, "Rounder", LAKE, 0, 0, CAVE_BEHIND);
    }

    /** The guard: the same ground with no water in it, dug straight down to the portal as without F-25c6k24. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterDry", tickLimit = WATCH + 200)
    public void withNoWaterMetItDigsDownByItsPortalAsBefore(TestContext context) {
        run(context, "Straightdown", 0, 0, 0, CAVE_BEHIND);
    }

    /**
     * In plain terms: well clear of the water, the way down comes out over a tall dark cave. It goes aside through the rock and on
     * down from there, rather than give up.
     *
     * Technical: F-25c6k24. On 505's kept world about four in ten of the shafts clear of the lake end at a cave's ceiling, a drop
     * no step down takes. STAGED: the same lake and portal, its dry cave {@value #HALL_TOWARD} long toward the player and
     * {@value #HALL_HIGH} high, so that it lies under where the first farther start goes down.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterHall", tickLimit = WATCH + 200)
    public void overATallCaveItGoesAsideAndOnDown(TestContext context) {
        run(context, "Asider", LAKE, HALL_TOWARD, 0, CAVE_BEHIND);
    }

    /** The other guard: a pool {@value #POOL} wide under where its first dig goes costs one farther start, not three. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterPool", tickLimit = WATCH + 200)
    public void aSmallPoolCostsItOneMoreStart(TestContext context) {
        run(context, "Pooler", 0, 0, POOL, CAVE_BEHIND);
    }

    /**
     * In plain terms: dug down over the roof of the cave its portal stands in, it goes aside through the rock and on down.
     *
     * Technical: F-25c6k24. STAGED: the dry ground, its cave {@value #WIDER} behind the portal and not {@value #CAVE_BEHIND}. There
     * main's shaft too comes down over the roof, seven above the floor, which in the dry guard it misses by one column.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterRoof", tickLimit = WATCH + 200)
    public void overItsPortalsOwnCaveItGoesAsideAndOnDown(TestContext context) {
        run(context, "Roofer", 0, 0, 0, WIDER);
    }

    /**
     * In plain terms: with no water and no cave under it, it goes straight down to its portal as before.
     *
     * Technical: F-25c6k24. The dry ground with its portal in a chamber {@value #TIGHT} either way, inside the ring its staircase
     * winds on: what the way down costs by itself.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterTight", tickLimit = WATCH + 200)
    public void withNoCaveUnderItItGoesStraightDown(TestContext context) {
        run(context, "Tighter", 0, 0, 0, TIGHT);
    }

    /**
     * In plain terms: digging down to its portal a player comes out over an open cave wider than it can step round. It gets there all the same.
     *
     * Technical: F-25c6k24c. STAGED: {@link #aFloodedCaveOverItsPortalIsDugDownPastFromFurtherOff}'s ground, the great cave dry. A guard: before the
     * rule it got there too, by a start away from the hole its dig had ended in (F-35c3).
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roundTheWaterOpenCave", tickLimit = WATCH + 200)
    public void anOpenCaveOverItsPortalIsDugDownPastFromFurtherOff(TestContext context) {
        run(context, "Caver", LAKE, 0, 0, CAVE_BEHIND);
    }

    /**
     * In plain terms: there again, the cave right under the ground. By its portal's column a dig ends at its first step and none can begin again, so it
     * gives it up. Still not there four minutes later, it digs down from well clear of the cave, and gets there.
     *
     * Technical: F-25c6k24c, e40c16's 505 Kindred, which gave its dig up for good on such a ledge and stood over its portal. STAGED: the cave's roof
     * two thick. Within {@value #LATER_WATCH} ticks: 6,496 when it went at once, and {@value dev.kindred.core.route.CaveNote#LATER} of waiting.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roundTheWaterThinRoof", tickLimit = LATER_WATCH + 200)
    public void whereNoDigCanBeginOverAnOpenCaveItBeginsFurtherOff(TestContext context) {
        run(context, "Thinroof", LAKE, 0, 0, CAVE_BEHIND);
    }

    /**
     * In plain terms: there again, with a way down through the cave a little off, found only once its dig is given up. It walks down it, and nothing
     * sends it back to dig from farther off.
     *
     * Technical: F-25c6k24c, a guard: e40c16's 202 Echo and three more gave up their dig over a cave and were through by the walk. STAGED: steps round
     * a solid pillar, from the ground to the portal's own cave, their mouth opened as the dig is given up. No place may be marked.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "roundTheWaterStairs", tickLimit = LATER_WATCH + 200)
    public void overAnOpenCaveWithAWayDownItWalksAndNothingIsMarked(TestContext context) {
        run(context, "Stairs", LAKE, 0, 0, CAVE_BEHIND);
    }

    private static final int LATER_WATCH = 18_000, STAIRS_AT = 20;

    /** Where the {@code k}th of the steps round the pillar is: sixteen to a round. */
    private static BlockPos stair(int k) {
        int i = k % 16, side = i / 4, on = i % 4;
        int x = side == 0 ? on : side == 1 ? 4 : side == 2 ? 4 - on : 0, z = side == 0 ? 0 : side == 1 ? on : side == 2 ? 4 : 4 - on;
        return new BlockPos(STAIRS_AT + x, -2 - k, 2 + z);
    }

    private static final int CAVE_BEHIND = 4, WIDER = 8, TIGHT = 2;
    /**
     * In plain terms: taken up to the ground from its way across to the portal, it goes back down where it had come down, and digs
     * nowhere else.
     *
     * Technical: F-25c6k24, the lead's review: the way across was held to for good, and up there it dug a staircase wherever it
     * stood. STAGED: the pool's ground; at the portal's level, more than 20 across, it is set down on the ground {@value #SET_DOWN} off.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterCalled", tickLimit = AWAY_WATCH + 200)
    public void calledUpFromItsWayAcrossItGoesBackByTheSameStart(TestContext context) {
        run(context, "Callee", 0, 0, POOL, CAVE_BEHIND, Away.CALLED);
    }

    /** The same, killed there and set down where its goal began, what it held with it: it digs down only from a start, or walks its old stairs. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterKilled", tickLimit = AWAY_WATCH + 200)
    public void killedOnItsWayAcrossItDigsDownOnlyFromAStart(TestContext context) {
        run(context, "Fallen", 0, 0, POOL, CAVE_BEHIND, Away.KILLED);
    }

    private static final int SET_DOWN = 60, AWAY_WATCH = 18_000;
    private static final int HALL_TOWARD = 44, HALL_HIGH = 20, POOL = 6;

    /**
     * In plain terms: at the bottom of a dig that broke into water, with its crafting table standing on the stairs it came down by, a player
     * gets out of its hole and goes round the water all the same.
     *
     * Technical: F-25c6k24d. The table is its own, as if it had set it down. On 707's kept world (CI SPEED's longR1) Sol made its spare pickaxe there and set its table on the step above it, was
     * refused the walk up twice within a tick, gave its stairs up, spent its two other starts from the bottom of that hole in some 110 ticks and
     * stood over its portal for the rest of the run. STAGED: {@link #aFloodedCaveOverItsPortalIsDugDownPastFromFurtherOff}, and a crafting
     * table put on the step above it as its first dig meets the water. Not left to its own making: whether it makes its spare down there or is
     * off up its stairs first hangs on whether its last step down is over as the dig is refused (the first staging, 1 of 4 at the foot).
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterTable", tickLimit = WATCH + 200)
    public void withItsTableOnItsStairsItStillGetsOutOfItsDigAndRound(TestContext context) {
        run(context, "Tabler", LAKE, 0, 0, CAVE_BEHIND);
    }

    /** The same, the table not its own, so none for it to take: it climbs out beside its stairs. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "roundTheWaterNotItsTable", tickLimit = WATCH + 200)
    public void withATableNotItsOwnOnItsStairsItClimbsOutOfItsDigAndRound(TestContext context) {
        run(context, "Blocked", LAKE, 0, 0, CAVE_BEHIND);
    }

    private static void run(TestContext context, String name, int lake, int hall, int pool, int behind) {
        run(context, name, lake, hall, pool, behind, Away.NONE);
    }

    /** What takes it from the way across, STAGED: moved up to the ground, as a climb for food leaves it, or killed and set down there. */
    private enum Away { NONE, CALLED, KILLED }

    private static void run(TestContext context, String name, int lake, int hall, int pool, int behind, Away away) {
        boolean thin = name.equals("Thinroof") || name.equals("Stairs"), stairs = name.equals("Stairs"), open = thin || name.equals("Caver");
        int roof = thin ? 3 : ROOF, watch = away != Away.NONE ? AWAY_WATCH : thin ? LATER_WATCH : WATCH;
        boolean[] gaveUp = {false};
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 100);
        BlockPos[] origin = new BlockPos[1];
        int[] ticks = new int[1], over = {-1}, furthest = {-1}, starts = {0}, taken = {0};
        BlockPos[] foot = new BlockPos[1];
        boolean[] held = new boolean[2];
        boolean tabled = name.equals("Tabler") || name.equals("Blocked");
        // The cells its feet stood in on its way down, and where its table was put, from the scene's origin.
        BlockPos[] step = new BlockPos[2], table = new BlockPos[1];
        String[] last = {""};
        StringBuilder trace = new StringBuilder();
        BlockPos begin = new BlockPos(INLAND, 0, 0);
        int back = -LAKE - ROCK, along = LAKE + ROCK, front = INLAND + 4, floor = -UNDER - 1;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Far off the test grid: its chunks are let go at the end, and the grid's own must not be.
                    BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 120, 0).toImmutable();
                    int quiet = Block.FORCE_STATE | Block.NOTIFY_LISTENERS;
                    BlockPos low = o.add(back, floor - 2, -along), top = o.add(front, 4, along);
                    for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, true);
                    FixtureGround.whenDone(context, () -> {
                        for (BlockPos p : BlockPos.iterate(low, top)) if (!world.getBlockState(p).isAir()) world.setBlockState(p, Blocks.AIR.getDefaultState(), quiet);
                        for (int x = low.getX() >> 4; x <= top.getX() >> 4; x++) for (int z = low.getZ() >> 4; z <= top.getZ() >> 4; z++) world.setChunkForced(x, z, false);
                    });
                    var stone = Blocks.STONE.getDefaultState();
                    var water = Blocks.WATER.getDefaultState();
                    for (BlockPos p : BlockPos.iterate(low, o.add(front, -1, along))) {
                        int x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
                        // The pool lies where its first dig comes down to: winding round the portal's column, at (1, -4) by then.
                        boolean pond = pool > 0 && y <= -ROOF && y > -ROOF - 4 && x >= 1 - pool / 2 && x < 1 + pool / 2 + pool % 2 && z >= -4 - pool / 2 && z < -4 + pool / 2;
                        int toward = behind == TIGHT ? TIGHT : hall > 0 ? hall : CAVE_TOWARD, high = hall > 0 && x > 8 ? HALL_HIGH : CAVE_HIGH;
                        if (pond || lake > 0 && y <= -roof && y >= -BED && Math.abs(x) <= lake && Math.abs(z) <= lake) {
                            if (!open) world.setBlockState(p, water, quiet);
                        } else if (!(y >= floor && y < floor + high && x >= -behind && x <= toward && Math.abs(z) <= (behind == TIGHT ? TIGHT : CAVE_ALONG))) {
                            world.setBlockState(p, stone, quiet);
                        }
                    }
                    if (stairs) {
                        for (BlockPos p : BlockPos.iterate(o.add(STAIRS_AT + 1, floor, 3), o.add(STAIRS_AT + 3, -1, 5))) world.setBlockState(p, stone, quiet);
                        for (int k = 0; k <= UNDER; k++) {
                            BlockPos p = o.add(stair(k));
                            world.setBlockState(p, stone, quiet);
                            // Its mouth stays shut until the dig is given up: open, the walk went down it before any dig was refused.
                            for (int up = 1; up <= 3; up++) if (p.getY() + up < o.getY() - 2) world.setBlockState(p.up(up), Blocks.AIR.getDefaultState(), quiet);
                        }
                    }
                    BlockPos frame = o.add(0, floor, -1);
                    NativeSealedPortalGameTests.litFrame(world, frame);
                    NativeSealedPortalGameTests.stage(context, f, o.add(begin), new PortalRunCampaign.PortalSite(frame, Direction.SOUTH, Direction.EAST, frame.south(1).west(1)));
                    // Slot 3 has the kit's food.
                    for (int slot : new int[] {1, 2, 20}) f.player().getInventory().setStack(slot, new ItemStack(Items.IRON_PICKAXE));
                    if (away == Away.KILLED) {
                        // The trip's whole kit: after a death it looks for one again, and would go off for the shield it had set out without.
                        f.player().equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                        f.player().equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                        f.player().equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                        f.player().equipStack(net.minecraft.entity.EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                        f.player().equipStack(net.minecraft.entity.EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(origin[0].add(begin)), "On the ground"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    context.assertTrue(player != null, "Not by the portal by the watch's end: over it at " + over[0] + "; " + trace);
                    boolean through = player.getServerWorld().getRegistryKey() == World.NETHER;
                    BlockPos at = player.getBlockPos().subtract(origin[0]);
                    double across = Math.hypot(at.getX(), at.getZ());
                    if (away != Away.NONE && taken[0] == 0 && !through && at.getY() <= floor + 2 && across > 20
                            && !f.runtime.campaignForTest(f.id).stronghold().descentOpenForTest()) {
                        taken[0] = ticks[0] + 1;
                        // No spare and no errand on its way across: held there, and not once it is up on the ground.
                        held[0] = f.runtime.campaignForTest(f.id).stronghold().onWayAcross(player);
                        KindredMod.LOGGER.info("ROUND {} taken from its way across at {}, {}", name, at.toShortString(), away);
                        if (away == Away.KILLED) {
                            // What it holds comes with it: with an empty bag it goes for a kit first, which is not asked here.
                            var keep = context.getWorld().getGameRules().get(net.minecraft.world.GameRules.KEEP_INVENTORY);
                            boolean was = keep.get();
                            keep.set(true, context.getWorld().getServer());
                            FixtureGround.whenDone(context, () -> keep.set(was, context.getWorld().getServer()));
                            player.kill();
                        }
                    }
                    if (away != Away.NONE && taken[0] > 0 && ticks[0] == taken[0] + 40) {
                        BlockPos to = origin[0].add(away == Away.CALLED ? SET_DOWN : INLAND, 0, 0);
                        player.fallDistance = 0;
                        player.teleport(player.getServerWorld(), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0);
                        player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    }
                    if (taken[0] > 0 && ticks[0] > taken[0] + 40 && !through && at.getY() > floor + 10) held[1] |= f.runtime.campaignForTest(f.id).stronghold().onWayAcross(player);
                    // Where it digs down again, by its goal: not where it walks, which may be down a hole of its own.
                    if (taken[0] > 0 && ticks[0] > taken[0] + 45 && foot[0] == null && !through && at.getY() > floor + 10
                            && (f.runtime.campaignForTest(f.id).stronghold().descentOpenForTest()
                            || f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains(StrongholdLeg.FAR_ACROSS))) {
                        foot[0] = at.toImmutable();
                        KindredMod.LOGGER.info("ROUND {} digs down again at {}, {} ticks after", name, at.toShortString(), ticks[0] - taken[0]);
                    }
                    if (tabled && table[0] == null && !through && at.getY() < 0) {
                        if (step[1] == null || at.getY() < step[1].getY()) {
                            step[0] = step[1];
                            step[1] = at.toImmutable();
                        }
                        if (step[0] != null && f.runtime.campaignForTest(f.id).waterMarks().size() > 0) {
                            table[0] = step[0];
                            context.getWorld().setBlockState(origin[0].add(table[0]), Blocks.CRAFTING_TABLE.getDefaultState());
                            if (name.equals("Tabler")) f.runtime.campaignForTest(f.id).placedWorkstation(origin[0].add(table[0]));
                            KindredMod.LOGGER.info("ROUND {} at {} as its dig meets the water, a table put on the step above it at {}", name, at.toShortString(), table[0].toShortString());
                        }
                    }
                    if (f.runtime.campaignForTest(f.id).stronghold().descentGivenUpForTest() && !gaveUp[0]) {
                        gaveUp[0] = true;
                        for (int k = 0; stairs && k < 4; k++) for (int up = 1; up <= 3; up++) context.getWorld().setBlockState(origin[0].add(stair(k)).up(up), Blocks.AIR.getDefaultState());
                        KindredMod.LOGGER.info("ROUND {} gives its dig up after {} ticks at {}", name, ticks[0], at.toShortString());
                    }
                    if (!through && over[0] < 0 && across <= StrongholdLeg.PORTAL_BELOW_ACROSS) over[0] = ticks[0];
                    if (!through && over[0] >= 0) furthest[0] = Math.max(furthest[0], (int) across);
                    // Farther starts set out for: STAGING, that the pool was met at all, and the guard's one.
                    String goal = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (goal.contains(StrongholdLeg.TO_DRY_START) && !last[0].contains(StrongholdLeg.TO_DRY_START)) starts[0]++;
                    last[0] = goal;
                    if (ticks[0]++ % 500 == 0 && !through) trace.append(ticks[0] - 1).append(": ").append(at.toShortString()).append(' ')
                            .append(f.runtime.panelBots(Actor.console()).getFirst().goalProgress()).append("; ");
                    context.assertTrue(ticks[0] <= watch && (away == Away.NONE || taken[0] > 0) && (through || at.getY() <= floor + 2 && across <= 8), "By the portal, " + UNDER + " down, in " + watch
                            + " ticks: over it at " + over[0] + ", then as far off as " + furthest[0] + (tabled ? ", its table at " + table[0] : "") + "; " + trace);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("ROUND {} by its portal in {} ticks, over it at {}, then as far off as {}; walks to a farther start {}, marks {}", name, ticks[0], over[0],
                            furthest[0], starts[0], f.runtime.campaignForTest(f.id).waterMarks().size());
                    int marks = f.runtime.campaignForTest(f.id).waterMarks().size();
                    context.assertTrue(away == Away.NONE || taken[0] > 0, "STAGING: never taken from its way across");
                    context.assertTrue(!tabled || table[0] != null && table[0].getY() < -1, "STAGING: no table on its stairs below the ground: " + table[0]);
                    context.assertTrue(open || (lake > 0 || pool > 0) == marks > 0, "STAGING: water met " + marks + " times");
                    context.assertTrue(!thin || gaveUp[0], "STAGING: its dig never given up");
                    context.assertTrue(!stairs || marks == 0, "Down by the walk, and yet marked " + marks + " times");
                    context.assertTrue(pool == 0 || away != Away.NONE || marks == 1, "One farther start for a small pool, its water met once: " + marks);
                    context.assertTrue(away == Away.NONE || held[0] && !held[1], "Spares and errands held on its way across " + held[0] + ", and up on the ground " + held[1]);
                    // Called up: at the same start. Dead: at one of its new life's, clear of the pool's mark and not far off, or down its old stairs with no dig.
                    double from = foot[0] == null ? 0 : away == Away.CALLED ? Math.hypot(foot[0].getX() - 25, foot[0].getZ()) : Math.hypot(foot[0].getX() - 1, foot[0].getZ() + 4);
                    context.assertTrue(away == Away.NONE || away == Away.KILLED && foot[0] == null || (away == Away.CALLED ? foot[0] != null && from <= 3 : from >= 23 && from <= 60), "Dug down again, and not from a start: " + foot[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
