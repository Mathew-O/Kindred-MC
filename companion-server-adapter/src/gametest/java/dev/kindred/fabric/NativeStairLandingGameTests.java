package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * In plain terms: an AI player climbing a step up out of a low place does not put its step down right beside a falling
 * sheet of lava, when another way up lands clear of it.
 *
 * Technical: F-25c6l4b, slice (b) of F-25c6l4. e40c8 707 Sol, in the Nether, below the lava sea's floor on its own
 * pillar at 58, 39, 26: `StrongholdLeg`'s climb ("Climb above the lava sea", any cell at or above the floor) took "stairs
 * up 1" east onto 59, 40, 26, beside two columns of falling lava at x 60 and 61 (the death replay on
 * `claude/e40c8-707-sol-replay-1219`). Its hazard fired there at once, alight, and it died in the fall within the second.
 * The core planner's stair edge asks only that the landing be clear for the body, not what is beside it; the pillar
 * straight up (cost 7 against the stair's 6.5) lands clear of the lava.
 *
 * STAGED (the replay's cells round the stand, read offline to stage this, placed by the fixture): the stand on a pillar
 * block of cobbled deepslate with basalt east of it under the step's cell, basalt walls south, air north and west; falling
 * lava at one and two east of the step at the step's height, the head's and above, and north of them; soul soil from
 * three east, rising east. The route planned as
 * the climb plans it: toward twelve east and nine up, any cell at or above one up a goal, 41 blocks held, everything
 * diggable. Passes if a way up is found and no stair step of it lands in a cell with lava beside it at the feet or the
 * head, or pouring in from above.
 */
public final class NativeStairLandingGameTests implements FabricGameTest {
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "stairLanding")
    public void aClimbsStepDoesNotLandBesideALavafallWhenAPillarLandsClear(TestContext context) {
        var world = context.getWorld();
        BlockPos o = context.getAbsolutePos(new BlockPos(8, 10, 8));
        stage(context, o);
        var allowance = new NativeRoutePlanner.Allowance(pos -> true, pos -> true, 41);
        BlockPos up = o.offset(Direction.EAST, 12).withY(o.getY() + 9);
        var route = new NativeRoutePlanner(new NativeNavigator(world), allowance).find(o, up, pos -> pos.getY() >= o.getY() + 1, 2500, 48);
        var shown = new StringBuilder();
        for (var step : route.steps()) shown.append(' ').append(step.kind()).append(' ').append(step.to().subtract(o).toShortString()).append(';');
        KindredMod.LOGGER.info("Stair landing: route from the stand ({}, {} positions):{}", route.complete() ? "complete" : "partial", route.expanded(), shown);
        context.assertTrue(route.complete() && !route.steps().isEmpty(), "A way up from the stand: " + shown);
        for (var step : route.steps()) {
            if (step.kind() != NativeRoutePlanner.Kind.STAIR) continue;
            BlockPos lava = besideLava(world, step.to());
            context.assertTrue(lava == null, "A stair step lands at " + step.to().subtract(o).toShortString() + " beside lava at "
                    + (lava == null ? "" : lava.subtract(o).toShortString()) + ":" + shown);
        }
        FixtureGround.restore(context);
        context.complete();
    }

    /** A cell with lava beside {@code feet} or its head, or over its head, or null. */
    private static BlockPos besideLava(net.minecraft.world.World world, BlockPos feet) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            for (BlockPos cell : new BlockPos[]{feet.offset(side), feet.up().offset(side)}) {
                if (world.getFluidState(cell).isIn(FluidTags.LAVA)) return cell;
            }
        }
        return world.getFluidState(feet.up(2)).isIn(FluidTags.LAVA) ? feet.up(2) : null;
    }

    /**
     * Round {@code o}, the stand's feet (707's 58, 39, 26), relative to it: x east, z south. From the replay: y -1 the
     * pillar block (0) and basalt from 1 to 4 east, in rows 0 to 4 south; y 0 and 1 basalt from 0 to 2 east in the row
     * south of the stand's; falling lava at (2, 0..8, 0) and (3, 1..8, 0), and north of them at (2, -1, -1) and
     * (3, -1..8, -1), flowing lava at (2, 0, -1); soul soil from 3 east at y 0, from 4 east at y 1 and from 5 east at y 2.
     */
    private static void stage(TestContext context, BlockPos o) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-6, -4, -6), o.add(16, 12, 6));
        for (BlockPos cell : BlockPos.iterate(o.add(-6, -3, -6), o.add(16, 12, 6))) world.setBlockState(cell, Blocks.AIR.getDefaultState());
        BlockState basalt = Blocks.BASALT.getDefaultState(), soil = Blocks.SOUL_SOIL.getDefaultState();
        // Far below, a floor, so nothing is open to the void: the replay's lava sea is further down still.
        for (BlockPos cell : BlockPos.iterate(o.add(-6, -4, -6), o.add(16, -4, 6))) world.setBlockState(cell, Blocks.NETHERRACK.getDefaultState());
        // The pillar under the stand.
        for (int y = -3; y <= -1; y++) world.setBlockState(o.add(0, y, 0), Blocks.COBBLED_DEEPSLATE.getDefaultState());
        // Basalt east of the pillar at the stand's floor, and south of it, with walls south of the stand.
        for (int x = 1; x <= 4; x++) for (int z = 0; z <= 4; z++) world.setBlockState(o.add(x, -1, z), basalt);
        for (int z = 1; z <= 4; z++) world.setBlockState(o.add(0, -1, z), basalt);
        for (int x = 0; x <= 2; x++) for (int y = 0; y <= 1; y++) world.setBlockState(o.add(x, y, 1), basalt);
        // The mound east: soul soil from 3 east at the stand's height and from 4 east above it, south to 4.
        for (int x = 3; x <= 12; x++) for (int z = -1; z <= 4; z++) {
            if (z >= 0 || x >= 4) world.setBlockState(o.add(x, 0, z), soil);
            if (x >= 4) world.setBlockState(o.add(x, 1, z), soil);
            if (x >= 5) world.setBlockState(o.add(x, 2, z), soil);
        }
        // The falls: sources roofed in stone at the top, falling lava down to the basalt and soil.
        for (BlockPos cell : BlockPos.iterate(o.add(1, 10, -2), o.add(4, 11, 1))) world.setBlockState(cell, Blocks.STONE.getDefaultState());
        var falling = Blocks.LAVA.getDefaultState().with(FluidBlock.LEVEL, 8);
        world.setBlockState(o.add(2, 9, 0), Blocks.LAVA.getDefaultState());
        world.setBlockState(o.add(3, 9, 0), Blocks.LAVA.getDefaultState());
        world.setBlockState(o.add(3, 9, -1), Blocks.LAVA.getDefaultState());
        for (int y = 0; y <= 8; y++) world.setBlockState(o.add(2, y, 0), falling);
        for (int y = 1; y <= 8; y++) world.setBlockState(o.add(3, y, 0), falling);
        for (int y = -1; y <= 8; y++) world.setBlockState(o.add(3, y, -1), falling);
        world.setBlockState(o.add(2, -1, -1), falling);
        world.setBlockState(o.add(2, 0, -1), Blocks.LAVA.getDefaultState().with(FluidBlock.LEVEL, 2));
    }
}
