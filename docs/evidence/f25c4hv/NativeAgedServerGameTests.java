package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/**
 * F-25c4hv, for its counts alone and not in the build: waits until the server is past tick 12,500, so the cases after it begin on a server older than the 12,000
 * ticks for which ground is kept as stood on. Its batch comes first, as each log shows: the batch ids fall that way with this class last in the list (oldserver.sh).
 */
public final class NativeAgedServerGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "oldServerIdle", tickLimit = 14_000)
    public void theServerGrowsOld(TestContext context) {
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(context.getWorld().getServer().getTicks() > 12_500, "Waiting"))
                .createAndAdd(() -> KindredMod.LOGGER.info("Old server: tick {}", context.getWorld().getServer().getTicks()))
                .completeIfSuccessful();
    }
}
