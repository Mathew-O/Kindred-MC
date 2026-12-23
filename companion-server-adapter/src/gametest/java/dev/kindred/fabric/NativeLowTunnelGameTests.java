package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;

/**
 * A flooded tunnel two high out of a pool, just under its surface, and a long dry way round (F-25c4eo; the lead's reading of f498a786). Every
 * scene here is STAGED: solid stone, the pool, the tunnel along x, and nine lanes back and forth for the dry way, so long that the
 * route takes the tunnel first; the walk alone, with no goal to stop it for its breath.
 */
public final class NativeLowTunnelGameTests implements FabricGameTest {
    private static final int LANES = 9;

    /** Thirty blocks, further than one breath: never in it, and there by the dry way. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lowTunnelLong", tickLimit = 4400)
    public void aFloodedTunnelFurtherThanItsBreathItGoesRound(TestContext context) {
        run(context, "Rounder", 30, false, false);
    }

    /** Eight blocks, well within a breath: swum through. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lowTunnelShort", tickLimit = 1200)
    public void aFloodedTunnelWithinItsBreathItSwimsThrough(TestContext context) {
        run(context, "Througher", 8, true, false);
    }

    /** The thirty blocks again, begun sunk to the pool's bottom beside the mouth: its way in is level, not down. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "lowTunnelLevel", tickLimit = 4400)
    public void atTheLevelOfAFloodedTunnelFurtherThanItsBreathItGoesRound(TestContext context) {
        run(context, "Sunken", 30, false, true);
    }

    private static void run(TestContext context, String name, int length, boolean through, boolean sunk) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 4300);
        BlockPos o = context.getAbsolutePos(new BlockPos(20, 12, 20));
        BlockPos goal = o.add(length + 6, 1, 0);
        int[] n = {0, 0, 300};
        StringBuilder seen = new StringBuilder();
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, o.add(-8, -4, -3), o.add(length + 10, 5, 2 * LANES + 5));
                    build(context.getWorld(), o, length);
                    var player = f.player();
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    player.refreshPositionAndAngles(o.getX() + (sunk ? 0.5 : -4.5), o.getY() + (sunk ? -1 : 1), o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && !player.isDead(), "Drowned or gone after " + n[0] + " ticks: " + seen);
                    // Asked for again when a walk has had its time: the dry way is longer than one takes.
                    String doing = String.valueOf(f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id));
                    if (n[0] % 20 == 0 && !doing.contains("native_goto") && !player.getBlockPos().isWithinDistance(goal, 1.5)) {
                        f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(goal.getX()), "y", String.valueOf(goal.getY()),
                                "z", String.valueOf(goal.getZ()), "range", "1", "nodes", "8000", "sprint", "true"));
                    }
                    BlockPos at = player.getBlockPos().subtract(o);
                    if (n[0]++ % 40 == 0) seen.append(n[0]).append(": ").append(at.toShortString()).append(" air ").append(player.getAir()).append("; ");
                    if (at.getZ() == 0 && at.getX() >= 2 && at.getX() < length && at.getY() <= 0) n[1]++;
                    n[2] = Math.min(n[2], player.getAir());
                    context.assertTrue(through || n[1] == 0, "In the tunnel at " + at.toShortString() + ", " + player.getAir() + " air: " + seen);
                    context.assertTrue(player.getHealth() >= 20, "Hurt: " + seen);
                    context.assertTrue(n[0] <= (through ? 600 : 3600), "Not there: " + seen);
                    context.assertTrue(player.getBlockPos().isWithinDistance(goal, 2), "On its way");
                    context.assertTrue(!through || n[1] > 0, "There, but not by the tunnel: " + seen);
                })
                .createAndAdd(() -> {
                    KindredMod.LOGGER.info("TUNNEL {}: there after {} ticks, {} in the tunnel, least air {}", name, n[0], n[1], n[2]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void build(ServerWorld world, BlockPos o, int length) {
        for (BlockPos at : BlockPos.iterate(o.add(-8, -4, -3), o.add(length + 10, 5, 2 * LANES + 5))) world.setBlockState(at, Blocks.STONE.getDefaultState());
        // The pool and the one at the far end, two deep and open over them, the tunnel between them, its lintel a block over the water.
        for (int x = -3; x <= length + 3; x++) {
            boolean open = x <= 0 || x > length;
            for (int y = -1; y <= 0; y++) world.setBlockState(o.add(x, y, 0), Blocks.WATER.getDefaultState());
            if (open) dry(world, o.add(x, 1, 0));
        }
        for (int x = -5; x <= -4; x++) dry(world, o.add(x, 1, 0));
        for (int x = length + 4; x <= length + 7; x++) dry(world, o.add(x, 1, 0));
        // The dry way: from the near bank, the lanes back and forth, and along the far side to the far bank.
        int west = -5, east = length + 5;
        for (int z = 0; z <= 4; z++) dry(world, o.add(west, 1, z));
        for (int lane = 0; lane < LANES; lane++) {
            int z = 4 + 2 * lane;
            for (int x = west; x <= east; x++) dry(world, o.add(x, 1, z));
            if (lane < LANES - 1) dry(world, o.add(lane % 2 == 0 ? east : west, 1, z + 1));
        }
        int last = 4 + 2 * (LANES - 1);
        dry(world, o.add(east + 1, 1, last));
        for (int z = 0; z <= last; z++) dry(world, o.add(east + 2, 1, z));
    }

    private static void dry(ServerWorld world, BlockPos at) {
        for (int y = 0; y <= 2; y++) world.setBlockState(at.up(y), Blocks.AIR.getDefaultState());
    }
}
