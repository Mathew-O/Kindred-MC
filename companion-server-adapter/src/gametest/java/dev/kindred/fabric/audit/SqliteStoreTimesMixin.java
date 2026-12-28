package dev.kindred.fabric.audit;

import dev.kindred.fabric.ClutchTimes;
import dev.kindred.persistence.SqliteCompanionStore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Each piece of a store's work timed as it is queued (F-22c225, log only): {@link ClutchTimes}. */
@Mixin(value = SqliteCompanionStore.class, remap = false)
abstract class SqliteStoreTimesMixin {
    @ModifyArg(method = "submit", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/ThreadPoolExecutor;execute(Ljava/lang/Runnable;)V"))
    private Runnable kindred$timed(Runnable work) { return ClutchTimes.timed(this, work); }
}
