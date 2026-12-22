package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a server stopped, or a player disconnected, in the very tick the player goes through a portal; the player
 * comes back in the Nether, not blocked.
 *
 * Technical: F-31l. The body crosses in its own tick and its record follows on the next. STAGED: a lit portal by the player,
 * which walks through it itself, and the stop or the disconnect in the tick it is first seen in the Nether.
 */
public final class NativeStopCrossingGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stopCrossingServer", tickLimit = 1800)
    public void aServerStoppedInTheTickItCrossesBringsItBackInTheNether(TestContext context) {
        play(context, "Crosswise", true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stopCrossingDisconnect", tickLimit = 1800)
    public void aPlayerDisconnectedInTheTickItCrossesComesBackInTheNether(TestContext context) {
        play(context, "Crossways", false);
    }

    private static void play(TestContext context, String name, boolean restart) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1700);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether");
                    KindredMod.LOGGER.info("StopCrossing: {} seen in the Nether, {} now", name, restart ? "the server stopped" : "it is disconnected");
                    if (restart) f.runtime.stop();
                    else context.assertTrue(f.runtime.nativeLifecycle(f.source, "disconnect", f.id) == 1, "Disconnected");
                })
                .createAndAdd(() -> {
                    if (!restart) return;
                    context.assertTrue(f.runtime.shutdownComplete(), "Saved and disconnected");
                    f.runtime = new PlayerRuntime(context.getWorld().getServer(), f.directory);
                    f.runtime.start();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready again"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1, "Reconnect requested"))
                .createAndAdd(() -> {
                    var status = f.runtime.nativeStatuses(Actor.console()).getFirst();
                    context.assertTrue(status.connected() && status.phase() == dev.kindred.persistence.StoredNativePlayer.Phase.ESTABLISHED,
                            "Back after its crossing: " + status);
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Back in the Nether: " + f.player().getServerWorld().getRegistryKey().getValue());
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
