package dev.kindred.fabric;

import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.EmptyBlockView;

/**
 * In plain terms: from the shore a player sees a lake as far out as it should, whichever water the server happened to look at first (F-22c226).
 *
 * The game keeps one shape for still water for as long as the server runs, made from the first that a sight line met. STAGED: that shape is set
 * as a first look at deep water leaves it, a full block, or as a first look at a lake's surface does; the test puts back what it found, for the
 * shape outlives the test. The sea, the wall and the looks from it are {@link NativeSeabedWaterGameTests}' own.
 */
public final class NativeWaterShapeGameTests implements FabricGameTest {
    private static final FluidState WATER = Fluids.WATER.getStill(false), LAVA = Fluids.LAVA.getStill(false);
    private static final VoxelShape SURFACE = VoxelShapes.cuboid(0, 0, 0, 1, WATER.getHeight(), 1);

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "waterShapeDeep", tickLimit = 400)
    public void afterAFirstLookAtDeepWaterItSeesTheLakeAsFarFromTheShore(TestContext context) {
        seesTheLake(context, "Deeplook", VoxelShapes.fullCube());
    }

    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "waterShapeSurface", tickLimit = 400)
    public void afterAFirstLookAtALakesSurfaceItSeesItAsBefore(TestContext context) {
        seesTheLake(context, "Toplook", SURFACE);
    }

    /** Water and lava alike, by the game's own shapes: at their own height with the ordinary one, a full block with the other. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "waterShapeHeights")
    public void waterAndLavaStandToASightLineAsHighAsTheirShape(TestContext context) {
        for (FluidState fluid : new FluidState[] {WATER, LAVA}) {
            Runnable back = keep(fluid, SURFACE);
            float ordinary = WorldKnowledge.heightToSight(fluid, EmptyBlockView.INSTANCE, BlockPos.ORIGIN);
            keep(fluid, VoxelShapes.fullCube());
            float full = WorldKnowledge.heightToSight(fluid, EmptyBlockView.INSTANCE, BlockPos.ORIGIN);
            back.run();
            context.assertTrue(ordinary == fluid.getHeight(EmptyBlockView.INSTANCE, BlockPos.ORIGIN), fluid + " as before, to the last bit: " + ordinary);
            context.assertTrue(full == 1f, fluid + " a full block: " + full);
        }
        // Nobody having asked, it asks only of water with none over it: the shape it has the game keep is the surface's.
        BlockPos low = context.getAbsolutePos(new BlockPos(3, 3, 3));
        for (int y = 0; y <= 1; y++) context.getWorld().setBlockState(low.up(y), Blocks.WATER.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE);
        Runnable back = keep(WATER, null);
        float deep = WorldKnowledge.heightToSight(WATER, context.getWorld(), low);
        boolean asked = kept(WATER) != null;
        WorldKnowledge.heightToSight(WATER, context.getWorld(), low.up());
        VoxelShape after = kept(WATER);
        back.run();
        context.assertTrue(deep == 1f && !asked, "Deep water a full block, and nothing kept by asking of it: " + deep + ", kept " + asked);
        context.assertTrue(after != null && after.getMax(net.minecraft.util.math.Direction.Axis.Y) == WATER.getHeight(), "The surface's shape kept: " + after);
        context.assertTrue(WorldKnowledge.heightToSight(Fluids.EMPTY.getDefaultState(), EmptyBlockView.INSTANCE, BlockPos.ORIGIN) == 0f, "No fluid, no height");
        context.complete();
    }

    private static void seesTheLake(TestContext context, String name, VoxelShape kept) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 380);
        BlockPos o = context.getAbsolutePos(new BlockPos(40, 8, 40));
        String[] verdict = {null};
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
                    Runnable back = keep(WATER, kept);
                    FixtureGround.whenDone(context, back);
                    var knowledge = f.runtime.campaignForTest(f.id).knowledge();
                    for (int i = 0; i < 400; i++) knowledge.scan(player);
                    var rows = new java.util.TreeSet<Integer>();
                    for (BlockPos water : knowledge.all(WorldKnowledge.Kind.WATER)) rows.add(water.getZ() - o.getZ() + sea + 1);
                    back.run();
                    boolean over = NativeSeabedWaterGameTests.sawTheWaterOver(knowledge, o);
                    verdict[0] = (over ? "" : "The water over the lake's middle not seen, " + (sea + 1) + " out; ") + "rows seen " + rows;
                    KindredMod.LOGGER.info("WATERSHAPE {} {} rows of water seen, the farthest {} out; the middle {}", name, rows.size(), rows.isEmpty() ? 0 : rows.last(), over ? "seen" : "not seen");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(verdict[0].startsWith("rows seen"), verdict[0]))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Has the game keep {@code shape} for {@code fluid}, or none; what it gives back puts back what was kept before, or nothing. */
    private static Runnable keep(FluidState fluid, VoxelShape shape) {
        var shapes = shapes(fluid);
        VoxelShape before = shapes.get(fluid);
        if (shape == null) shapes.remove(fluid); else shapes.put(fluid, shape);
        return () -> { if (before == null) shapes.remove(fluid); else shapes.put(fluid, before); };
    }

    private static VoxelShape kept(FluidState fluid) { return shapes(fluid).get(fluid); }

    @SuppressWarnings("unchecked")
    private static Map<FluidState, VoxelShape> shapes(FluidState fluid) {
        try {
            var field = FlowableFluid.class.getDeclaredField("shapeCache");
            field.setAccessible(true);
            return (Map<FluidState, VoxelShape>) field.get(fluid.getFluid());
        } catch (ReflectiveOperationException gone) {
            throw new IllegalStateException("The game's kept shapes", gone);
        }
    }
}
