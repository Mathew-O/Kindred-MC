package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a player that once turned back from a long swim, and has since begun again far away, does not look for that
 * place across the whole land between.
 *
 * Technical: F-25c4eo1, found by REFACTOR. STAGED: a strip of stone high over the plot, nothing about it, the player on it with a
 * way under water it turned back from in its memory ({@code NativePlayerBody.turnedBack}); then one walk of four blocks. On main the
 * walk's first tick cast a sight line to that place from wherever the player was, and loaded or made every chunk on its way.
 */
public final class NativeFarLookGameTests implements FabricGameTest {
    private static final int OVER = 60, WATCH = 200;

    /** That place 1,200 blocks off, as after a death. No chunk on the way there is loaded for a look, and the place is forgotten. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "farLook", tickLimit = 700)
    public void farFromAWayItTurnedBackFromItsWalkLoadsNoChunkTowardIt(TestContext context) {
        run(context, "Faraway", 1_200, false);
    }

    /** The guard: that place 40 blocks off in plain sight. Seen, so free again, as F-25c4eo has it. */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "farLookNear", tickLimit = 700)
    public void nearAWayItTurnedBackFromItStillSeesItsEnd(TestContext context) {
        run(context, "Nearby", 40, true);
    }

    /** Each chunk loaded or made since the server began: one looked through is let go again within ticks. */
    private static final java.util.concurrent.ConcurrentLinkedQueue<Long> LOADED = new java.util.concurrent.ConcurrentLinkedQueue<>();

    static {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            if (world.getRegistryKey() == net.minecraft.world.World.OVERWORLD) LOADED.add(chunk.getPos().toLong());
        });
    }

    private static void run(TestContext context, String name, int off, boolean seen) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos from = context.getAbsolutePos(new BlockPos(4, OVER, 4)), to = from.east(4), air = from.east(off);
        List<Integer> dark = new ArrayList<>();
        int[] tick = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, from.add(-1, -1, -1), to.add(1, -1, 1));
                    for (BlockPos at : BlockPos.iterate(from.add(-1, -1, -1), to.add(1, -1, 1))) context.getWorld().setBlockState(at, Blocks.STONE.getDefaultState());
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    player.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockY() == from.getY(), "On the strip"))
                .createAndAdd(() -> {
                    var body = f.runtime.nativeBodyForTest(f.id);
                    body.turnedBack(air, f.player().getBlockPos());
                    body.swumUnder(0); // It is not turning.
                    for (int x = 256; x < off; x += 16) if (!context.getWorld().getChunkManager().isChunkLoaded(from.getX() + x >> 4, from.getZ() >> 4)) dark.add(from.getX() + x >> 4);
                    context.assertTrue(seen || dark.size() > 20, "Land not loaded between: " + dark.size() + " chunks");
                    LOADED.clear();
                    f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(to.getX()), "y", String.valueOf(to.getY()),
                            "z", String.valueOf(to.getZ()), "range", "0.5", "partial", "false"));
                })
                .createAndAdd(() -> {
                    String state = f.runtime.nativeTaskForTest(f.id)[1];
                    context.assertTrue(++tick[0] > 5 && (state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(state)) || tick[0] > WATCH, "Walking: " + state);
                })
                .createAndAdd(() -> {
                    long lit = dark.stream().filter(x -> LOADED.contains(net.minecraft.util.math.ChunkPos.toLong(x, from.getZ() >> 4))).count();
                    var body = f.runtime.nativeBodyForTest(f.id);
                    KindredMod.LOGGER.info("FARLOOK {}: {} of {} chunks toward it loaded, the place {}, seen {}, at {} after {} ticks", name, lit, dark.size(),
                            body.tooLongTo(), body.sawItsEnd(air), f.player().getBlockPos().subtract(from).toShortString(), tick[0]);
                    context.assertTrue(f.player().getBlockPos().isWithinDistance(to, 1.5), "Walked: " + f.player().getBlockPos().subtract(from).toShortString());
                    context.assertTrue(lit == 0, "Chunks loaded for a look: " + lit + " of " + dark.size());
                    context.assertTrue(body.tooLongTo() == null && body.sawItsEnd(air) == seen, "The place: kept " + body.tooLongTo() + ", seen " + body.sawItsEnd(air));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }
}
