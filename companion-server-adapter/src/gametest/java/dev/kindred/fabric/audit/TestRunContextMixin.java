package dev.kindred.fabric.audit;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.kindred.fabric.ServerState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTestBatch;
import net.minecraft.test.TestRunContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** Each batch of tests told to {@link ServerState} as it begins, and what it sets for itself apart (F-22c205). */
@Mixin(TestRunContext.class)
abstract class TestRunContextMixin {
    @Shadow @Final ServerWorld world;
    @Shadow private ImmutableList<GameTestBatch> batches;

    @Inject(method = "runBatch", at = @At("HEAD"))
    private void kindred$nextBatch(int index, CallbackInfo info) {
        if (index < batches.size()) ServerState.nextBatch(world, batches.get(index));
    }

    @WrapOperation(method = "runBatch", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void kindred$itsOwn(Consumer<ServerWorld> own, Object in, Operation<Void> original) {
        ServerState.beforeBatch(world, w -> original.call(own, w));
    }
}
