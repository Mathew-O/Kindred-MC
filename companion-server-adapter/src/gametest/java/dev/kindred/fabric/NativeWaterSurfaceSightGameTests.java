package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Sight;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Map;

/**
 * In plain terms: an AI player on the shore sees the water in front of it as far as a person would, whatever anyone on the server looked at
 * before.
 *
 * Technical: F-22c226. Minecraft keeps one shape for still water ({@code FlowableFluid.shapeCache}), made for the first block of it a sight
 * line meets: a full block if that one lies under more water, for as long as the server runs. {@link Sight#visible} aimed under the real
 * surface, 0.89 high, and the line met the cell before. STAGED: that memory of the game's emptied, and a first line cast under the water
 * or at its surface; then the look along a pool, its eyes 2.7 over the water, as from the shore of the sea in
 * {@code NativeSeabedWaterGameTests}. The game's memory is emptied again as each case ends, to be made anew by the next line.
 */
public final class NativeWaterSurfaceSightGameTests implements FabricGameTest {
    /** How long the pool is, and the cells along it looked at. */
    private static final int LONG = 26;
    private static final int[] AT = {2, 7, 9, 12, 16, 20};

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "waterSurfaceDeep", tickLimit = 100)
    public void theWaterIsSeenFarOutAfterAFirstLookUnderIt(TestContext context) {
        look(context, true);
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "waterSurfaceTop", tickLimit = 100)
    public void theWaterIsSeenFarOutAfterAFirstLookAtItsSurface(TestContext context) {
        look(context, false);
    }

    private static void look(TestContext context, boolean under) {
        var world = context.getWorld();
        BlockPos o = context.getAbsolutePos(new BlockPos(10, 2, 6));
        // A pool two deep and three wide, a stone wall across it past its middle's last cell looked at.
        for (int x = -3; x <= 3; x++) for (int z = -2; z <= LONG; z++) for (int y = 0; y <= 5; y++) {
            boolean pool = Math.abs(x) <= 1 && z >= 0 && z < LONG - 1;
            var state = y <= 2 ? (pool && y >= 1 ? Blocks.WATER : Blocks.STONE).getDefaultState() : Blocks.AIR.getDefaultState();
            if (z == 22 && y <= 5) state = Blocks.STONE.getDefaultState();
            world.setBlockState(o.add(x, y, z), state, net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        var shapes = shapes();
        FixtureGround.whenDone(context, shapes::clear);
        shapes.clear();
        // STAGED: the first still water a sight line meets, from eyes in the lower layer, or from over the pool.
        Vec3d from = Vec3d.ofCenter(o.add(0, under ? 1 : 5, 3)), to = Vec3d.ofCenter(o.add(0, under ? 1 : 2, 4));
        world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, net.minecraft.block.ShapeContext.absent()));
        BlockPos surface = o.add(0, 2, 5);
        double top = world.getFluidState(surface).getShape(world, surface).getMax(net.minecraft.util.math.Direction.Axis.Y);
        context.assertTrue(under ? top == 1 : top < 0.9, "Staged: the game's shape for still water, its top at " + top);
        var sight = new WorldKnowledge.WorldSight(world, null);
        double[] eye = {o.getX() + 0.5, o.getY() + 5.6, o.getZ() - 0.5};
        var unseen = new java.util.ArrayList<Integer>();
        for (int z : AT) if (!Sight.visible(sight, eye, cell(o.add(0, 2, z)))) unseen.add(z);
        context.assertTrue(unseen.isEmpty(), "The water's surface seen from the shore, not at " + unseen + " blocks out");
        context.assertTrue(!Sight.visible(sight, eye, cell(o.add(0, 2, 24))), "Not through the wall");
        context.assertTrue(!Sight.visible(sight, eye, cell(o.add(0, 1, 12))), "Not the water under the water");
        context.complete();
    }

    private static Cell cell(BlockPos at) {
        return new Cell(at.getX(), at.getY(), at.getZ());
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> shapes() {
        try {
            var field = FlowableFluid.class.getDeclaredField("shapeCache");
            field.setAccessible(true);
            return (Map<Object, Object>) field.get(Fluids.WATER);
        } catch (ReflectiveOperationException error) {
            throw new RuntimeException("The game's shapes of its fluids could not be read", error);
        }
    }
}
