package dev.kindred.fabric.mixin;

import dev.kindred.fabric.StaleUnloads;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In plain terms: a chunk about to be put away and then needed again leaves its "put away" job behind. Vanilla 1.21.1 runs
 * that job over and over while the chunk is in use, and a server that is stopping never gets past it. This ends the job.
 * The chunk stays loaded, is saved as any loaded chunk is, and gets a new job when it is next let go (F-22c158).
 *
 * Technical: {@code method_60440} is {@code tryUnloadChunk}'s task. Its whole effect comes after
 * {@code chunksToUnload.remove(pos, holder)}; for a holder not in that map all it can do is queue itself again, which it does
 * while the holder is not savable. {@code setLevel} takes a revived holder out of the map, and {@code unloadChunks} puts it
 * back with a new task. A holder still in the map is left to vanilla's own check. Minecraft 1.21.2 ends such a task too, by
 * another test, which rests on a change to the saving future that 1.21.1 does not have.
 */
@Mixin(ServerChunkLoadingManager.class)
abstract class StaleUnloadMixin {
    @Shadow @Final ServerWorld world;
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> chunksToUnload;

    @Inject(method = "method_60440", at = @At("HEAD"), cancellable = true)
    private void kindred$endStaleUnload(ChunkHolder holder, long pos, CallbackInfo info) {
        if (chunksToUnload.get(pos) == holder) return;
        if (!holder.isSavable()) StaleUnloads.ended(world.getServer());
        info.cancel();
    }
}
