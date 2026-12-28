package dev.kindred.fabric.audit;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.kindred.core.ActionAdmission;
import dev.kindred.fabric.ClutchTimes;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The writer of players' actions, a clutch's two writes told of (F-22c225, log only): {@link ClutchTimes}. */
@Mixin(targets = "dev.kindred.fabric.PlayerRuntime", remap = false)
abstract class ActionWriterMixin {
    @Shadow @Final private MinecraftServer server;

    @ModifyReturnValue(method = "nativeActionWriter", at = @At("RETURN"))
    private ActionAdmission.Writer kindred$told(ActionAdmission.Writer writer) { return ClutchTimes.told(server, writer); }
}
