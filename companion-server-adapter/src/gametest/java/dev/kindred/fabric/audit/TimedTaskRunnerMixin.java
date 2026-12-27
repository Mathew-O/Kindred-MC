package dev.kindred.fabric.audit;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.kindred.fabric.KindredMod;
import dev.kindred.fabric.RetriedSteps;
import dev.kindred.fabric.UnexpectedTaskFailure;
import net.minecraft.test.GameTestException;
import net.minecraft.test.GameTestState;
import net.minecraft.test.TimedTaskRunner;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A test's timed step that throws something other than a test failure fails that test, and the server goes on
 * (F-22c155). Vanilla's runners catch only {@link GameTestException}. A {@code NoSuchElementException} in
 * {@code NativeFightForDropGameTests.progress} (STRONGHOLD's k3l run 50970087669) went up to the server's tick loop, and
 * the shard's server crashed with every test after it.
 */
@Mixin(TimedTaskRunner.class)
abstract class TimedTaskRunnerMixin {
    @Shadow @Final GameTestState test;
    @Unique private final RetriedSteps kindred$retried = new RetriedSteps();

    /** Which checks of a step failed at an earlier try than it passed at (F-22c182): said, nothing decided from it. */
    @WrapOperation(method = "runTasks", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
    private void kindred$noteRetries(Runnable task, Operation<Void> original) {
        try {
            original.call(task);
        } catch (GameTestException failure) {
            kindred$retried.failed(test, task, failure);
            throw failure;
        }
        kindred$retried.passed(test, task);
    }

    @WrapMethod(method = {"runSilently", "runReported"})
    private void kindred$failNotCrash(long tick, Operation<Void> original) {
        try {
            original.call(tick);
        } catch (GameTestException failure) {
            throw failure;
        } catch (RuntimeException thrown) {
            var failure = UnexpectedTaskFailure.of(thrown);
            KindredMod.LOGGER.warn("Test step threw, failing its test, the server going on (F-22c155): {}: {}", test, failure.getMessage());
            test.fail(failure);
        }
    }
}
