package dev.kindred.fabric.audit;

import dev.kindred.fabric.StopProbe;
import net.minecraft.server.world.ChunkTicket;
import net.minecraft.server.world.ChunkTicketManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Who asks for each chunk, kept for F-22c158's stop probe (diagnostic, report only). */
@Mixin(ChunkTicketManager.class)
abstract class ChunkAskedMixin {
    @Inject(method = "addTicket(JLnet/minecraft/server/world/ChunkTicket;)V", at = @At("HEAD"))
    private void kindred$asked(long pos, ChunkTicket<?> ticket, CallbackInfo info) {
        StopProbe.asked(pos, ticket);
    }
}
