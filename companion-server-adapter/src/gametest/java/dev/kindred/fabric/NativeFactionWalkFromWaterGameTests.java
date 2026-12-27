package dev.kindred.fabric;

import dev.kindred.core.factions.FactionPlay;
import dev.kindred.core.factions.FactionSettings;
import dev.kindred.core.survival.SurvivalGoal;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a guard (M-06m3a). A founder out in deep water with dry ground it stood on to swim back to asks no
 * faction walk until it is out: its goal's swim back has the turn, as a player swims ashore before walking on to claim
 * land. With no dry ground to swim back to (never stood dry since it was in the water) its walk is asked as before. On
 * land the same walk is asked as before. All three pass on main before M-06m3a as after it: main already gives an offered
 * swim back the turn over the faction walk. What failed in the field was the offer given up at its second asking, before
 * any swim set out ({@code DryMemoryTest}), after which the faction walks carried Sol and Echo farther out to sea.
 *
 * Technical, STAGED: the swim-back fixture's own ground ({@link NativeSwimBackGameTests#SEA}), a bedrock pool 40 out each
 * way and four deep, its rim three over the water; a bedrock stand 40 east of the rim. The goal is the Nether portal. The
 * faction is founded on the tick the body is set where the case puts it, and a claim of a chunk well east of the pool is
 * staged as its move. STOOD: on the stand a while, its goal on; its goal stopped, set in the pool's middle, its head out
 * (the stand 80 off, within the swim back's 128), and its goal started again on the same tick: asserted, no faction walk
 * asked (none running, ended or refused) within {@value #WATCH} ticks of its move. NEVER: set straight in the pool, never
 * having stood dry: its walk asked within {@value #WATCH} ticks. LAND: on the stand; its walk asked within
 * {@value #WATCH} ticks.
 */
public final class NativeFactionWalkFromWaterGameTests implements FabricGameTest {
    private static final FactionSettings PACK = FactionSettings.parse(Map.of("border", "60000000"));
    /** Ticks it is watched once its move is staged. */
    static final int WATCH = 200;

    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYield", tickLimit = 1400)
    public void outInDeepWaterWithDryGroundToSwimBackToItAsksNoFactionWalkUntilItIsOut(TestContext context) {
        run(context, Case.STOOD);
    }

    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYieldNever", tickLimit = 1400)
    public void outInDeepWaterWithNoDryGroundToSwimBackToItsFactionWalkIsAskedAsBefore(TestContext context) {
        run(context, Case.NEVER);
    }

    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYieldLand", tickLimit = 1400)
    public void onLandTheSameFactionWalkIsAskedAsBefore(TestContext context) {
        run(context, Case.LAND);
    }

    /**
     * STOOD again, set down at the pool's east rim instead of its middle (F-22c152): deep water still there, the stand it
     * stood on behind the rim, three over the water, which no swim climbs. In CI (main `ee2fcd13`'s run 50823864780 and
     * #746's run 50959347798, 2 of 138 runs) the STOOD case asked its claim walk from there, at 40, -1, 0 from the pool's
     * middle: nothing in the faction walk's turn looked at the player in the water, only whose task happened to run. Set
     * down there with no task of its goal's still running from the stand, the first decision is in the water.
     */
    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYieldRim", tickLimit = 1400)
    public void atTheRimInDeepWaterWithDryGroundBehindItAsksNoFactionWalk(TestContext context) {
        run(context, Case.RIM);
    }

    /**
     * RIM again, with a jump at the rim (F-22c152a): every {@value #BOB_EVERY} ticks of the watch the player is given a
     * jump's lift, as a player bobbing or jumping at the rim does, so its feet come out of the water for a few ticks. In CI
     * the rim case asked its walk so, once between two holds, as its feet cleared the water ("asked at y -52, at the
     * surface"; #918's run 51262831378, #820's run 51094605358: 2 in about 149 runs). The hold is to stay till it stands on
     * ground out of the water. STAGED: the lift; asserted as RIM.
     */
    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYieldRimBob", tickLimit = 1400)
    public void atTheRimJumpingInDeepWaterWithDryGroundBehindItAsksNoFactionWalk(TestContext context) {
        run(context, Case.RIM_BOB);
    }

    /** Ticks between the staged jumps at the rim, and the lift of each (a player's jump gives 0.42 on land; in water it rises less). */
    static final int BOB_EVERY = 20;
    static final double BOB_LIFT = 0.6;

    /** The crossing's corridor, east of the stand, relative to the pool's middle: its start, the channel, its far land. */
    private static final int CROSS_START = 88, CHANNEL_FROM = 104, CHANNEL_TO = 113, CROSS_END = 140;

    /**
     * A guard for F-22c152's hold (the lead's case): a faction walk whose own way crosses water still gets there. STAGED,
     * east of the stand: a corridor seven wide between bedrock walls, stone ground, and across it a channel ten wide and
     * two deep. It stands dry on the near side, its goal on (so it remembers the dry ground it stood on), and its faction's
     * claim walk is due to a chunk beyond the channel. Asserted: on dry ground on the far side within {@value #CROSS_WITHIN}
     * ticks of its move; the hold asks no new walk while it is in the water, and neither stops the walk under way nor
     * leaves it treading water there.
     */
    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterCross", tickLimit = 1800)
    public void aFactionWalkWhoseWayCrossesAChannelStillGetsThere(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1700);
        BlockPos[] at = new BlockPos[1];
        long[] staged = {-1};
        boolean[] wet = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Floater"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos p = context.getAbsolutePos(NativeSwimBackGameTests.MIDDLE);
                    at[0] = p;
                    FixtureGround.keep(context, p.add(CROSS_START - 2, -4, -5), p.add(CROSS_END + 2, 5, 5));
                    for (int x = CROSS_START - 2; x <= CROSS_END + 2; x++) for (int z = -5; z <= 5; z++) for (int y = -4; y <= 5; y++) {
                        boolean wall = Math.abs(z) >= 4 || x < CROSS_START - 1 || x > CROSS_END + 1;
                        boolean channel = x >= CHANNEL_FROM && x <= CHANNEL_TO;
                        var state = y <= -3 ? Blocks.BEDROCK
                                : wall ? (y <= 3 ? Blocks.BEDROCK : Blocks.AIR)
                                : y <= 0 ? (channel ? (y >= -1 ? Blocks.WATER : Blocks.BEDROCK) : Blocks.STONE)
                                : Blocks.AIR;
                        world.setBlockState(p.add(x, y, z), state.getDefaultState());
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    place(player, p.add(CROSS_START + 2, 1, 0), false);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    staged[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(context.getTick() - staged[0] >= 60 && player.isOnGround() && !player.isTouchingWater()
                            && player.getX() < at[0].getX() + CHANNEL_FROM, "Dry on the near side a while");
                    f.runtime.factionsWorldForTest(PACK);
                    f.runtime.factionsTickForTest();
                    f.runtime.factions().clockForTest(-50 * 3_600_000L);
                    context.assertTrue(f.runtime.faction(f.source, player.getUuid(), "create", List.of("Red", "RED")).accepted(), "Floater founds Red");
                    f.runtime.factions().clockForTest(0);
                    BlockPos far = at[0].add(CROSS_END - 6, 0, 0);
                    String chunk = player.getServerWorld().getRegistryKey().getValue() + ":" + (far.getX() >> 4) + ":" + (far.getZ() >> 4);
                    f.runtime.factionMoveSetForTest(f.id, new FactionPlay.Choice(FactionPlay.Kind.CLAIM, chunk, 0, "Claim land across the channel"));
                    staged[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (PlayerRuntime.inTheWater(player)) wet[0] = true;
                    long since = context.getTick() - staged[0];
                    boolean across = player.getX() > at[0].getX() + CHANNEL_TO + 1 && player.isOnGround() && !player.isTouchingWater();
                    context.assertTrue(across && since <= CROSS_WITHIN, "On dry ground across the channel within " + CROSS_WITHIN + " ticks: at "
                            + player.getBlockPos().subtract(at[0]).toShortString() + " from the pool's middle, " + since + " ticks, in the water on the way "
                            + wet[0] + ", walks refused " + f.runtime.factionBlockedForTest(f.id)[0] + ", ended " + f.runtime.factionWalksEndedForTest(f.id).size()
                            + ", move " + f.runtime.factionMoveForTest(f.id) + ", last " + f.runtime.nativeLastResult(f.id));
                    KindredMod.LOGGER.info("Water-yield fixture (CROSS): across the channel {} ticks after its move, in the water on the way {}", since, wet[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Ticks a walk across the channel gets. */
    static final int CROSS_WITHIN = 1200;

    enum Case { STOOD, NEVER, LAND, RIM, RIM_BOB }

    private static void run(TestContext context, Case which) {
        boolean atRim = which == Case.RIM || which == Case.RIM_BOB;
        boolean water = which != Case.LAND, held = which == Case.STOOD || atRim;
        int r = NativeSwimBackGameTests.R, home = NativeSwimBackGameTests.HOME;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1100);
        BlockPos[] at = new BlockPos[1];
        long[] staged = {-1};
        boolean[] stopped = {false};
        var limit = new KeptLimit();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Floater"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    BlockPos p = context.getAbsolutePos(NativeSwimBackGameTests.MIDDLE);
                    at[0] = p;
                    FixtureGround.keep(context, p.add(-r - 1, -5, -r - 1), p.add(r + 1 + home + 2, 4, r + 1));
                    for (int x = r + home - 1; x <= r + home + 1; x++) for (int z = -1; z <= 1; z++) {
                        world.setBlockState(p.add(x, 0, z), Blocks.BEDROCK.getDefaultState());
                        for (int y = 1; y <= 3; y++) world.setBlockState(p.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    for (int x = -r - 1; x <= r + 1; x++) for (int z = -r - 1; z <= r + 1; z++) for (int y = -5; y <= 4; y++) {
                        boolean pool = Math.abs(x) <= r && Math.abs(z) <= r && y >= -3 && y <= 0;
                        boolean rim = (Math.abs(x) > r || Math.abs(z) > r) && y <= 3;
                        world.setBlockState(p.add(x, y, z), (rim || y < -3 ? Blocks.BEDROCK : pool ? Blocks.WATER : Blocks.AIR).getDefaultState());
                    }
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    // First where the case puts it: on the stand (STOOD and LAND), or straight in the pool (NEVER).
                    place(player, which == Case.NEVER ? p : p.add(r + home, 1, 0), which == Case.NEVER);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    staged[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // STOOD: on the stand a while, its goal on and dry under its feet, then into the pool's middle.
                    if (held) {
                        context.assertTrue(context.getTick() - staged[0] >= 60 && player.isOnGround() && !player.isTouchingWater(), "On the stand a while");
                        // Its goal stopped, so that no task of its own runs on into the water, as when a faction walk has
                        // carried it out to sea; then into the pool, and its goal started again on the same tick.
                        context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NONE) == 1, "Goal stopped");
                        // RIM: no task of its goal's from the stand left running into the water (F-22c152). In CI's two failures
                        // the step from the stand ended on the tick it was set in the water, and the walk was asked then; with
                        // one still running, its turn was held by that task alone. Stopped and resumed, as its owner may: the
                        // task aborted, what it remembers (the dry ground it stood on) kept, and resumed once it is in the water.
                        if (atRim) {
                            if (!stopped[0]) context.assertTrue(f.runtime.nativeLifecycle(f.source, "stop", f.id) == 1, "Stopped on the stand");
                            stopped[0] = true;
                            // Its abort settles on a later tick: this step is tried again until no task runs.
                            String state = f.runtime.nativeTaskForTest(f.id)[1];
                            context.assertTrue(!state.equals("RUNNING") && !state.equals("PAUSING") && !state.equals("COMPLETING"),
                                    "No task running: " + f.runtime.nativeSkillForTest(f.id) + " " + state);
                        }
                        place(player, atRim ? at[0].add(r, 0, 0) : at[0], true);
                        if (atRim) context.assertTrue(f.runtime.nativeLifecycle(f.source, "resume", f.id) == 1, "Resumed in the water");
                        context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal started again");
                    }
                    // Its faction founded and its claim walk due on the same tick it is set where it is, as when a faction
                    // walk has just carried it out to sea and the next is due at once: no tick for the goal to set out on
                    // its own way first.
                    f.runtime.factionsWorldForTest(PACK);
                    f.runtime.factionsTickForTest();
                    f.runtime.factions().clockForTest(-50 * 3_600_000L);
                    context.assertTrue(f.runtime.faction(f.source, player.getUuid(), "create", List.of("Red", "RED")).accepted(), "Floater founds Red");
                    f.runtime.factions().clockForTest(0);
                    // A claim of a chunk well east of the pool and its stand, its chosen move, as its faction play chooses one.
                    BlockPos east = at[0].add(r + home + 120, 0, 0);
                    String chunk = player.getServerWorld().getRegistryKey().getValue() + ":" + (east.getX() >> 4) + ":" + (east.getZ() >> 4);
                    f.runtime.factionMoveSetForTest(f.id, new FactionPlay.Choice(FactionPlay.Kind.CLAIM, chunk, 0, "Claim land east"));
                    staged[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // Its ground and water read a tick after it was set there, not on that tick.
                    context.assertTrue(context.getTick() > staged[0] && (water ? PlayerRuntime.inDeepWater(player) || !held : player.isOnGround() && !player.isTouchingWater()),
                            water ? "In deep water" : "On the stand");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long since = context.getTick() - staged[0];
                    // STAGED (RIM_BOB): a jump's lift at the rim, every BOB_EVERY ticks while it is in the water.
                    if (which == Case.RIM_BOB && since > 0 && since % BOB_EVERY == 0 && player.isTouchingWater()) {
                        player.setVelocity(player.getVelocity().x, BOB_LIFT, player.getVelocity().z);
                        player.velocityModified = true;
                    }
                    // A walk asked at all: running now, or already ended, refused or done (a refusal from the water comes
                    // within the tick it is asked, as on main, so running alone would not see it).
                    int asked = f.runtime.factionBlockedForTest(f.id)[0] + f.runtime.factionWalksEndedForTest(f.id).size();
                    boolean walking = f.runtime.factionWalkingForTest(f.id) || asked > 0;
                    if (held) {
                        context.assertTrue(!walking, "No faction walk asked from deep water: " + asked + " ended or refused by " + since + " ticks after its move, at "
                                + player.getBlockPos().subtract(at[0]).toShortString() + " from the pool's middle");
                        if (since < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + since);
                        KindredMod.LOGGER.info("Water-yield fixture (stood dry): no faction walk asked in {} ticks; at {} from the pool's middle, in deep water {}",
                                since, player.getBlockPos().subtract(at[0]).toShortString(), PlayerRuntime.inDeepWater(player));
                    } else {
                        limit.still(context);
                        if (!walking) {
                            limit.holds(context, since <= WATCH, "Its faction walk asked within " + WATCH + " ticks (" + which + ")");
                            throw new net.minecraft.test.GameTestException("Not yet: " + since);
                        }
                        KindredMod.LOGGER.info("Water-yield fixture ({}): its faction walk asked {} ticks after its move", which, since);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** At {@code cell}: on its floor, or in the water with its head out ({@code water}). */
    private static void place(net.minecraft.server.network.ServerPlayerEntity player, BlockPos cell, boolean water) {
        player.refreshPositionAndAngles(cell.getX() + 0.5, cell.getY() - (water ? 0.4 : 0), cell.getZ() + 0.5, player.getYaw(), player.getPitch());
        player.setVelocity(0, 0, 0);
        player.setAir(player.getMaxAir());
    }
}
