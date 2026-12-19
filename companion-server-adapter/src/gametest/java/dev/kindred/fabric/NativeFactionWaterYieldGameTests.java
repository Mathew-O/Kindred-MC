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
 * In plain terms: a founder out in deep water asks no faction walk until it is out of it; its goal's way out of the water
 * has the turn, as a player swims ashore before walking on to claim land (M-06m3a). On land the same walk is asked as
 * before.
 *
 * Technical, STAGED: the swim-back fixture's own ground ({@link NativeSwimBackGameTests#SEA}), a bedrock pool 40 out each
 * way and four deep, its rim three over the water; a bedrock stand 40 east of the rim. The founder founds a faction, its
 * goal the Nether portal; a claim of a chunk well east of the pool is staged as its chosen move. WATER: it is set in the
 * pool's middle, swimming, its head out; asserted: no faction walk asked (none running, ended or refused) from its
 * founding to {@value #WATCH} ticks after its move is staged, while it is in deep water. Its play chooses a claim of its
 * own at once, as in the field; on main its walk is asked from the water and refused for no route within the tick. On main a faction walk is asked at once from there: in the shipped configuration's runs (seed 101, 8 players)
 * faction walks asked from the sea carried Sol and Echo farther out, 900 s and 704 s, their goal's way out never the turn
 * (M-06m3a's read). LAND, the control: set on the stand; the same walk asked within {@value #WATCH} ticks, as before.
 */
public final class NativeFactionWaterYieldGameTests implements FabricGameTest {
    private static final FactionSettings PACK = FactionSettings.parse(Map.of("border", "60000000"));
    /** Ticks it is watched once its move is staged. */
    static final int WATCH = 200;

    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYield", tickLimit = 1200)
    public void outInDeepWaterItAsksNoFactionWalkUntilItIsOut(TestContext context) {
        run(context, true);
    }

    @GameTest(templateName = NativeSwimBackGameTests.SEA, skyAccess = true, batchId = "factionWaterYieldLand", tickLimit = 1200)
    public void onLandTheSameFactionWalkIsAskedAsBefore(TestContext context) {
        run(context, false);
    }

    private static void run(TestContext context, boolean water) {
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
                    f.runtime.factionsWorldForTest(PACK);
                    f.runtime.factionsTickForTest();
                    f.runtime.factions().clockForTest(-50 * 3_600_000L);
                    context.assertTrue(f.runtime.faction(f.source, player.getUuid(), "create", List.of("Red", "RED")).accepted(), "Floater founds Red");
                    f.runtime.factions().clockForTest(0);
                    BlockPos stand = water ? p : p.add(r + home, 1, 0);
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY() - (water ? 0.4 : 0), stand.getZ() + 0.5, player.getYaw(), player.getPitch());
                    player.setVelocity(0, 0, 0);
                    player.setAir(player.getMaxAir());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    // Its ground and water read a second after it was set there, not on that tick.
                    context.assertTrue(player.age > 0 && (water ? PlayerRuntime.inDeepWater(player) : player.isOnGround() && !player.isTouchingWater()),
                            water ? "In deep water" : "On the stand");
                    // A claim of a chunk well east of the pool and its stand, its chosen move, as its faction play chooses one.
                    BlockPos east = at[0].add(r + home + 120, 0, 0);
                    String chunk = player.getServerWorld().getRegistryKey().getValue() + ":" + (east.getX() >> 4) + ":" + (east.getZ() >> 4);
                    f.runtime.factionMoveSetForTest(f.id, new FactionPlay.Choice(FactionPlay.Kind.CLAIM, chunk, 0, "Claim land east"));
                    staged[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    long since = context.getTick() - staged[0];
                    // A walk asked at all: running now, or already ended, refused or done (a refusal from the water comes
                    // within the tick it is asked, as on main, so running alone would not see it).
                    int asked = f.runtime.factionBlockedForTest(f.id)[0] + f.runtime.factionWalksEndedForTest(f.id).size();
                    boolean walking = f.runtime.factionWalkingForTest(f.id) || asked > 0;
                    if (water) {
                        context.assertTrue(!walking, "No faction walk asked from deep water: " + asked + " ended or refused by " + since + " ticks after its move, at "
                                + player.getBlockPos().subtract(at[0]).toShortString() + " from the pool's middle");
                        if (since < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + since);
                        KindredMod.LOGGER.info("Water-yield fixture (water): no faction walk asked in {} ticks; at {} from the pool's middle, in deep water {}",
                                since, player.getBlockPos().subtract(at[0]).toShortString(), PlayerRuntime.inDeepWater(player));
                    } else {
                        if (!walking) {
                            context.assertTrue(since <= WATCH, "Its faction walk asked from land within " + WATCH + " ticks");
                            throw new net.minecraft.test.GameTestException("Not yet: " + since);
                        }
                        KindredMod.LOGGER.info("Water-yield fixture (land): its faction walk asked {} ticks after its move", since);
                    }
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
