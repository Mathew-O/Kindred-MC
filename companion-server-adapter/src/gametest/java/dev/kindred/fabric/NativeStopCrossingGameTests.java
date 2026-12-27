package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a server stopped, or a player disconnected, in the very tick the player comes home through a portal; the
 * player comes back at home, not blocked.
 *
 * Technical: F-31l. The body crosses in its own tick and its record follows on its next. Going out, that next is in the same
 * server tick, as the Nether ticks after the Overworld; coming home it is a tick later, and the stop falls between. STAGED: a
 * lit portal by the player, which walks through it itself; there its food taken and its health and hunger set low, so it goes
 * home for food by the same portal; the stop or the disconnect in the tick it is first seen in the Overworld again.
 */
public final class NativeStopCrossingGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stopCrossingServer", tickLimit = 3000)
    public void aServerStoppedInTheTickItComesHomeBringsItBackAtHome(TestContext context) {
        play(context, "Crosswise", true);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "stopCrossingDisconnect", tickLimit = 3000)
    public void aPlayerDisconnectedInTheTickItComesHomeComesBackAtHome(TestContext context) {
        play(context, "Crossways", false);
    }

    private static void play(TestContext context, String name, boolean restart) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 2900);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    // Its own portal to come out by, on dry ground (F-22c224): the game's own once stood over open lava, with no cell to step
                    // out to, and the player waited in it.
                    NetherHall.ownWayOut(context, NativeStrongholdGameTests.litPortal(context));
                    context.getWorld().setTimeOfDay(1000);
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    f.player().refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(f.player());
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether");
                    // STAGED: hurt, hungry and nothing to eat, once.
                    var player = f.player();
                    player.getInventory().remove(stack -> stack.isOf(Items.BREAD), -1, player.playerScreenHandler.getCraftingInput());
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.OVERWORLD, "Home again through the portal");
                    KindredMod.LOGGER.info("StopCrossing: {} seen at home again, {} now", name, restart ? "the server stopped" : "it is disconnected");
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
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.OVERWORLD, "Back at home: " + f.player().getServerWorld().getRegistryKey().getValue());
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
