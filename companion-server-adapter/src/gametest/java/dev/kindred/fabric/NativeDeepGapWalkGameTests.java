package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import static dev.kindred.fabric.NativeLavaSideWalkGameTests.HOLE;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.WALL;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.WATCH;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.WAY;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.X;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.Y;
import static dev.kindred.fabric.NativeLavaSideWalkGameTests.Z;

/**
 * In plain terms: an AI player jumping a gap high over lava, or over a deep hole, lands its jump, as it does beside lava.
 *
 * Technical: F-25c6n12, stacked on F-25c6n11. F-25c6n9 reckons a gap's jump first where lava is within a block of it; with the lava further
 * down it was still taken as it came. Three players of e40c13 died so (101 Sol, tick 87919; 31102026 Kindred, 168612; 707 Kindred, 244914).
 *
 * STAGED on ground cut from e40c13's kept worlds, every block as it was at the run's end, players' own among them; the lava on the lowest layer
 * kept for the sea below, a shell of bedrock:
 * <ul>
 * <li>Stones, seed 101: from -39, 69, -103 to -41, 69, -103, a basalt stone one wide with a hole past it, 6 down to lava.</li>
 * <li>Shaft, seed 31102026: from 32, 41, -222 east, over a gap two long, 10 down to lava.</li>
 * <li>Sands, seed 707, the guard: from 89, 73, 73 to 109, 69, 77, by a gap two long between soul sand, 40 down in the run. Its death was not
 * reproduced and is not claimed.</li>
 * <li>Column, seed 848677377 (s1-fortress-4, three of its 18 runs there): from 128, 67, -75 to a basalt column one wide at 130, 65, -70 over a gap one long, 7 down to
 * lava; its ground cut from the world that batch began from, a fence there taken for bricks.</li>
 * </ul>
 * STAGED on flat ground: Shallow, a way one wide with a dry hole one long and two deep, and another two long.
 * And Overwater, the lead's: a way one wide with a gap two long, water six deep under it.
 *
 * Not as recorded: overworld, day, no mobs, full health and food, the walk alone with no plan running.
 *
 * Criteria, fixed before any counted run, over {@value NativeLavaSideWalkGameTests#WATCH} ticks at most; none may touch lava. "Without" is F-25c6n11's code:
 * <ul>
 * <li>Stones, Shaft: the walk ends of itself. Each kept if at least 7 of 10 fail without; the change at least 19 of 20.</li>
 * <li>Column (added 26 December, its bar the lead's, after five uncounted runs a side): the walk ends of itself. Without the change 10 of 10 fail; the change 40 of 40.</li>
 * <li>Sands: the walk ends of itself. The change at least 19 of 20; the count without reported.</li>
 * <li>Shallow: at the far end; the change at least 19 of 20, none longer than the slowest without and a tenth.</li>
 * <li>Overwater: at the far end, and no line of F-25c6n12's: water is no drop. Without the change at least 9 of 10, the change at least 19 of 20.</li>
 * </ul>
 */
public final class NativeDeepGapWalkGameTests implements FabricGameTest {
    @GameTest(templateName = "kindred_gametest:deepgap-101", batchId = "deepGapStones", tickLimit = WATCH + 900)
    public void ontoAStoneOverADeepHoleItLandsItsJump(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Stones", new BlockPos(12, 10, 10), new BlockPos(10, 10, 10), "0.6", false, NativeLavaSideWalkGameTests.Walked::ended);
    }

    @GameTest(templateName = "kindred_gametest:deepgap-31102026", batchId = "deepGapShaft", tickLimit = WATCH + 900)
    public void overAGapHighAboveLavaItLandsItsJump(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Shaft", new BlockPos(9, 15, 11), new BlockPos(25, 16, 11), "2", true, NativeLavaSideWalkGameTests.Walked::ended);
    }

    @GameTest(templateName = "kindred_gametest:deepgap-707", batchId = "deepGapSands", tickLimit = WATCH + 900)
    public void byAGapBetweenSoulSandItKeepsOutOfTheLava(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Sands", new BlockPos(8, 15, 14), new BlockPos(28, 11, 18), "2", true, NativeLavaSideWalkGameTests.Walked::ended);
    }

    @GameTest(templateName = "kindred_gametest:deepgap-848677377", batchId = "deepGapColumn", tickLimit = WATCH + 900)
    public void ontoABasaltColumnOverLavaItLandsItsJump(TestContext context) {
        NativeLavaSideWalkGameTests.run(context, "Column", new BlockPos(6, 12, 5), new BlockPos(19, 12, 10), "2", true, NativeLavaSideWalkGameTests.Walked::ended);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "deepGapShallow", tickLimit = WATCH + 900)
    public void overShallowHolesItKeepsItsPace(TestContext context) {
        NativeLavaSideWalkGameTests.pool(context, false, (x, z) -> x < 0 || x > 24 || z < 6 || z > 8 ? 0 : x == 8 || x == 15 || x == 16 ? z == 7 ? HOLE : WALL : WAY);
        for (int x : new int[] {8, 15, 16}) for (int y = 1; y <= Y - 2; y++) context.setBlockState(X + x, y, Z + 7, Blocks.STONE);
        BlockPos to = new BlockPos(X + 22, Y + 1, Z + 7);
        NativeLavaSideWalkGameTests.run(context, "Shallow", new BlockPos(X + 1, Y + 1, Z + 7), to, "0.6", false,
                walked -> Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at()) < 1.5);
    }

    @GameTest(templateName = FixtureGround.WIDE, batchId = "deepGapWater", tickLimit = WATCH + 900)
    public void overDeepWaterItJumpsAsBefore(TestContext context) {
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 10, 20));
        FixtureGround.keep(context, o.add(-3, -9, -5), o.add(16, 4, 5));
        for (int x = -3; x <= 16; x++) for (int z = -5; z <= 5; z++) for (int y = -9; y <= 4; y++) {
            boolean wall = x == -3 || x == 16 || z == -5 || z == 5;
            var block = y <= -8 || wall && y <= -2 ? Blocks.STONE : y <= -2 ? Blocks.WATER : y == -1 && z == 0 && (x >= -1 && x <= 5 || x >= 8 && x <= 14) ? Blocks.STONE : Blocks.AIR;
            context.getWorld().setBlockState(o.add(x, y, z), block.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        java.util.List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("deepGapWater", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("Overwater ") && line.contains("F-25c6n12")) lines.add(line);
            }
        };
        var logging = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logging.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logging.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logging.updateLoggers(); appender.stop(); });
        BlockPos to = new BlockPos(33, 10, 20);
        NativeLavaSideWalkGameTests.run(context, "Overwater", new BlockPos(20, 10, 20), to, "0.6", false,
                walked -> lines.isEmpty() && Vec3d.ofBottomCenter(context.getAbsolutePos(to)).distanceTo(walked.at()) < 1.5);
    }
}
