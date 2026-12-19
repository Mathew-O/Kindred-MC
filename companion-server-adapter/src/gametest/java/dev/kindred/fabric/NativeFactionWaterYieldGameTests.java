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
 * In plain terms: a founder out in deep water that has dry ground it stood on to swim back to asks no faction walk until it
 * is out; its goal's swim back has the turn, as a player swims ashore before walking on to claim land (M-06m3a). With no
 * dry ground to swim back to (never stood dry since it was in the water) its walk is asked as before, so that a yield
 * always leads to a swim back. On land the same walk is asked as before.
 *
 * Technical, STAGED: the swim-back fixture's own ground ({@link NativeSwimBackGameTests#SEA}), a bedrock pool 40 out each
 * way and four deep, its rim three over the water; a bedrock stand 40 east of the rim. The goal is the Nether portal. The
 * faction is founded once the body is where the case puts it, and its play chooses a claim there at once, as in the
 * field; a claim of a chunk well east of the pool is staged as its move as well. STOOD: on the stand a while, its goal
 * on, then set in the pool's middle, its head out (the stand 80 off, within the swim back's 128): asserted, no faction
 * walk asked (none running, ended or refused) within {@value #WATCH} ticks of its move, in deep water. On main a walk is
 * asked from the water at once and refused within the tick: in the shipped configuration's runs (seed 101, 8 players)
 * faction walks asked from the sea carried Sol and Echo farther out, 900 s and 704 s (M-06m3a's read). NEVER: set straight
 * in the pool, never having stood dry: its walk asked within {@value #WATCH} ticks, as before (held, it would tread water
 * with only "up for air" to do). LAND, the control: on the stand; its walk asked within {@value #WATCH} ticks.
 */
public final class NativeFactionWaterYieldGameTests implements FabricGameTest {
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

    enum Case { STOOD, NEVER, LAND }

    private static void run(TestContext context, Case which) {
        boolean water = which != Case.LAND, held = which == Case.STOOD;
        int r = NativeSwimBackGameTests.R, home = NativeSwimBackGameTests.HOME;
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1100);
        BlockPos[] at = new BlockPos[1];
        long[] staged = {-1};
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
                        place(player, at[0], true);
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
                        if (!walking) {
                            context.assertTrue(since <= WATCH, "Its faction walk asked within " + WATCH + " ticks (" + which + ")");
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
