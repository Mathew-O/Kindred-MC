package dev.kindred.fabric.audit;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ServerChunkLoadingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Queue;
import java.util.function.BooleanSupplier;

/** F-22c158: the unload pass and what waits for it. */
@Mixin(ServerChunkLoadingManager.class)
public interface ChunkUnloadsAccess {
    @Invoker("unloadChunks")
    void kindred$unloadChunks(BooleanSupplier hasTime);

    @Accessor("chunksToUnload")
    Long2ObjectLinkedOpenHashMap<ChunkHolder> kindred$chunksToUnload();

    @Accessor("currentChunkHolders")
    Long2ObjectLinkedOpenHashMap<ChunkHolder> kindred$currentChunkHolders();

    @Accessor("unloadTaskQueue")
    Queue<Runnable> kindred$unloadTaskQueue();
}
