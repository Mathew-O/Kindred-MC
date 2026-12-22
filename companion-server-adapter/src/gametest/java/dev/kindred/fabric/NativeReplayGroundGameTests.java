package dev.kindred.fabric;

import dev.kindred.core.EditPolicy;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: a scene replayed from a real run has ground under it. A player can dig down from its lowest layer, and
 * water in that layer stays where it was, as in the world the scene came from.
 *
 * Technical: F-27a10. STAGED: a small scene of its own ({@code kindred_gametest:replay-gap}, 7 × 4 × 7): a lowest layer
 * of dirt, and a water source in a dirt-walled cell of it. Vanilla places it one above its structure block, on a layer
 * its {@code clearArea} leaves as air. At the start each test calls {@link ReplayGameTests#groundUnder}, which is what
 * {@code play} calls for an Overworld scene. (a) the break action's guard, asked about the cell a survival player stands on
 * in the lowest layer with the underfoot leave and edits on, allows it; (b) after 200 ticks the gap layer under the
 * footprint holds no water, and the lowest layer's source is still a source. Nothing is given to any player.
 */
public final class NativeReplayGroundGameTests implements FabricGameTest {
    private static final String SCENE = "kindred_gametest:replay-gap";
    private static final int SIZE = 7;
    private static final BlockPos WATER = new BlockPos(4, 0, 4);

    @GameTest(templateName = SCENE, batchId = "replayGroundDig", tickLimit = 100)
    public void aDigDownFromAScenesLowestLayerHasALandingUnderIt(TestContext context) {
        var world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        context.assertTrue(world.getBlockState(corner.add(2, 0, 2)).isOf(Blocks.DIRT), "Staged: the lowest layer is dirt");
        ReplayGameTests.groundUnder(world, corner, SIZE, SIZE, "the replay-gap fixture");
        // Standing on the lowest layer's cell (2, 0, 2): its feet one above it.
        var player = MockPlayers.survival(context, "Digger", BlockPos.ORIGIN.up().add(2, 1, 2));
        BlockPos stoodOn = corner.add(2, 0, 2);
        String denial = RoamingEdits.breakDenial(player, stoodOn, new EditPolicy.ServerPolicy(true, true, false, false), false, true, false);
        context.assertTrue(denial == null, "A dig-down from the lowest layer, underfoot: " + (denial == null ? "allowed" : "refused (" + denial + ")")
                + "; under it " + world.getBlockState(stoodOn.down()));
        context.complete();
    }

    @GameTest(templateName = SCENE, batchId = "replayGroundWater", tickLimit = 400)
    public void waterInAScenesLowestLayerStaysPut(TestContext context) {
        var world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN.up()).toImmutable();
        context.assertTrue(world.getFluidState(corner.add(WATER)).isIn(FluidTags.WATER), "Staged: the lowest layer holds water");
        ReplayGameTests.groundUnder(world, corner, SIZE, SIZE, "the replay-gap fixture");
        long start = world.getTime();
        context.waitAndRun(200, () -> {
            int wet = 0;
            for (int dx = 0; dx < SIZE; dx++)
                for (int dz = 0; dz < SIZE; dz++)
                    if (world.getFluidState(corner.add(dx, -1, dz)).isIn(FluidTags.WATER)) wet++;
            var source = world.getFluidState(corner.add(WATER));
            context.assertTrue(wet == 0, "After " + (world.getTime() - start) + " ticks, the gap layer under the scene holds water in " + wet + " cells");
            context.assertTrue(source.isOf(Fluids.WATER) && source.isStill(), "The lowest layer's water source still a source: " + source);
            context.complete();
        });
    }
}
