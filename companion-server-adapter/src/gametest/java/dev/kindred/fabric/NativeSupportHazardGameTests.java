package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player standing on soul sand (or a bottom slab) over lava stands on solid ground: it is not held
 * as if in lava, and walks on.
 *
 * Technical: F-25c6l5. e40 probe p11 (main f40904fc), 303 Sol stood on soul sand over lava at -37, 32, -12 in the Nether;
 * "feet soul_sand, floor lava": the hazard interrupt held for 41,614 ticks, 166 tasks cancelled, both fortress walks made
 * no headway, and the watchdog's rescues were cancelled too. STAGED from that: a sealed netherrack hall in the Nether
 * (x -12..12, z -4..4, y 1..5); at its west end a 5×5 patch (x -10..-6, z -2..2) of soul sand (or bottom slabs) at feet
 * level over lava, with a walkway of the same east to the netherrack floor (x -5..-3, z 0); the player on the patch's middle
 * (x -8, z 0), its kit for the Nether, the stronghold goal. Nether bricks in the east wall: the fortress it knows ahead
 * (STAGED). Watched: whether it is off its cell (more than 3 blocks from where it stood) within {@value #WATCH} ticks. That bound: a goal walk's planning (a tick or two), the 5
 * cells to the floor at soul sand's walking pace (about 1.7 blocks a second, 3 seconds, 60 ticks), the goal's decision
 * each tick, and ten times that for margin. Controls (the first tick's verdict of the hazard check only, both sides): its
 * feet in lava is a hazard; a full block over lava is none.
 */
public final class NativeSupportHazardGameTests implements FabricGameTest {
    private static final int WATCH = 600;

    /** Soul sand over lava: it walks off, not held as in lava. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "supportSoulSand", tickLimit = 1400)
    public void onSoulSandOverLavaItIsNotHeldAsInLava(TestContext context) {
        run(context, "Soulsander", Blocks.SOUL_SAND.getDefaultState(), 1.875);
    }

    /** A bottom slab over lava: as soul sand. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "supportSlab", tickLimit = 1400)
    public void onABottomSlabOverLavaItIsNotHeldAsInLava(TestContext context) {
        run(context, "Slabstander", Blocks.NETHER_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM), 1.5);
    }

    /** Control: its feet in lava is a hazard, before and after. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "supportInLava", tickLimit = 600)
    public void itsFeetInLavaIsAHazard(TestContext context) {
        control(context, "Lavawader", true);
    }

    /** Control: on a full block over lava there is no hazard, before and after. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "supportFullBlock", tickLimit = 600)
    public void aFullBlockOverLavaIsNoHazard(TestContext context) {
        control(context, "Fullstander", false);
    }

    private static void run(TestContext context, String name, BlockState patch, double standY) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1300);
        BlockPos[] hall = {null};
        double[] start = {0, 0};
        int[] ticks = {0}, off = {-1}, hazardTicks = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    hall[0] = hall(context, f, patch, standY);
                    start[0] = f.player().getX();
                    start[1] = f.player().getZ();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    if (player.isAlive() && PlayerRuntime.isHazardousSituation(player)) hazardTicks[0]++;
                    if (off[0] < 0 && player.isAlive() && player.getWorld().getRegistryKey() == World.NETHER && Math.hypot(player.getX() - start[0], player.getZ() - start[1]) > 3) off[0] = ticks[0];
                    context.assertTrue(ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    boolean alive = player.isAlive() && player.getWorld().getRegistryKey() == World.NETHER;
                    String done = "off the patch at tick " + off[0] + "; hazard read " + hazardTicks[0] + " of " + ticks[0] + " ticks; alive "
                            + alive + "; at " + player.getBlockPos().toShortString();
                    KindredMod.LOGGER.info("{} support hazard (F-25c6l5 fixture): {}", name, done);
                    context.assertTrue(off[0] >= 0, "Off the patch over lava within " + WATCH + " ticks: " + done);
                    forced(nether(context), hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void control(TestContext context, String name, boolean inLava) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 500);
        BlockPos[] hall = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // In lava: its feet's cell lava (the patch's middle cell lava, the player in it). Full block: netherrack over lava.
                    hall[0] = hall(context, f, inLava ? Blocks.LAVA.getDefaultState() : Blocks.NETHERRACK.getDefaultState(), inLava ? 1.0 : 2.0);
                })
                .createAndAdd(() -> {
                    boolean hazard = PlayerRuntime.isHazardousSituation(f.player());
                    KindredMod.LOGGER.info("{} support hazard (F-25c6l5 control): hazard {}", name, hazard);
                    context.assertTrue(hazard == inLava, (inLava ? "In lava, a hazard" : "On a full block over lava, no hazard") + ": " + hazard);
                    forced(nether(context), hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static ServerWorld nether(TestContext context) {
        return context.getWorld().getServer().getWorld(World.NETHER);
    }

    /**
     * The hall (STAGED): air at x -12..12, z -4..4, y 1..5 over a netherrack floor at y 0, sealed in netherrack to x ±14,
     * z ±6, y -2..7; lava at y 0 under a 5×5 patch (x -10..-6, z -2..2) and its walkway (x -5..-3, z 0), with lava at y -1
     * below; {@code patch} at y 1 over that lava (the walkway's cells too), the rest of y 1 air. The player at (x -8, z 0)
     * at {@code standY} above the hall's floor block, facing east, its kit for the Nether. Returns the hall's floor centre.
     */
    private static BlockPos hall(TestContext context, NativePaidSkillsGameTests.Fixture f, BlockState patch, double standY) {
        ServerWorld nether = nether(context);
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos c = new BlockPos(o.getX() / 8, 100, o.getZ() / 8);
        forced(nether, c, true);
        FixtureGround.keep(context, nether, c.add(-14, -2, -6), c.add(14, 7, 6));
        for (int x = -14; x <= 14; x++) for (int z = -6; z <= 6; z++) for (int y = -2; y <= 7; y++) {
            boolean inside = Math.abs(x) <= 12 && Math.abs(z) <= 4 && y >= 1 && y <= 5;
            nether.setBlockState(c.add(x, y, z), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
        }
        for (int x = -10; x <= -3; x++) for (int z = -2; z <= 2; z++) {
            boolean onPatch = x <= -6 || z == 0;
            if (!onPatch) continue;
            nether.setBlockState(c.add(x, -1, z), Blocks.LAVA.getDefaultState());
            nether.setBlockState(c.add(x, 0, z), Blocks.LAVA.getDefaultState());
            nether.setBlockState(c.add(x, 1, z), patch);
        }
        // The fortress it knows ahead (STAGED): nether bricks in the east wall.
        for (int z = -1; z <= 1; z++) for (int y = 1; y <= 3; y++) nether.setBlockState(c.add(13, y, z), Blocks.NETHER_BRICKS.getDefaultState());
        var player = f.player();
        player.getInventory().clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        player.setHealth(20);
        player.getHungerManager().setFoodLevel(20);
        player.teleport(nether, c.getX() - 8 + 0.5, c.getY() + standY, c.getZ() + 0.5, java.util.Set.of(), 270, 0);
        f.runtime.syncNativeDimensionAfterTransit(f.id);
        return c;
    }

    private static void forced(ServerWorld nether, BlockPos hall, boolean forced) {
        for (int x = (hall.getX() - 30) >> 4; x <= (hall.getX() + 30) >> 4; x++)
            for (int z = (hall.getZ() - 22) >> 4; z <= (hall.getZ() + 22) >> 4; z++) nether.setChunkForced(x, z, forced);
    }
}
