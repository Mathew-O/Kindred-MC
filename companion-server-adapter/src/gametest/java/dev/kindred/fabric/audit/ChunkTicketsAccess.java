package dev.kindred.fabric.audit;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.world.ChunkTicket;
import net.minecraft.server.world.ChunkTicketManager;
import net.minecraft.util.collection.SortedArraySet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A world's chunk tickets by position, read for F-22c158's stop probe (diagnostic, report only). */
@Mixin(ChunkTicketManager.class)
public interface ChunkTicketsAccess {
    @Accessor("ticketsByPosition") Long2ObjectOpenHashMap<SortedArraySet<ChunkTicket<?>>> kindred$ticketsByPosition();
}
