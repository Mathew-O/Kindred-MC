package dev.kindred.fabric.audit;

import net.minecraft.server.world.ServerChunkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** F-22c158: the chunk manager's own step that carries out what was asked for and let go. */
@Mixin(ServerChunkManager.class)
public interface ChunkUpdatesAccess {
    @Invoker("updateChunks")
    boolean kindred$updateChunks();
}
