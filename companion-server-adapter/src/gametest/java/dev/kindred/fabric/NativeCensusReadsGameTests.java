package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player asked a question about the ground round it (is it below a rim, in a pit, under a tree's
 * trunk, would a walk take it out under the sky) gives the same answer in two worlds that look the same from where it
 * stands and differ only where it cannot see.
 *
 * Technical, STAGED (F-22c135c, d, f, the census's reads): each case builds world A, lets the light settle, asks the
 * campaign's read as the campaign asks it, changes only cells out of its sight to make world B, lets the light settle,
 * asks again, and asserts the two answers are the same. The player's eyes reach none of the changed cells, and its own
 * cell's light is the same in both.
 * <ul>
 * <li>RIM_ROOF (135c, the census's case): a tunnel two high under a roof one block thick with open sky over it (A) or
 * twenty thick (B). {@code belowRim} and {@code inPit} read the four neighbouring columns' tops.</li>
 * <li>RIM_CANOPY (135c): open floor under the sky, one stone block over its head; over the cell east of it, eight up and
 * hidden by that block, nothing (A) or a glass block (B; glass lets the sky light through). {@code belowRim}.</li>
 * <li>PIT_CANOPY (135c): the same, with walls two high north and south of it. {@code inPit}.</li>
 * <li>TRUNK (135d): open floor under the sky, a log over its head; over that log, three more logs to the sky (A) or two
 * stone (B). {@code underTrunk}.</li>
 * <li>WAY (135f): dug in under stone five thick, a walk to a cell 20 along a tunnel that turns north 4 east of it; 17
 * along the north leg, past the light's reach of anything it sees, a shaft open to the sky (A) or closed (B). The walk's
 * night check ({@code outUnderTheSky}, whose fallback is 135e's and reads its own column alike in both).</li>
 * <li>GROUND (135g): shut in a stone room; ten east of it, outside, ground four thick (A) or the same with a pit three
 * deep dug in it (B). The column {@code PlayerRuntime.ground} gives there (the bring's rail line and crossing read it).</li>
 * <li>EXIT (135h): in the End, shut in an obsidian box forty off the middle; at the middle, a bedrock pillar with the
 * exit portal's blocks round it (A) or without them (B). {@code EndFightLeg.exitPortal}. Its ground there is kept and
 * put back.</li>
 * </ul>
 */
public final class NativeCensusReadsGameTests implements FabricGameTest {
    /** Ticks it waits once the ground is set, for the sky light to settle. */
    static final int SETTLE = 60;

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusRimRoof", tickLimit = 500)
    public void belowARoofThinOrThickItsRimAndPitAreTheSame(TestContext context) {
        run(context, "RIM_ROOF", 0, 0, (world, feet) -> {
            // The tunnel two high, east and west of it; stone round it, its roof one thick and the sky over it.
            box(context, feet.add(-4, -2, -3), feet.add(4, 2, 3), Blocks.STONE.getDefaultState());
            box(context, feet.add(-4, 0, 0), feet.add(4, 1, 0), Blocks.AIR.getDefaultState());
        }, (world, feet) -> box(context, feet.add(-4, 3, -3), feet.add(4, 21, 3), Blocks.STONE.getDefaultState()),
                (f, feet) -> PortalRunCampaign.belowRimForTest(context.getWorld(), feet) + "/" + PortalRunCampaign.inPitForTest(f.player()));
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusRimCanopy", tickLimit = 500)
    public void underACanopyGlassUnseenOverTheNextCellLeavesItsRimTheSame(TestContext context) {
        canopy(context, "RIM_CANOPY", false);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusPitCanopy", tickLimit = 500)
    public void underACanopyGlassUnseenOverTheNextCellLeavesItsPitTheSame(TestContext context) {
        canopy(context, "PIT_CANOPY", true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusTrunk", tickLimit = 500)
    public void underALogWhatLiesOverItUnseenLeavesTheTrunkTheSame(TestContext context) {
        run(context, "TRUNK", 0, 0, (world, feet) -> {
            box(context, feet.add(-3, -1, -3), feet.add(3, -1, 3), Blocks.STONE.getDefaultState());
            box(context, feet.add(0, 2, 0), feet.add(0, 5, 0), Blocks.OAK_LOG.getDefaultState());
        }, (world, feet) -> {
            box(context, feet.add(0, 3, 0), feet.add(0, 5, 0), Blocks.AIR.getDefaultState());
            box(context, feet.add(0, 3, 0), feet.add(0, 4, 0), Blocks.STONE.getDefaultState());
        }, (f, feet) -> String.valueOf(PortalRunCampaign.underTrunkForTest(context.getWorld(), feet)));
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusWay", tickLimit = 500)
    public void aShaftOnItsWayOutOfSightLeavesTheWalksNightCheckTheSame(TestContext context) {
        BlockPos[] to = new BlockPos[1];
        run(context, "WAY", 4, -17, (world, feet) -> {
            box(context, feet.add(-3, -2, -24), feet.add(8, 6, 4), Blocks.STONE.getDefaultState());
            box(context, feet.add(0, 0, 0), feet.add(4, 1, 0), Blocks.AIR.getDefaultState());
            box(context, feet.add(4, 0, -20), feet.add(4, 1, 0), Blocks.AIR.getDefaultState());
            to[0] = feet.add(4, 0, -20);
            // A: the shaft open to the sky, 17 along the north leg.
            box(context, feet.add(4, 2, -17), feet.add(4, 6, -17), Blocks.AIR.getDefaultState());
        }, (world, feet) -> box(context, feet.add(4, 2, -17), feet.add(4, 6, -17), Blocks.STONE.getDefaultState()),
                (f, feet) -> String.valueOf(PortalRunCampaign.outUnderTheSkyForTest(f.player(), to[0])));
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusGround", tickLimit = 500)
    public void shutInAPitOutsideLeavesTheGroundItReadsTheSame(TestContext context) {
        run(context, "GROUND", 10, 0, (world, feet) -> {
            box(context, feet.add(-3, -4, -3), feet.add(12, -1, 3), Blocks.STONE.getDefaultState());
            box(context, feet.add(-2, 0, -2), feet.add(2, 3, 2), Blocks.STONE.getDefaultState());
            box(context, feet.add(-1, 0, -1), feet.add(1, 2, 1), Blocks.AIR.getDefaultState());
        }, (world, feet) -> box(context, feet.add(10, -3, 0), feet.add(10, -1, 0), Blocks.AIR.getDefaultState()),
                (f, feet) -> String.valueOf(PlayerRuntime.groundForTest(context.getWorld()).at(feet.getX() + 10, feet.getZ())));
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "censusExit", tickLimit = 500)
    public void shutInFarFromTheMiddleOfTheEndItsExitPortalIsTheSame(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        List<String> answers = new ArrayList<>();
        Vec3d[] home = new Vec3d[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Looker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var end = context.getWorld().getServer().getWorld(net.minecraft.world.World.END);
                    context.assertTrue(end != null, "The End");
                    BlockPos feet = new BlockPos(40, 80, 0);
                    FixtureGround.keep(context, end, new BlockPos(-3, 60, -3), new BlockPos(3, 80, 3));
                    FixtureGround.keep(context, end, feet.add(-2, -1, -2), feet.add(2, 3, 2));
                    for (BlockPos at : BlockPos.iterate(-3, 60, -3, 3, 80, 3)) end.setBlockState(at, Blocks.AIR.getDefaultState());
                    for (int y = 60; y <= 74; y++) end.setBlockState(new BlockPos(0, y, 0), Blocks.BEDROCK.getDefaultState());
                    for (BlockPos at : BlockPos.iterate(-1, 70, -1, 1, 70, 1)) if (at.getX() != 0 || at.getZ() != 0) end.setBlockState(at, Blocks.END_PORTAL.getDefaultState());
                    box(end, feet.add(-2, -1, -2), feet.add(2, 3, 2), Blocks.OBSIDIAN.getDefaultState());
                    box(end, feet.add(-1, 0, -1), feet.add(1, 2, 1), Blocks.AIR.getDefaultState());
                    var player = f.player();
                    home[0] = player.getPos();
                    player.teleport(end, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().getWorld().getRegistryKey() == net.minecraft.world.World.END, "In the End"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var end = player.getServerWorld();
                    answers.add(String.valueOf(EndFightLeg.exitPortalForTest(end).isPresent()));
                    for (BlockPos at : BlockPos.iterate(-1, 70, -1, 1, 70, 1)) if (at.getX() != 0 || at.getZ() != 0) end.setBlockState(at, Blocks.AIR.getDefaultState());
                    answers.add(String.valueOf(EndFightLeg.exitPortalForTest(end).isPresent()));
                    answers.add(String.valueOf(WorldKnowledge.looks(player, 64).ground(0, 0).isPresent()));
                    KindredMod.LOGGER.info("Census reads fixture EXIT: A {}, B {}; the middle's top seen: {}", answers.get(0), answers.get(1), answers.get(2));
                    player.teleport(context.getWorld(), home[0].x, home[0].y, home[0].z, 0, 0);
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    context.assertTrue(answers.get(2).equals("false"), "EXIT: the middle out of its sight");
                    context.assertTrue(answers.get(0).equals(answers.get(1)),
                            "EXIT: the same answer in two worlds alike where it can see: A " + answers.get(0) + ", B " + answers.get(1));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void box(net.minecraft.server.world.ServerWorld world, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos cell : BlockPos.iterate(a, b)) world.setBlockState(cell, state);
    }

    private static void canopy(TestContext context, String name, boolean walls) {
        run(context, name, 1, 0, (world, feet) -> {
            box(context, feet.add(-3, -1, -3), feet.add(3, -1, 3), Blocks.STONE.getDefaultState());
            world.setBlockState(feet.up(2), Blocks.STONE.getDefaultState());
            if (walls) {
                box(context, feet.add(0, 0, -1), feet.add(0, 1, -1), Blocks.STONE.getDefaultState());
                box(context, feet.add(0, 0, 1), feet.add(0, 1, 1), Blocks.STONE.getDefaultState());
            }
        }, (world, feet) -> world.setBlockState(feet.add(1, 8, 0), Blocks.GLASS.getDefaultState()),
                (f, feet) -> walls ? String.valueOf(PortalRunCampaign.inPitForTest(f.player()))
                        : String.valueOf(PortalRunCampaign.belowRimForTest(context.getWorld(), feet)));
    }

    interface Build { void build(net.minecraft.server.world.ServerWorld world, BlockPos feet); }

    interface Ask { String ask(NativePaidSkillsGameTests.Fixture f, BlockPos feet); }

    private static String tops(net.minecraft.server.world.ServerWorld world, BlockPos feet) {
        var out = new StringBuilder();
        for (BlockPos at : List.of(feet, feet.east(), feet.north(), feet.south(), feet.west())) {
            out.append(out.isEmpty() ? "" : " ").append(world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - feet.getY());
        }
        return out.toString();
    }

    private static void box(TestContext context, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos cell : BlockPos.iterate(a, b)) context.getWorld().setBlockState(cell, state);
    }

    private static void run(TestContext context, String name, int hx, int hz, Build a, Build b, Ask ask) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 300);
        BlockPos feet = context.getAbsolutePos(new BlockPos(20, 8, 32));
        List<String> answers = new ArrayList<>();
        long[] built = {-1};
        Vec3d[] away = new Vec3d[1];
        Function<String, Runnable> settle = label -> () -> context.assertTrue(context.getTick() - built[0] >= SETTLE, "The light settling (" + label + ")");
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Looker"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // Its body waits where it stood, out of the box, while the light settles: never in the ground set round it.
                    away[0] = f.player().getPos();
                    FixtureGround.keep(context, feet.add(-5, -3, -26), feet.add(10, 24, 6));
                    box(context, feet.add(-5, -3, -26), feet.add(10, 24, 6), Blocks.AIR.getDefaultState());
                    a.build(world, feet);
                    world.setTimeOfDay(1_000);
                    built[0] = context.getTick();
                })
                .createAndAdd(settle.apply("A"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    answers.add(ask.ask(f, feet));
                    answers.add(tops(context.getWorld(), feet));
                    answers.add(String.valueOf(WorldKnowledge.looks(player, 64).ground(feet.getX() + hx, feet.getZ() + hz).isPresent()));
                    player.refreshPositionAndAngles(away[0].x, away[0].y, away[0].z, 0, 0);
                    b.build(context.getWorld(), feet);
                    built[0] = context.getTick();
                })
                .createAndAdd(settle.apply("B"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90, 10);
                    player.setVelocity(Vec3d.ZERO);
                    answers.add(ask.ask(f, feet));
                    answers.add(String.valueOf(WorldKnowledge.looks(player, 64).ground(feet.getX() + hx, feet.getZ() + hz).isPresent()));
                    KindredMod.LOGGER.info("Census reads fixture {}: A {}, B {}; the tops over its column and east, north, south, west of it, from its feet: A {}, B {}; the changed column's top seen: A {}, B {}",
                            name, answers.get(0), answers.get(3), answers.get(1), tops(context.getWorld(), feet), answers.get(2), answers.get(4));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    // In B the changed column's top is a changed cell, and out of its sight (in A it may be the ground both share).
                    context.assertTrue(answers.get(4).equals("false"), name + ": B's changed column's top out of its sight");
                    context.assertTrue(answers.get(0).equals(answers.get(3)),
                            name + ": the same answer in two worlds alike where it can see: A " + answers.get(0) + ", B " + answers.get(3));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
