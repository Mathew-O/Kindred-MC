package dev.kindred.fabric;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;

/**
 * In plain terms: the game keeps water and lava at the height they really have, so that players see across them (F-22c226).
 *
 * The game keeps one shape for each state of a fluid while it runs, made from the first that is asked about; the mod asks at its start. That a player
 * then sees a lake from its shore is {@link NativeSeabedWaterGameTests}' own staging, in company with classes that look at deep water first.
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
