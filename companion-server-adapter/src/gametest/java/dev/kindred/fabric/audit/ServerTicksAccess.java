package dev.kindred.fabric.audit;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The server's own count of its ticks, set on by a fixture that needs a day's end near (F-22c208). */
@Mixin(MinecraftServer.class)
public interface ServerTicksAccess {
    @Accessor("ticks") void kindred$ticks(int ticks);
}
