package dev.kindred.unloadcount.mixin;

import dev.kindred.unloadcount.Pending;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ServerChunkLoadingManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Keeps which chunks have an unload task pending: one is made by {@code tryUnloadChunk} and used up when it runs
 * ({@code method_60440}), which may make the next. All of it on the server thread. Only reads vanilla's own state.
 */
@Mixin(ServerChunkLoadingManager.class)
abstract class UnloadTasksMixin implements Pending {
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> chunksToUnload;
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> currentChunkHolders;
    /** Each chunk with a task pending, and how many it has: a chunk let go twice has two. */
    @Unique private final Map<ChunkHolder, Integer> unloadCount$pending = new IdentityHashMap<>();
    @Unique private boolean unloadCount$hadTime = true;
    @Unique private long unloadCount$putBack, unloadCount$made;

    @Inject(method = "tryUnloadChunk", at = @At("HEAD"))
    private void unloadCount$made(long pos, ChunkHolder holder, CallbackInfo info) {
        unloadCount$pending.merge(holder, 1, Integer::sum);
        unloadCount$made++;
    }

    @Inject(method = "method_60440", at = @At("HEAD"))
    private void unloadCount$ran(ChunkHolder holder, long pos, CallbackInfo info) {
        unloadCount$pending.computeIfPresent(holder, (h, n) -> n == 1 ? null : n - 1);
        if (!holder.isSavable()) unloadCount$putBack++;
    }

    @Inject(method = "unloadChunks", at = @At("RETURN"))
    private void unloadCount$timeLeft(BooleanSupplier time, CallbackInfo info) {
        unloadCount$hadTime = time.getAsBoolean();
    }

    @Override public Map<ChunkHolder, Integer> unloadCount$pending() { return unloadCount$pending; }

    @Override public boolean unloadCount$waits(ChunkHolder holder) { return chunksToUnload.get(holder.getPos().toLong()) == holder; }

    @Override public boolean unloadCount$flushWaits() {
        for (ChunkHolder holder : currentChunkHolders.values()) if (holder.isAccessible() && !holder.isSavable()) return true;
        return false;
    }

    @Override public boolean unloadCount$hadTime() { return unloadCount$hadTime; }

    @Override public long unloadCount$putBack() { return unloadCount$putBack; }

    @Override public long unloadCount$made() { return unloadCount$made; }
}
