package dev.kindred.fabric;

import dev.kindred.core.factions.FactionPlay;
import dev.kindred.core.factions.FactionSettings;
import dev.kindred.core.factions.Territory;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: a founder under a ledge, a wall before it that hides all of its way east, asks no faction walk toward a
 * point it cannot see to stand on: past the wall its leg would end in mid-air, twenty blocks over the ground, where no
 * route ends (F-35i2a1). One that sees ground to stand on at its leg's end walks there, as before.
 *
 * Technical, STAGED: 200 blocks from the world's spawn, inside a 250-block spawn exclusion, as in the plateau fixture, so
 * that its first claim is east of it, past the exclusion. A stone floor 20 over the world's ground; over the founder a
 * stone ledge 3 above it, the sky open to its west; 3 blocks east of it a stone wall, the floor's whole width and 7 high,
 * and past the wall nothing down to the ground. Its first leg's 48 blocks end there at its own height. No goal of its own,
 * 16 bread. On main the own-height end is kept ("for the route to find the way") and its walk is refused for no route;
 * here no walk is asked. Asserted on what the walk is asked as (the destination the runtime gives it) and on the refused
 * walks: no end given, and no faction walk refused within {@value #WATCH} ticks. The control: no wall, the floor running
 * on east past the leg's end at its own height; its leg's end ground it could stand on, and its walk there done.
 *
 * In E-40-style runs on main 74513cf4 (Factions seed 109, bases on), 35 of 37 faction walks refused for no route ended at
 * its own height 20 to 48 blocks off on a cell no one could stand on, and none of the 34 traced had a route from any cell
 * beside where it stood (F-35i2a1's diagnostic read).
 */
public final class NativeFactionUnseenEndGameTests implements FabricGameTest {
    private static final FactionSettings PACK = FactionSettings.parse(Map.of("border", "60000000", "spawnExclusion", "250"));
    /** How long it is watched for a refused faction walk once its first claim is chosen. */
    static final int WATCH = 600;
    /** How far over the world's ground its floor is. */
    static final int RISE = 20;

    /** Under a ledge, a wall hiding its way east: no walk asked toward the point in the air past it. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "factionUnseenEnd", tickLimit = 2000)
    public void underALedgeWithItsWayHiddenItAsksNoWalkTowardAPointItCannotSeeToStandOn(TestContext context) {
        run(context, true);
    }

    /** The control: no wall, its floor running on east; ground at its leg's end it sees, and walks to, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "factionUnseenEndControl", tickLimit = 2000)
    public void underALedgeSeeingGroundAtItsLegsEndItWalksThereAsBefore(TestContext context) {
        run(context, false);
    }

    private static void run(TestContext context, boolean wall) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1900);
        var world = context.getWorld();
        var server = world.getServer();
        world.getChunk(200 >> 4, 8 >> 4);
        int ground = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, 200, 8);
        int floor = ground + RISE;
        int east = wall ? 206 : 262;
        long[] start = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Mason"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, new BlockPos(176, ground, 0), new BlockPos(262, floor + 10, 16));
                    for (int x = 180; x <= 262; x++) for (int z = 0; z <= 16; z++) for (int y = ground; y <= floor + 10; y++) {
                        boolean slab = y == floor && x <= east;
                        // The ledge: 3 over where it stands, from x 196 east; the sky open to its west.
                        boolean ledge = y == floor + 4 && x >= 196 && x <= 206;
                        boolean wallHere = wall && x == 203 && y > floor && y <= floor + 7;
                        world.setBlockState(new BlockPos(x, y, z), (slab || ledge || wallHere ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                })
                .createAndAdd(() -> {
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.BREAD, 16));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(200.5, floor + 1, 8.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NONE) == 1, "No goal");
                    f.runtime.factionsWorldForTest(PACK);
                    f.runtime.factionsTickForTest();
                    f.runtime.factions().clockForTest(-50 * 3_600_000L);
                    context.assertTrue(f.runtime.faction(f.source, player.getUuid(), "create", List.of("Red", "RED")).accepted(), "Mason founds Red");
                    f.runtime.factions().clockForTest(0);
                    var choice = f.runtime.factionChooseForTest(f.id);
                    context.assertTrue(choice != null && choice.kind() == FactionPlay.Kind.CLAIM, "A first claim chosen: " + choice);
                    context.assertTrue(Territory.Chunk.of(choice.target()).nearestToSpawn() >= PACK.spawnExclusion(),
                            "Its first claim outside the spawn exclusion: " + choice);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.isOnGround() && player.getBlockY() == floor + 1, "Standing under the ledge: " + player.getBlockPos().toShortString());
                    var end = f.runtime.factionDestinationForTest(f.id);
                    KindredMod.LOGGER.info("Unseen-end fixture ({}): its first leg's end {}, standing at {}", wall ? "wall" : "control", end,
                            player.getBlockPos().toShortString());
                    if (wall) context.assertTrue(end == null, "No end given where it sees no ground to stand on: " + end
                            + (end == null ? "" : " on " + world.getBlockState(end.down())));
                    else context.assertTrue(end != null && end.getY() == floor + 1 && end.getX() > 200 && world.getBlockState(end.down()).isOf(Blocks.STONE),
                            "Its leg's end ground it sees and could stand on: " + end);
                    start[0] = server.getTicks();
                })
                .createAndAdd(() -> {
                    int[] blocked = f.runtime.factionBlockedForTest(f.id);
                    int ended = f.runtime.factionOverWaterForTest(f.id)[1];
                    context.assertTrue(blocked[0] == 0, "No faction walk refused: " + blocked[0] + " refused, at " + f.player().getBlockPos().toShortString()
                            + ", move " + f.runtime.factionMoveForTest(f.id));
                    if (wall) {
                        if (server.getTicks() - start[0] < WATCH) throw new net.minecraft.test.GameTestException("Watching: " + (server.getTicks() - start[0]));
                    } else {
                        context.assertTrue(server.getTicks() - start[0] <= WATCH || ended >= 1, "Its first leg walked within " + WATCH + " ticks: none, at "
                                + f.player().getBlockPos().toShortString() + ", move " + f.runtime.factionMoveForTest(f.id));
                        context.assertTrue(ended >= 1, "Its first leg walked");
                    }
                    KindredMod.LOGGER.info("Unseen-end fixture ({}): {} refused, {} walks ended, at {}", wall ? "wall" : "control", blocked[0], ended,
                            f.player().getBlockPos().toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
