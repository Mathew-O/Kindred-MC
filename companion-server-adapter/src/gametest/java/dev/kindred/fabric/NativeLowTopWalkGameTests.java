package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.util.Map;

/**
 * In plain terms: an AI player standing on the bed in a trading hall's cell (one block wide, walls either side and at the
 * bed's head), or on slabs walled in the same way, walks out of it when asked, stepping off onto the floor, rather than
 * finding "no walkable route" from where it stands.
 *
 * Technical: F-22c137. In a local run of the Bring class on main d1978ea9 (run 4 of 10), the given-up bring's take-back
 * asked for a walk to a rail of its line while Hal was on the bed at the head of a hall cell (bounced onto it collecting a
 * drop: 0.18 to 0.0 over the bed's top). The route is searched from the block the feet are in, there the bed's own: no
 * stand (the navigator has none on a bed's top), and none beside it to step to (walls, and the bed's own foot). Each of
 * three walks in three ticks was "no walkable route" (expanded 1), the take-back ended at three blocked steps, and the
 * hall's door was never put back ({@code givenUpWithTheCartDownHalStillPutsItsHallsDoorBack} failed).
 */
public final class NativeLowTopWalkGameTests implements FabricGameTest {
    /** How long it has to walk out. */
    private static final int BUDGET = 200;

    /**
     * STAGED, a trading hall's cell as {@code TradingHall} builds one:
     * - a floor of oak planks, open over;
     * - a white bed on it facing north, its head against a back wall of planks three high, its foot to the south;
     * - walls of planks three high either side of the bed, from the back wall to the bed's foot; the floor before the
     *   foot open, as the villager's floor;
     * - the player set standing on the bed's head, on its top;
     * - a walk asked for to the floor six blocks south of the bed's head, out of the cell.
     *
     * Fails if the walk ends any way but completed, or if its feet are not within a block of where it was asked to go,
     * within {@value #BUDGET} ticks. Passes with the walk completed there.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lowTopWalkBed", tickLimit = BUDGET + 400)
    public void aWalkAskedForFromABedInAHallCellIsWalked(TestContext context) {
        var bed = Blocks.WHITE_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
        walkOut(context, bed.with(BedBlock.PART, BedPart.HEAD), bed.with(BedBlock.PART, BedPart.FOOT), 0.5625, "Sleeper");
    }

    /**
     * STAGED, as the last, with two bottom oak slabs where the bed was (a slab's top, 0.5, is as low as a bed's): the
     * player set standing on the slab against the back wall.
     *
     * Fails and passes as the last.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lowTopWalkSlab", tickLimit = BUDGET + 400)
    public void aWalkAskedForFromSlabsInAHallCellIsWalked(TestContext context) {
        var slab = Blocks.OAK_SLAB.getDefaultState();
        walkOut(context, slab, slab, 0.5, "Stepper");
    }

    private static void walkOut(TestContext context, net.minecraft.block.BlockState back, net.minecraft.block.BlockState front, double top, String name) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, BUDGET + 300);
        BlockPos o = context.getAbsolutePos(new BlockPos(8, 0, 8));
        BlockPos head = o.add(0, 2, 0), target = o.add(0, 2, 6);
        long[] asked = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, o.add(-3, 1, -3), o.add(3, 5, 8));
                    for (int x = -3; x <= 3; x++) for (int z = -3; z <= 8; z++) {
                        world.setBlockState(o.add(x, 1, z), Blocks.OAK_PLANKS.getDefaultState());
                        for (int y = 2; y <= 5; y++) world.setBlockState(o.add(x, y, z), Blocks.AIR.getDefaultState());
                    }
                    for (int y = 2; y <= 4; y++) {
                        world.setBlockState(o.add(0, y, -1), Blocks.OAK_PLANKS.getDefaultState());
                        for (int z = -1; z <= 1; z++) {
                            world.setBlockState(o.add(-1, y, z), Blocks.OAK_PLANKS.getDefaultState());
                            world.setBlockState(o.add(1, y, z), Blocks.OAK_PLANKS.getDefaultState());
                        }
                    }
                    world.setBlockState(head, back);
                    world.setBlockState(head.south(), front);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null, "Its body");
                    player.refreshPositionAndAngles(head.getX() + 0.5, head.getY() + top, head.getZ() + 0.5, 180, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.isOnGround() && player.getBlockPos().equals(head), "On the low top at the back wall: " + player.getPos());
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    KindredMod.LOGGER.info("Low top walk: asked from {} (on the ground {}), the feet's block {}", player.getPos(), player.isOnGround(),
                            context.getWorld().getBlockState(BlockPos.ofFloored(player.getX(), player.getY() + 0.2, player.getZ())));
                    context.assertTrue(f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(target.getX()),
                            "y", String.valueOf(target.getY()), "z", String.valueOf(target.getZ()), "range", "0.5")) == 1, "The walk taken up");
                    asked[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    var task = f.runtime.nativeTaskForTest(f.id);
                    var player = f.player();
                    String work = String.valueOf(f.runtime.nativeActivityStatus(Actor.console(), f.id).work());
                    context.assertTrue(java.util.Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(task[1]), "Walking: " + task[1] + ", " + work);
                    KindredMod.LOGGER.info("Low top walk: {} ({}) after {} ticks, the feet at {}", task[1], work, context.getTick() - asked[0],
                            player.getBlockPos().subtract(o).toShortString());
                    context.assertTrue(work.startsWith("Completed native_goto"), "The walk asked for from the low top: " + work
                            + " (feet at " + player.getBlockPos().subtract(o).toShortString() + ")");
                    context.assertTrue(player.getBlockPos().getManhattanDistance(target) <= 1, "Where it was asked to go: "
                            + player.getBlockPos().subtract(o).toShortString());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
