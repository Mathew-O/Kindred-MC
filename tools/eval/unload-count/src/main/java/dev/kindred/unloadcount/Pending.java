package dev.kindred.unloadcount;

import net.minecraft.server.world.ChunkHolder;

import java.util.Map;

/** What the mixin keeps for each dimension, read at a tick's end. */
public interface Pending {
    Map<ChunkHolder, Integer> unloadCount$pending();

    /** Still waiting to unload, so its task only waits for its save. */
    boolean unloadCount$waits(ChunkHolder holder);

    /**
     * Whether a flush now would first wait, running chunk work: an accessible chunk on the live map cannot be saved yet.
     * That work also lets other loaders finish, so only where this is false should a flush meet the state at its unload pass.
     */
    boolean unloadCount$flushWaits();

    /** Whether the last {@code unloadChunks} was still told it had time when it returned. */
    boolean unloadCount$hadTime();

    /** Unload tasks run so far that put themselves back. */
    long unloadCount$putBack();

    /** Unload tasks made so far, those put back among them: with none made, a count of nothing says nothing. */
    long unloadCount$made();
}
