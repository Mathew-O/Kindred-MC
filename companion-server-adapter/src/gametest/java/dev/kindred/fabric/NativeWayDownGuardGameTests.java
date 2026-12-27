package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;

/**
 * In plain terms: the way down from up high (F-25c6k32) is for a player up high, and for no other. In a pit it climbs out, below
 * its home it goes home, on flat ground it digs nothing, over lava or on a thin floor high up it stays where it is, on a slope
 * it stops at its tree's foot, and of a roof it breaks nothing.
 *
 * STAGED: ground laid by the fixture; a goal in its wood stage with no tree in sight and an empty bag; and three refused walks
 * from where it stands handed to its goal every half second, so that it counts as stranded all through
 * (on the slope until it is on its way down).
 */
public final class NativeWayDownGuardGameTests implements FabricGameTest {
    private static final int WATCH = 1200;

    private enum Ground { FLAT, PIT, HOME_UP, LAVA, THIN, SLOPE, ROOF }

    /** On flat ground, stranded: no block of the ground under it dug. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownFlat", tickLimit = 2400)
    public void strandedOnFlatGroundItDigsNothing(TestContext context) { play(context, Ground.FLAT); }

    /** In a hole of dirt three deep, stranded: it climbs out, as before. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownPit", tickLimit = 2400)
    public void strandedInAPitItStillClimbsOut(TestContext context) { play(context, Ground.PIT); }

    /** On a step of a hill, a drop of five on one side and its home six up the other: it still goes up home. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownHome", tickLimit = 2400)
    public void strandedBelowItsHomeItStillGoesUpHome(TestContext context) { play(context, Ground.HOME_UP); }

    /** On a pillar six up with lava all about its foot: it does not go down, and lives. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownLava", tickLimit = 2400)
    public void onAPillarOverLavaItDoesNotGoDown(TestContext context) { play(context, Ground.LAVA); }

    /** On a floor one thick nine up, health ten, a fall it cannot afford: it does not dig the floor out. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownThin", tickLimit = 2400)
    public void onAThinFloorHighUpItDoesNotDigItOut(TestContext context) { play(context, Ground.THIN); }

    /**
     * On a tree's top over a slope, the ground at its trunk seven over the ground in sight down the slope: down to the trunk's foot and
     * off, not a block of the ground under the trunk dug. The logs it digs out are taken from its bag, so that it wants wood to the end.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownSlope", tickLimit = 2400)
    public void downATreeOnASlopeItStopsAtTheTreesFoot(TestContext context) { play(context, Ground.SLOPE); }

    /** On a roof of logs on posts of logs and walls of planks, an oak's leaves three off: not a block of it broken. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "wayDownRoof", tickLimit = 2400)
    public void onARoofOfLogsItBreaksNothingOfIt(TestContext context) { play(context, Ground.ROOF); }

    private static void lay(TestContext context, BlockPos from, BlockPos to, Block block) {
        for (BlockPos at : BlockPos.iterate(from, to)) context.getWorld().setBlockState(at, block.getDefaultState());
    }

    private static void play(TestContext context, Ground ground) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2300);
        BlockPos base = context.getAbsolutePos(new BlockPos(40, 0, 40)).toImmutable(); // Feet on the field's floor.
        BlockPos start = switch (ground) {
            case FLAT -> base.up(5);
            case PIT -> base;
            case HOME_UP -> base.up(5);
            case LAVA -> base.up(6);
            case THIN -> base.up(9);
            case SLOPE -> base.up(15);
            case ROOF -> base.up(6);
        };
        java.util.Map<BlockPos, net.minecraft.block.BlockState> kept = new java.util.HashMap<>();
        int[] watched = {0}, stranded = {0}, dug = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Guard"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, base.add(-14, -2, -14), base.add(14, 20, 14));
                    lay(context, base.add(-14, -1, -14), base.add(14, -1, 14), Blocks.STONE);
                    lay(context, base.add(-14, 0, -14), base.add(14, 20, 14), Blocks.AIR);
                    switch (ground) {
                        case FLAT -> {
                            // A plateau of dirt five up, walled three high at its rim: ground to dig, and none lower to see.
                            lay(context, base.add(-14, 0, -14), base.add(14, 7, 14), Blocks.BEDROCK);
                            lay(context, base.add(-13, 0, -13), base.add(13, 4, 13), Blocks.DIRT);
                            lay(context, base.add(-13, 5, -13), base.add(13, 7, 13), Blocks.AIR);
                        }
                        case PIT -> {
                            lay(context, base.add(-8, 0, -8), base.add(8, 2, 8), Blocks.DIRT);
                            lay(context, base, base.up(2), Blocks.AIR);
                        }
                        case HOME_UP -> {
                            // The step it stands on, five up and wide; stairs east from it up to the hill's top, six over it.
                            lay(context, base.add(0, 0, -5), base.add(14, 4, 5), Blocks.DIRT);
                            for (int up = 1; up <= 6; up++) lay(context, base.add(2 + up, 5, -5), base.add(14, 4 + up, 5), Blocks.DIRT);
                        }
                        case LAVA -> {
                            lay(context, base.add(-6, 0, -6), base.add(6, 0, 6), Blocks.STONE);
                            lay(context, base.add(-5, 0, -5), base.add(5, 0, 5), Blocks.LAVA);
                            lay(context, base, base.up(5), Blocks.STONE);
                        }
                        case THIN -> lay(context, base.add(-1, 8, -1), base.add(1, 8, 1), Blocks.STONE);
                        case SLOPE -> {
                            // Ground eight up west and at the trunk, down two blocks a step east of it to one up; the trunk six high, leaves about its top.
                            for (int x = -14; x <= 14; x++) lay(context, base.add(x, 0, -14), base.add(x, 7 - Math.max(0, Math.min(7, 2 * x)), 14), Blocks.DIRT);
                            // A thin crown, so that its trunk is the only column in it to dig.
                            for (BlockPos at : new BlockPos[] {base.up(14), base.add(1, 13, 0), base.add(-1, 13, 0), base.add(0, 13, 1), base.add(0, 13, -1)})
                                world.setBlockState(at, Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.state.property.Properties.DISTANCE_1_7, 1));
                            lay(context, base.up(8), base.up(13), Blocks.OAK_LOG);
                            for (BlockPos at : BlockPos.iterate(base.up(1), base.up(7))) kept.put(at.toImmutable(), Blocks.DIRT.getDefaultState());
                        }
                        case ROOF -> {
                            lay(context, base.add(-2, 0, -2), base.add(2, 4, 2), Blocks.OAK_PLANKS);
                            lay(context, base.add(-1, 0, -1), base.add(1, 4, 1), Blocks.AIR);
                            for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) lay(context, base.add(x, 0, z), base.add(x, 4, z), Blocks.OAK_LOG);
                            lay(context, base.add(-2, 5, -2), base.add(2, 5, 2), Blocks.OAK_LOG);
                            for (BlockPos at : BlockPos.iterate(base.add(-2, 0, -2), base.add(2, 5, 2))) kept.put(at.toImmutable(), world.getBlockState(at));
                            lay(context, base.add(5, 0, 0), base.add(5, 4, 0), Blocks.OAK_LOG);
                            for (BlockPos at : BlockPos.iterate(base.add(4, 4, -1), base.add(6, 6, 1))) if (world.getBlockState(at).isAir()) world.setBlockState(at,
                                    Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.state.property.Properties.DISTANCE_1_7, 1));
                        }
                    }
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    boolean hurt = ground == Ground.THIN || ground == Ground.SLOPE || ground == Ground.ROOF;
                    player.getInventory().clear();
                    player.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.setHealth(hurt ? 10 : 20);
                    player.getHungerManager().setFoodLevel(hurt ? 10 : 20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (ground == Ground.HOME_UP) {
                        var memory = new com.google.gson.JsonObject();
                        var home = new com.google.gson.JsonArray();
                        home.add(12 + 16);
                        home.add(11 + 5);
                        home.add(16);
                        memory.addProperty("version", 1);
                        memory.add("home", home);
                        var dropped = f.runtime.campaignForTest(f.id).restoreMemory(memory, base.add(-16, -5, -16), 33, 33, world.getServer().getTicks(), "minecraft:overworld");
                        context.assertTrue(dropped.isEmpty(), "Its home put in: " + dropped);
                    }
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    if (player == null || !player.isAlive()) throw new GameTestException("The player died");
                    var campaign = f.runtime.campaignForTest(f.id);
                    if (watched[0] % 10 == 0 && !(ground == Ground.SLOPE && dug[0] > 0)) {
                        BlockPos at = player.getBlockPos();
                        for (int n = 0; n < PortalRunCampaign.STRANDED; n++) campaign.taskFinished(new PortalRunCampaign.Task("native_goto",
                                Map.of("x", String.valueOf(at.getX() + 40), "y", String.valueOf(at.getY()), "z", String.valueOf(at.getZ() + n)), "Walk to logs at staged " + n),
                                false, context.getWorld().getServer().getTicks());
                    }
                    // The trunk's own logs taken from it, or it has its wood half way down and is after something else.
                    if (ground == Ground.SLOPE) player.getInventory().clear();
                    if (campaign.stranded()) stranded[0]++;
                    if (campaign.goingDown()) dug[0]++;
                    watched[0]++;
                    BlockPos now = player.getBlockPos();
                    boolean up = ground == Ground.PIT ? now.getY() >= base.getY() + 3 && player.isOnGround() : ground == Ground.HOME_UP && now.getY() >= base.getY() + 11 && player.isOnGround();
                    for (var one : kept.entrySet()) if (!context.getWorld().getBlockState(one.getKey()).equals(one.getValue())) throw new GameTestException(
                            "It broke " + one.getValue().getBlock() + " at " + one.getKey().subtract(base).toShortString() + " after " + watched[0] + " ticks");
                    if (ground == Ground.SLOPE) {
                        context.assertTrue(dug[0] > 0 && player.isOnGround() && Math.max(Math.abs(now.getX() - base.getX()), Math.abs(now.getZ() - base.getZ())) >= 2 && now.getY() <= base.getY() + 8,
                                "Not down at the foot and off yet after " + watched[0] + " ticks, at " + now.subtract(base).toShortString());
                        KindredMod.LOGGER.info("WAYDOWN guard SLOPE down and off after {} ticks at {}", watched[0], now.subtract(base).toShortString());
                        return;
                    }
                    boolean climbs = ground == Ground.PIT || ground == Ground.HOME_UP;
                    if (dug[0] > 0) throw new GameTestException("It went down its column, at " + now.subtract(base).toShortString() + " after " + watched[0] + " ticks");
                    if (!climbs && ground != Ground.ROOF && now.getY() < start.getY()) throw new GameTestException("It went down, to " + now.subtract(base).toShortString() + " after " + watched[0] + " ticks");
                    if (!climbs && ground != Ground.FLAT && watched[0] < WATCH) context.assertTrue(false, "Watched " + watched[0]);
                    if (ground == Ground.FLAT && watched[0] < WATCH) context.assertTrue(false, "Watched " + watched[0]);
                    context.assertTrue(!climbs || up, "Not up yet after " + watched[0] + " ticks, at " + now.subtract(base).toShortString());
                    context.assertTrue(stranded[0] > 0, "Never stranded: the guard shows nothing");
                    KindredMod.LOGGER.info("WAYDOWN guard {} holds after {} ticks, stranded in {} of them, at {}", ground, watched[0], stranded[0], now.subtract(base).toShortString());
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
