package dev.kindred.fabric.audit;

import dev.kindred.fabric.KindredMod;
import dev.kindred.fabric.StopProbe;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ChunkTaskPrioritySystem;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.server.world.ServerLightingProvider;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkLoader;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.poi.PointOfInterestStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Queue;

/**
 * F-22c158 (diagnostic, report only; changes nothing): a gametest server that never exits after a passing batch spins in
 * vanilla's shutdown, which ticks each world's chunks while any {@code shouldDelayShutdown()} is true. Once a world has held
 * the stop for {@value #FIRST_MS} ms, and every {@value #EVERY_MS} ms after, this says which of that method's conditions
 * holds it and, for the chunks still held, where each is, its level and ref count, whether its save is done, and its tickets.
 */
@Mixin(ServerChunkLoadingManager.class)
abstract class StopProbeMixin {
    @Unique private static final long FIRST_MS = 10_000, EVERY_MS = 300_000;
    @Unique private static final int LISTED = 12;

    @Shadow @Final ServerWorld world;
    @Shadow @Final private ServerLightingProvider lightingProvider;
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> currentChunkHolders;
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> chunksToUnload;
    @Shadow @Final private PointOfInterestStorage pointOfInterestStorage;
    @Shadow @Final LongSet unloadedChunks;
    @Shadow @Final private Queue<Runnable> unloadTaskQueue;
    @Shadow @Final private ChunkTaskPrioritySystem chunkTaskPrioritySystem;

    @Unique private long kindred$heldFrom = -1, kindred$saidAt = -1;

    @Inject(method = "shouldDelayShutdown", at = @At("RETURN"))
    private void kindred$stopProbe(CallbackInfoReturnable<Boolean> held) {
        if (!held.getReturnValueZ() || world.getServer().isRunning()) {
            kindred$heldFrom = -1;
            return;
        }
        long now = System.currentTimeMillis();
        if (kindred$heldFrom < 0) kindred$heldFrom = now;
        long heldFor = now - kindred$heldFrom;
        if (heldFor < FIRST_MS || kindred$saidAt >= 0 && now - kindred$saidAt < EVERY_MS) return;
        kindred$saidAt = now;
        var tickets = ((ChunkTicketsAccess) ((ServerChunkTicketsAccess) world.getChunkManager()).kindred$ticketManager()).kindred$ticketsByPosition();
        var said = new StringBuilder();
        said.append("lighting updates ").append(lightingProvider.hasUpdates())
                .append("; chunks to unload ").append(chunksToUnload.size())
                .append("; chunk holders ").append(currentChunkHolders.size())
                .append("; POI unsaved ").append(pointOfInterestStorage.hasUnsavedElements())
                .append("; unloaded chunks ").append(unloadedChunks.size())
                .append("; unload tasks ").append(unloadTaskQueue.size())
                .append("; task system delays ").append(chunkTaskPrioritySystem.shouldDelayShutdown())
                .append("; ticket manager delays ").append(((ServerChunkTicketsAccess) world.getChunkManager()).kindred$ticketManager().shouldDelayShutdown())
                .append("; tickets at ").append(tickets.size()).append(" positions");
        int listed = 0;
        for (var held2 : new Long2ObjectLinkedOpenHashMap[] {currentChunkHolders, chunksToUnload}) {
            for (var entry : ((Long2ObjectLinkedOpenHashMap<ChunkHolder>) held2).long2ObjectEntrySet()) {
                if (listed++ >= LISTED) break;
                ChunkHolder holder = entry.getValue();
                var saving = holder.getSavingFuture();
                said.append("\n  ").append(held2 == chunksToUnload ? "to unload " : "held ").append(new ChunkPos(entry.getLongKey()))
                        .append(" level ").append(holder.getLevel()).append(" refs ").append(holder.getRefCount())
                        .append(" saving ").append(saving == null ? "none" : saving.isDone() ? "done" : "pending")
                        .append(" tickets ").append(tickets.get(entry.getLongKey()));
            }
        }
        for (var entry : tickets.long2ObjectEntrySet()) {
            if (listed++ >= LISTED * 2) break;
            said.append("\n  ticket at ").append(new ChunkPos(entry.getLongKey())).append(": ").append(entry.getValue());
        }
        KindredMod.LOGGER.info("Stop held (F-22c158), {}, {} ms: {}", world.getRegistryKey().getValue(), heldFor, said);
    }

    @Unique private long kindred$requeuedFrom = -1, kindred$requeues;
    @Unique private boolean kindred$requeueSaid;

    @Inject(method = "createLoader", at = @At("RETURN"))
    private void kindred$loaderBegan(ChunkStatus target, ChunkPos pos, CallbackInfoReturnable<ChunkLoader> made) {
        StopProbe.loaderBegan(made.getReturnValue(), world.getRegistryKey().getValue().toString(), pos, target);
    }

    /**
     * The unload task of a chunk that cannot be unloaded yet puts itself back on the queue it is taken from: at the stop,
     * without end. The chunk said once that has gone on for {@value #FIRST_MS} ms with none unloaded between.
     */
    @Inject(method = "method_60440", at = @At("HEAD"))
    private void kindred$requeue(ChunkHolder holder, long pos, CallbackInfo info) {
        if (world.getServer().isRunning() || kindred$requeueSaid) return;
        if (holder.isSavable()) {
            kindred$requeuedFrom = -1;
            kindred$requeues = 0;
            return;
        }
        kindred$requeues++;
        long now = System.currentTimeMillis();
        if (kindred$requeuedFrom < 0) kindred$requeuedFrom = now;
        if (now - kindred$requeuedFrom < FIRST_MS) return;
        kindred$requeueSaid = true;
        KindredMod.LOGGER.info("Stop requeue (F-22c158), {}: chunk {} put back {} times in {} ms; refs {}, save done {}, level {}, status {}; queue {}; to unload {}{}",
                world.getRegistryKey().getValue(), holder.getPos(), kindred$requeues, now - kindred$requeuedFrom, holder.getRefCount(),
                holder.getSavingFuture().isDone(), holder.getLevel(), holder.getLatestStatus(), unloadTaskQueue.size(), chunksToUnload.size(),
                StopProbe.near(world.getRegistryKey().getValue().toString(), holder.getPos()));
    }
}
