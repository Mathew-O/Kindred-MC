package dev.kindred.fabric;

import dev.kindred.fabric.audit.ChunkUnloadsAccess;
import dev.kindred.fabric.audit.ChunkUpdatesAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * F-22c158: a chunk let go and asked for again leaves no unload task behind that runs without end. In 1.21.1 that task puts
 * itself back for as long as the chunk is in use, and a stopping server, whose unload pass has no time limit, never ends.
 */
public final class NativeStaleUnloadGameTests implements FabricGameTest {
    private static final ChunkTicketType<ChunkPos> ASKED = ChunkTicketType.create("kindred_stale_unload_test", Comparator.comparingLong(ChunkPos::toLong), 1400);
    /** How far off its chunk is, in chunks: past any test's plot. */
    private static final int OFF = 100_000;
    /** The unload pass's time, in looks at the clock: far more than the tasks that can wait, so only one without end uses it up. */
    private static final int LOOKS = 200_000;
    private static final Set<ChunkPos> UNLOADED = ConcurrentHashMap.newKeySet();
    static {
        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> UNLOADED.add(chunk.getPos()));
    }

    /**
     * A loaded chunk let go, so that its unload task waits, then asked for again, in use by a chunk loader, and its ticket
     * gone, as a stop takes them all: the unload pass, given time as at a stop, comes to its end with time left. That part is
     * one tick, through the game's own steps; without the fix the pass uses all its time, every time. Then the chunk is asked
     * for again: it was never unloaded; what is changed in it is kept as it is let go, unloads, and is read back.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "staleUnload", tickLimit = 1200)
    public void aChunkAskedForAgainLeavesNoUnloadTaskWithoutEnd(TestContext context) {
        ServerWorld world = context.getWorld();
        var chunks = world.getChunkManager();
        var pos = new ChunkPos(context.getAbsolutePos(BlockPos.ORIGIN).add(OFF * 16, 0, 0));
        var spot = new BlockPos(pos.getStartX() + 5, 100, pos.getStartZ() + 5);
        WorldChunk[] first = {null};
        // The one tick's verdict: a step that fails is tried again each tick, and this one is staged once.
        String[] wrong = {null};
        boolean[] staged = {false};
        chunks.addTicket(ASKED, pos, 1, pos);
        context.createTimedTaskRunner()
                .createAndAdd(() -> {
                    first[0] = chunks.getWorldChunk(pos.x, pos.z);
                    context.assertTrue(first[0] != null, "The chunk loaded");
                    var holder = ((ChunkUnloadsAccess) chunks.chunkLoadingManager).kindred$currentChunkHolders().get(pos.toLong());
                    context.assertTrue(holder != null && holder.isSavable(), "The chunk done loading, nothing at work on it");
                })
                .createAndAdd(() -> {
                    if (!staged[0]) {
                        staged[0] = true;
                        try {
                            askedForAgain(context, world, pos);
                        } catch (net.minecraft.test.GameTestException failed) {
                            wrong[0] = failed.getMessage();
                        }
                    }
                    context.assertTrue(wrong[0] == null, String.valueOf(wrong[0]));
                })
                .createAndAdd(() -> {
                    var still = chunks.getWorldChunk(pos.x, pos.z);
                    context.assertTrue(still != null, "The chunk back in use");
                    context.assertTrue(still == first[0] && !UNLOADED.contains(pos), "The same chunk, never unloaded");
                    world.setBlockState(spot, Blocks.GOLD_BLOCK.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
                    chunks.removeTicket(ASKED, pos, 1, pos);
                })
                .createAndAdd(() -> context.assertTrue(UNLOADED.contains(pos), "Let go again, the chunk unloads"))
                .createAndAdd(() -> chunks.addTicket(ASKED, pos, 1, pos))
                .createAndAdd(() -> {
                    var again = chunks.getWorldChunk(pos.x, pos.z);
                    context.assertTrue(again != null && again != first[0], "The chunk read back from the disk");
                    context.assertTrue(world.getBlockState(spot).isOf(Blocks.GOLD_BLOCK), "As it was left: " + world.getBlockState(spot));
                    chunks.removeTicket(ASKED, pos, 1, pos);
                })
                .completeIfSuccessful();
    }

    private static void askedForAgain(TestContext context, ServerWorld world, ChunkPos pos) {
        var chunks = world.getChunkManager();
        var manager = chunks.chunkLoadingManager;
        var unloads = (ChunkUnloadsAccess) manager;
        var holder = unloads.kindred$currentChunkHolders().get(pos.toLong());
        // Let go: the pass, with time only until the chunk waits to unload, leaves its unload task in the queue.
        chunks.removeTicket(ASKED, pos, 1, pos);
        ((ChunkUpdatesAccess) chunks).kindred$updateChunks();
        unloads.kindred$unloadChunks(() -> unloads.kindred$chunksToUnload().get(pos.toLong()) != holder && unloads.kindred$currentChunkHolders().containsKey(pos.toLong()));
        context.assertTrue(unloads.kindred$chunksToUnload().get(pos.toLong()) == holder && !unloads.kindred$unloadTaskQueue().isEmpty(),
                "Staged: the chunk waiting to unload, its task queued");
        // Asked for again, taken by a loader, and its ticket gone: in use, its save done, off no list but its old task's.
        chunks.addTicket(ASKED, pos, 1, pos);
        ((ChunkUpdatesAccess) chunks).kindred$updateChunks();
        var used = manager.acquire(pos.toLong());
        int[] looks = {0};
        try {
            chunks.removeTicket(ASKED, pos, 1, pos);
            ((ChunkUpdatesAccess) chunks).kindred$updateChunks();
            context.assertTrue(used == holder && unloads.kindred$chunksToUnload().get(pos.toLong()) != holder && holder.getRefCount() > 0
                    && holder.getSavingFuture().isDone(), "Staged: the same chunk back in use, its save done: refs " + holder.getRefCount()
                    + ", save done " + holder.getSavingFuture().isDone());
            unloads.kindred$unloadChunks(() -> looks[0]++ < LOOKS);
        } finally {
            manager.release(used);
        }
        KindredMod.LOGGER.info("Stale unload: the pass looked at its time {} times; tasks left {}", looks[0], unloads.kindred$unloadTaskQueue().size());
        // Asked for once more, for the rest.
        chunks.addTicket(ASKED, pos, 1, pos);
        ((ChunkUpdatesAccess) chunks).kindred$updateChunks();
        context.assertTrue(looks[0] < LOOKS, "The unload pass ends with time left, no task put back without end: " + looks[0] + " looks");
    }
}
