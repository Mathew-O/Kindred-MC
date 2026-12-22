package dev.kindred.fabric.audit;

import net.minecraft.server.world.ChunkTicketManager;
import net.minecraft.server.world.ServerChunkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A world's chunk ticket manager, read for F-22c158's stop probe (diagnostic, report only). */
@Mixin(ServerChunkManager.class)
public interface ServerChunkTicketsAccess {
    @Accessor("ticketManager") ChunkTicketManager kindred$ticketManager();
}
