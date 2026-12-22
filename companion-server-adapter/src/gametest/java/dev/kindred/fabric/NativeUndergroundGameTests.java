package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: whether an AI player counts itself below ground is judged from what it sees (no open sky over its head,
 * and the roof it sees when it looks up), never from ground over that roof that it cannot see.
 *
 * Technical, STAGED (F-22c135b), a guard: a stone floor, the player set on it, a roof over it {@value #REACH} each
 * way, the test with sky access, and {@code PortalRunCampaign.underground} asked once the sky light has settled. THIN:
 * a roof of stone one thick at its feet plus two. THICK: the same roof, and stone on up to {@value #MASS} over its feet.
 * The two look the same from under the roof, and the answer is the same in both: below ground. HIGH: the roof one thick
 * at its feet plus four, below ground. LEAVES: a roof of leaves, not below ground (leaves are no cover). The rule reads
 * its own column's heightmap top, which is one over the highest block, so "its feet below the top less two" is "a block
 * at its feet plus two or higher": the first roof over its head, which it sees, whatever lies past it. This holds on
 * main as it is; the census's filing of it as a leak was in error (evidence/F-22c135b.md).
 */
public final class NativeUndergroundGameTests implements FabricGameTest {
    /** How far the roof reaches each way from its column, and how high the THICK case's stone goes over its feet. */
    static final int REACH = 3, MASS = 12;
    /** Ticks it waits once the ground is set, for the sky light to settle. */
    static final int SETTLE = 60;

    enum Roof { THIN, THICK, HIGH, LEAVES }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "undergroundThin", tickLimit = 300)
    public void underAThinRoofItCannotSeePastItCountsItselfBelowGround(TestContext context) {
        run(context, Roof.THIN, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "undergroundThick", tickLimit = 300)
    public void underTheSameRoofWithRockOverItTheAnswerIsTheSame(TestContext context) {
        run(context, Roof.THICK, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "undergroundHigh", tickLimit = 300)
    public void underARoofThreeOverItsFeetItIsBelowGroundAsBefore(TestContext context) {
        run(context, Roof.HIGH, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "undergroundLeaves", tickLimit = 300)
    public void underLeavesItIsNotBelowGroundAsBefore(TestContext context) {
        run(context, Roof.LEAVES, false);
    }

    private static void run(TestContext context, Roof roof, boolean below) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos feet = context.getAbsolutePos(new BlockPos(20, 14, 20));
        long[] built = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Roofed"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos low = feet.add(-REACH - 2, -2, -REACH - 2), high = feet.add(REACH + 2, MASS + 4, REACH + 2);
                    FixtureGround.keep(context, low, high);
                    for (BlockPos cell : BlockPos.iterate(low, high))
                        world.setBlockState(cell, cell.getY() < feet.getY() ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    int at = roof == Roof.HIGH ? 4 : 2, top = roof == Roof.THICK ? MASS : at;
                    BlockState block = roof == Roof.LEAVES ? Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT, true)
                            : Blocks.STONE.getDefaultState();
                    for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) for (int y = at; y <= top; y++)
                        world.setBlockState(feet.add(x, y, z), block);
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                // The light settles before it is asked: whether a cell is under open sky is its sky light, which lags a
                // block set on the same tick.
                .createAndAdd(() -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    boolean answer = PortalRunCampaign.underground(player);
                    int column = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
                    KindredMod.LOGGER.info("Underground fixture ({}): sky over its head {}; the column's heightmap top {} over its feet; below ground {}",
                            roof, world.isSkyVisible(feet.up()), column - feet.getY(), answer);
                    context.assertTrue(answer == below, (below ? "Below ground" : "Not below ground") + " under a " + roof.name().toLowerCase(java.util.Locale.ROOT)
                            + " roof, judged from what it sees (no sky, the roof over its head), not the ground over the roof: answered " + answer);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
