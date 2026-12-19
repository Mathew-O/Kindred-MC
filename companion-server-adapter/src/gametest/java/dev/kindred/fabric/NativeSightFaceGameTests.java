package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Sight;
import dev.kindred.core.route.SightWorld;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: what an AI player sees as it looks round is unchanged by M-06k10, which reads each block beside a
 * candidate once instead of up to four times. Technical: on a fixed staging of real blocks (air, stone, glass, water
 * still and flowing, lava, waterlogged slabs and stairs, kelp, seagrass, leaves, cobweb, obsidian under water, a chest),
 * the adapter's one-read {@code face} answers as its own four questions do for every cell, and {@link Sight#exposed}
 * through it decides as it does through the interface's default, which asks the four, for every cell and every kind.
 */
public final class NativeSightFaceGameTests implements FabricGameTest {
    private static final int SIZE = 8;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "sightFace")
    public void readingEachSideOnceTheSightSweepSeesExactlyAsBefore(TestContext context) {
        var world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(0, 0, 0));
        FixtureGround.keep(context, origin, origin.add(SIZE - 1, SIZE - 1, SIZE - 1));
        BlockState[] palette = {
                Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState(), Blocks.GLASS.getDefaultState(),
                Blocks.WATER.getDefaultState(), Blocks.WATER.getDefaultState().with(Properties.LEVEL_15, 3), Blocks.LAVA.getDefaultState(),
                Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.WATERLOGGED, true),
                Blocks.STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP),
                Blocks.OAK_STAIRS.getDefaultState().with(StairsBlock.WATERLOGGED, true), Blocks.KELP_PLANT.getDefaultState(),
                Blocks.SEAGRASS.getDefaultState(), Blocks.OAK_LEAVES.getDefaultState(), Blocks.COBWEB.getDefaultState(),
                Blocks.OBSIDIAN.getDefaultState(), Blocks.CHEST.getDefaultState(), Blocks.IRON_ORE.getDefaultState(),
                Blocks.OAK_LOG.getDefaultState(), Blocks.CAVE_AIR.getDefaultState(), Blocks.COAL_ORE.getDefaultState(), Blocks.GRAVEL.getDefaultState()};
        // A fixed pattern: every block of the palette beside every other, under and over water and air.
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < SIZE; y++) for (int z = 0; z < SIZE; z++) {
            int i = Math.floorMod(x * 7 + y * 13 + z * 5 + (x * y * z), palette.length);
            world.setBlockState(origin.add(x, y, z), palette[i], net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        var sight = new WorldKnowledge.WorldSight(world, null);
        SightWorld asked = new FourQuestions(sight);
        int cells = 0, shown = 0;
        for (int x = 0; x < SIZE; x++) for (int y = 0; y < SIZE; y++) for (int z = 0; z < SIZE; z++) {
            BlockPos at = origin.add(x, y, z);
            int one = sight.face(at.getX(), at.getY(), at.getZ()), four = asked.face(at.getX(), at.getY(), at.getZ());
            context.assertTrue(one == four, "The one read's face " + one + " is the four questions' " + four + " at " + at.toShortString()
                    + " (" + world.getBlockState(at) + ")");
            if (x == 0 || y == 0 || z == 0 || x == SIZE - 1 || y == SIZE - 1 || z == SIZE - 1) continue;
            for (Sight.Kind kind : Sight.Kind.values()) {
                Cell cell = new Cell(at.getX(), at.getY(), at.getZ());
                boolean before = Sight.exposed(asked, cell, kind), now = Sight.exposed(sight, cell, kind);
                context.assertTrue(before == now, "exposed " + now + " against " + before + " for " + kind + " at " + at.toShortString());
                cells++;
                if (now) shown++;
            }
        }
        context.assertTrue(shown > 0 && shown < cells, "Both answers met: " + shown + " shown of " + cells);
        KindredMod.LOGGER.info("Sight face fixture: {} cell-kinds compared, {} shown, all as before", cells, shown);
        FixtureGround.restore(context);
        context.complete();
    }

    /** The adapter's world with every question but {@code face} passed through, so that {@code face} is the default. */
    private record FourQuestions(SightWorld w) implements SightWorld {
        @Override public boolean inLoadedChunk(int x, int y, int z) { return w.inLoadedChunk(x, y, z); }
        @Override public boolean columnLoaded(int cx, int cz) { return w.columnLoaded(cx, cz); }
        @Override public boolean sectionLoaded(int sx, int sy, int sz) { return w.sectionLoaded(sx, sy, sz); }
        @Override public boolean sectionOfInterest(int sx, int sy, int sz) { return w.sectionOfInterest(sx, sy, sz); }
        @Override public Sight.Kind kind(int x, int y, int z) { return w.kind(x, y, z); }
        @Override public boolean air(int x, int y, int z) { return w.air(x, y, z); }
        @Override public boolean fluidEmpty(int x, int y, int z) { return w.fluidEmpty(x, y, z); }
        @Override public boolean water(int x, int y, int z) { return w.water(x, y, z); }
        @Override public boolean opaqueFullCube(int x, int y, int z) { return w.opaqueFullCube(x, y, z); }
        @Override public boolean log(int x, int y, int z) { return w.log(x, y, z); }
        @Override public boolean leaves(int x, int y, int z) { return w.leaves(x, y, z); }
        @Override public boolean collisionEmpty(int x, int y, int z) { return w.collisionEmpty(x, y, z); }
        @Override public boolean built(int x, int y, int z) { return w.built(x, y, z); }
        @Override public int seaLevel() { return w.seaLevel(); }
        @Override public int skyLight(int x, int y, int z) { return w.skyLight(x, y, z); }
        @Override public int motionTop(int x, int z) { return w.motionTop(x, z); }
        @Override public float fluidHeight(int x, int y, int z) { return w.fluidHeight(x, y, z); }
        @Override public Cell ray(double ax, double ay, double az, double bx, double by, double bz, boolean fluids) { return w.ray(ax, ay, az, bx, by, bz, fluids); }
    }
}
