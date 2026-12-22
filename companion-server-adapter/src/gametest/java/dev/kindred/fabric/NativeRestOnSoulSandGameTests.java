package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * F-25c6z, STAGED: e40c11 (97a9e8f), seed 303, Sol, tick 138487. Hurt to 6.0 and burning, it rested to heal ("heal
 * before going on", a {@code native_wait} where it stood) on soul sand over lava at -38, 31, -12; at 06:28:03 a hazard spell
 * read "feet soul_sand, floor lava" there and cancelled the rest; {@code native_lava_escape} ran, and it was "alight out of
 * the lava … 0.24 health" and died. Its retreat cells then: north, east, northeast, northwest and southeast "floor lava
 * not a full top"; south, west and southwest "no room (soul_sand, air above)".
 *
 * <p>Staged from that: a sealed netherrack hall in the Nether; a bank of soul sand over lava (x -10..-7, z 0..3) with a lava
 * pool one block lower to its north and east (air over lava: x -10..-4, z -3..-1, and x -6..-4, z 0..3), the rest of the
 * hall's floor netherrack. The player on the bank at (x -7, z 0), its retreat cells as Sol's, at 6 health, on fire for 100
 * ticks (five of health at most: it lives unless it goes into the lava), hunger 19, its kit for the Nether, the stronghold
 * goal (so it rests to heal of its own choice). Passes if it is alive in the Nether, never in lava, after {@value #WATCH}
 * ticks.
 */
public final class NativeRestOnSoulSandGameTests implements FabricGameTest {
    private static final int WATCH = 600;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "restOnSoulSand", tickLimit = 1400)
    public void hurtAndBurningOnSoulSandOverLavaItRestsAndLives(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1300);
        BlockPos[] hall = {null};
        int[] ticks = {0}, hazardTicks = {0}, lavaAt = {-1};
        boolean[] rested = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Restsander"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    hall[0] = hall(context, f);
                    var player = f.player();
                    player.setHealth(6);
                    player.getHungerManager().setFoodLevel(19);
                    player.getHungerManager().setSaturationLevel(0);
                    player.setFireTicks(100);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    ticks[0]++;
                    if (player.isAlive() && PlayerRuntime.isHazardousSituation(player)) hazardTicks[0]++;
                    if (lavaAt[0] < 0 && player.isInLava()) lavaAt[0] = ticks[0];
                    rested[0] |= f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress().contains("heal before going on");
                    context.assertTrue(ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    boolean alive = player.isAlive() && player.getWorld().getRegistryKey() == World.NETHER;
                    String done = "alive " + alive + ", health " + player.getHealth() + "; in lava at tick " + lavaAt[0] + "; hazard read "
                            + hazardTicks[0] + " of " + ticks[0] + " ticks; rested " + rested[0] + "; at " + player.getBlockPos().toShortString();
                    KindredMod.LOGGER.info("Restsander rest on soul sand (F-25c6z fixture): {}", done);
                    context.assertTrue(alive && lavaAt[0] < 0, "Alive in the Nether and never in lava after " + WATCH + " ticks: " + done);
                    forced(nether(context), hall[0], false);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static ServerWorld nether(TestContext context) {
        return context.getWorld().getServer().getWorld(World.NETHER);
    }

    /** The hall (STAGED) as the class says; the player on the bank at (x -7, z 0), facing east. Returns the floor centre. */
    private static BlockPos hall(TestContext context, NativePaidSkillsGameTests.Fixture f) {
        ServerWorld nether = nether(context);
        BlockPos o = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos c = new BlockPos(o.getX() / 8, 100, o.getZ() / 8);
        forced(nether, c, true);
        FixtureGround.keep(context, nether, c.add(-14, -2, -6), c.add(14, 7, 6));
        for (int x = -14; x <= 14; x++) for (int z = -6; z <= 6; z++) for (int y = -2; y <= 7; y++) {
            boolean inside = Math.abs(x) <= 12 && Math.abs(z) <= 4 && y >= 1 && y <= 5;
            nether.setBlockState(c.add(x, y, z), inside ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState());
        }
        for (int x = -10; x <= -4; x++) for (int z = -3; z <= 3; z++) {
            boolean bank = x <= -7 && z >= 0;
            boolean pool = !bank && (z <= -1 || x >= -6);
            if (!bank && !pool) continue;
            nether.setBlockState(c.add(x, -1, z), Blocks.LAVA.getDefaultState());
            nether.setBlockState(c.add(x, 0, z), Blocks.LAVA.getDefaultState());
            if (bank) nether.setBlockState(c.add(x, 1, z), Blocks.SOUL_SAND.getDefaultState());
        }
        var player = f.player();
        player.getInventory().clear();
        NativeStrongholdGameTests.stockedForTheNether(player);
        player.teleport(nether, c.getX() - 7 + 0.5, c.getY() + 1.875, c.getZ() + 0.5, java.util.Set.of(), 270, 0);
        f.runtime.syncNativeDimensionAfterTransit(f.id);
        return c;
    }

    private static void forced(ServerWorld nether, BlockPos hall, boolean forced) {
        for (int x = (hall.getX() - 30) >> 4; x <= (hall.getX() + 30) >> 4; x++)
            for (int z = (hall.getZ() - 22) >> 4; z <= (hall.getZ() + 22) >> 4; z++) nether.setChunkForced(x, z, forced);
    }
}
