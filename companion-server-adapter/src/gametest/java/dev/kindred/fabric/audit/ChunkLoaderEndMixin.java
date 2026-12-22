package dev.kindred.fabric.audit;

import dev.kindred.fabric.StopProbe;
import net.minecraft.world.chunk.ChunkLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk loader done, its chunks' ref counts let go: kept for F-22c158's stop probe (diagnostic, report only). */
@Mixin(ChunkLoader.class)
abstract class ChunkLoaderEndMixin {
    @Inject(method = "dispose", at = @At("HEAD"))
    private void kindred$ended(CallbackInfo info) {
        StopProbe.loaderEnded(this);
    }
}
