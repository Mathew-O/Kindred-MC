package dev.kindred.fabric;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/**
 * In plain terms: the game keeps water and lava at the height they really have, so that players see across them (F-22c226).
 *
 * The game keeps one shape for each state of a fluid while it runs, made from the first that is asked about; the mod asks at its start. STAGED where it
 * says so: the kept shapes are emptied or set by hand, and put back as they were found, for they outlive the test. The sea, the wall and the looks from it
 * are {@link NativeSeabedWaterGameTests}' own.
 */
public final class NativeWaterShapeGameTests implements FabricGameTest {
    /** Every state the mod asked for is kept at its own height, on this server too, and asking of it under more of the same changes nothing. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterShapeKept")
    public void stillAndFlowingWaterAndLavaKeepTheirOwnHeightUnderMoreOfTheSameToo(TestContext context) {
        BlockPos low = context.getAbsolutePos(new BlockPos(3, 3, 3));
        var world = context.getWorld();
        var before = new HashMap<BlockPos, net.minecraft.block.BlockState>();
        for (int y = 0; y <= 1; y++) before.put(low.up(y), world.getBlockState(low.up(y)));
        try {
            for (FluidState state : FluidShapes.asked()) {
                for (int y = 0; y <= 1; y++) world.setBlockState(low.up(y), state.getBlockState(), Block.FORCE_STATE);
                double under = state.getShape(world, low).getMax(Direction.Axis.Y);
                context.assertTrue(under == state.getHeight() && FluidShapes.height(state) == state.getHeight(),
                        state + " kept at " + under + ", its own height " + state.getHeight());
            }
        } finally {
            before.forEach((at, state) -> world.setBlockState(at, state, Block.FORCE_STATE));
        }
        context.complete();
    }

    /** STAGED: the game's kept shapes emptied, then asked as at the mod's start: those sixteen are kept, and no falling one. What was kept is put back. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterShapeFalling")
    public void theFallingStatesAreLeftToTheGame(TestContext context) {
        var kept = new HashSet<FluidState>();
        for (var fluid : new net.minecraft.fluid.Fluid[] {Fluids.WATER, Fluids.FLOWING_WATER, Fluids.LAVA, Fluids.FLOWING_LAVA}) {
            var of = shapes(fluid);
            var was = new HashMap<>(of);
            of.clear();
            try {
                for (FluidState state : FluidShapes.asked()) if (state.getFluid() == fluid) FluidShapes.height(state);
                kept.addAll(of.keySet());
            } finally {
                of.clear();
                of.putAll(was);
            }
        }
        context.assertTrue(kept.equals(new HashSet<>(FluidShapes.asked())) && kept.size() == 16, "The sixteen asked for, and only those: " + kept);
        context.assertTrue(kept.stream().noneMatch(state -> state.contains(FlowableFluid.FALLING) && state.get(FlowableFluid.FALLING)), "None that falls: " + kept);
        context.complete();
    }

    /** STAGED: a server that has kept nothing yet; the mod's start; then its first look at water is at the sea's deep. From the shore it sees the lake all the same. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "waterShapeDeep", tickLimit = 400)
    public void afterTheModsStartAFirstLookAtDeepWaterDoesNotShortenItsSight(TestContext context) {
        fromTheShore(context, "Deeplook", true, deep -> {
            shapes(WATER.getFluid()).remove(WATER);
            FluidShapes.keep();
            WATER.getShape(context.getWorld(), deep);
        });
    }

    /** STAGED: a server gone wrong, water's shape set by hand as a first look at deep water leaves it: from the shore only the lake's nearest rows are seen. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "waterShapeWrong", tickLimit = 400)
    public void withWaterKeptAsAFullBlockOnlyTheNearestRowsAreSeen(TestContext context) {
        fromTheShore(context, "Shortlook", false, deep -> shapes(WATER.getFluid()).put(WATER, VoxelShapes.fullCube()));
    }

    private static final FluidState WATER = Fluids.WATER.getStill(false);

    private static void fromTheShore(TestContext context, String name, boolean far, java.util.function.Consumer<BlockPos> first) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 380);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        String[] seen = {null};
        boolean[] middle = {false};
        int[] rows = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player() != null, "Its body"))
                .createAndAdd(() -> {
                    int sea = NativeSeabedWaterGameTests.SEA;
                    FixtureGround.keep(context, o.add(-sea - 2, -4, -sea - 2), o.add(sea + 2, 10, sea + 2));
                    NativeSeabedWaterGameTests.sea(context, o, false, Blocks.DIRT.getDefaultState());
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() + 8, o.getZ() - sea - 0.5, 0, 20);
                    player.setVelocity(Vec3d.ZERO);
                    var of = shapes(WATER.getFluid());
                    VoxelShape was = of.get(WATER);
                    var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                    try {
                        first.accept(o.up(4)); // Two of the sea's four over it.
                        for (int i = 0; i < 400; i++) knowledge.scan(player);
                    } finally {
                        if (was == null) of.remove(WATER); else of.put(WATER, was);
                    }
                    var out = new java.util.TreeSet<Integer>();
                    for (BlockPos water : knowledge.all(WorldKnowledge.Kind.WATER)) out.add(water.getZ() - o.getZ() + sea + 1);
                    rows[0] = out.size();
                    middle[0] = NativeSeabedWaterGameTests.sawTheWaterOver(knowledge, o);
                    seen[0] = rows[0] + " rows of water seen: " + out;
                    KindredMod.LOGGER.info("WATERSHAPE {} {} rows of water seen, the farthest {} out; the middle {}", name, rows[0], out.isEmpty() ? 0 : out.last(), middle[0] ? "seen" : "not seen");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(far ? middle[0] && rows[0] >= 20 : !middle[0] && rows[0] >= 1 && rows[0] <= 9, seen[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    @SuppressWarnings("unchecked")
    private static Map<FluidState, VoxelShape> shapes(net.minecraft.fluid.Fluid fluid) {
        try {
            var field = FlowableFluid.class.getDeclaredField("shapeCache");
            field.setAccessible(true);
            return (Map<FluidState, VoxelShape>) field.get(fluid);
        } catch (ReflectiveOperationException gone) {
            throw new IllegalStateException("The game's kept shapes", gone);
        }
    }
}
