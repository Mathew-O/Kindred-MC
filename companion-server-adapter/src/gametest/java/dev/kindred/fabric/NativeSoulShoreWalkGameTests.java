package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import static dev.kindred.fabric.NativeLavaSideWalkGameTests.WATCH;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.WAY;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.X;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.Y;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.Z;

/**
 * In plain terms: an AI player walking on soul sand by the lava sea keeps out of the lava, walks on it rather than jump all
 * along it, and does not hop as it steps down beside lava.
 *
 * Technical: F-25c6n11, stacked on F-25c6n9. A body on soul sand stands at 0.875 and a lava source fills its cell to 0.889, so its side over
 * lava level with the floor is in it; the route asked only for lava beside the body's own cell. And {@code NativeGoToSkill.steer} took
 * every next cell on soul sand for a step up.
 *
 * STAGED on ground cut from e40c12r's kept worlds, every block as it was at the run's end, players' own among them; the lava on the lowest layer
 * kept for the sea below, a shell of bedrock:
 * <ul>
 * <li>Shorewest, Shorenear, seed 20261030, where Kindred died at -34, 31, 46: a walk west along the shore, from -32, 32, 50 and from -33, 32, 47.</li>
 * <li>Stepdown, seed 606, where Echo died at 58, 87, 37: a walk east from 56, 89, 38, down two steps with lava past them.</li>
 * </ul>
 * STAGED on flat ground, 25 by 7: Shoreoff, soul sand with lava level with it all round, begun in the cell beside the lava; Soulflat and
 * Stoneflat, soul sand and stone over a dry drop.
 *
 * Not as recorded: overworld, day, no mobs, full health and food, the walk alone with no plan running.
 *
 * Criteria, fixed before any counted run, over {@value NativeLavaSideWalkGameTests#WATCH} ticks at most; none may touch lava. "Without" is F-25c6n9's code:
 * <ul>
 * <li>Shorewest, Shorenear: the walk ends of itself. Kept if at least 7 of 10 fail without; the change at least 19 of 20.</li>
 * <li>Shoreoff: at the ground's middle. The change at least 19 of 20; the count without reported.</li>
 * <li>Stepdown: the walk ends of itself and it never rises off the ground. The change at least 19 of 20; without reported. It tests the
 * hop, not a death.</li>
 * <li>Soulflat, Stoneflat: at the far end; the change at least 19 of 20, none longer than the slowest without and a tenth.</li>
 * </ul>
 */
public final class NativeSoulShoreWalkGameTests implements FabricGameTest {
    private static BlockPos at2026(int x, int y, int z) { return new BlockPos(x + 48, y - 26, z - 29); }

    private static BlockPos at606(int x, int y, int z) { return new BlockPos(x - 45, y - 80, z - 25); }

    @GameTest(templateName = "kindred_gametest:soulshore-20261030", batchId = "soulShoreWest", tickLimit = WATCH + 900)
    public void westAlongASoulSandShoreItKeepsOutOfTheLava(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Shorewest", at2026(-32, 32, 50), at2026(-44, 32, 46), "2", true, NativeLavaSideWalkGameTests.Walked::ended);
    }

    @GameTest(templateName = "kindred_gametest:soulshore-20261030", batchId = "soulShoreNear", tickLimit = WATCH + 900)
    public void fromBesideTheLavaAlongThatShoreItKeepsOutOfIt(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Shorenear", at2026(-33, 32, 47), at2026(-44, 32, 44), "2", true, NativeLavaSideWalkGameTests.Walked::ended);
    }

    @GameTest(templateName = "kindred_gametest:lavastep-606", batchId = "soulStepDown", tickLimit = WATCH + 900)
    public void downTwoStepsBesideLavaItDoesNotHop(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Stepdown", at606(56, 89, 38), at606(63, 88, 35), "2", true, walked -> walked.ended() && walked.rises() == 0);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "soulShoreOff", tickLimit = WATCH + 900)
    public void begunBesideTheLavaItGetsOffTheShore(TestContext context) { flat(context, "Shoreoff", Blocks.SOUL_SAND, true, 4, 12); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "soulFlat", tickLimit = WATCH + 900)
    public void overFlatSoulSandItKeepsItsPace(TestContext context) { flat(context, "Soulflat", Blocks.SOUL_SAND, false, 7, 22); }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "soulStone", tickLimit = WATCH + 900)
    public void overFlatStoneItKeepsItsPace(TestContext context) { flat(context, "Stoneflat", Blocks.STONE, false, 7, 22); }

    /** Flat ground 25 by 7, z 4 to 10, begun at x 1 and {@code fromZ}, to {@code toX} on its middle line. */
    private static void flat(TestContext context, String name, net.minecraft.block.Block ground, boolean lava, int fromZ, int toX) {
        NativeLavaSideWalkGameTests.pool(context, lava, (x, z) -> x >= 0 && x <= 24 && z >= 4 && z <= 10 ? WAY : 0);
        for (int x = 0; x <= 24; x++) for (int z = 4; z <= 10; z++) context.setBlockState(X + x, Y, Z + z, ground);
        BlockPos to = new BlockPos(X + toX, Y + 1, Z + 7);
        NativeLavaSideWalkGameTests.run(context, name, new BlockPos(X + 1, Y + 1, Z + fromZ), to, "0.6", false,
                walked -> Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at()) < 1.5);
    }
}
