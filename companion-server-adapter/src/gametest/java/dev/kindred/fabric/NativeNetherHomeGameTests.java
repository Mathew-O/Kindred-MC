package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * In plain terms: a player off in the Nether when the server restarts still knows the portal it came by, and goes home through
 * it when it is hurt with nothing to eat.
 *
 * Technical: F-31k. After a restart the leg's first look took the player for just arrived and its feet for its way home,
 * before its saved memory was read; the memory then left that alone, and the next save wrote it over the real portal. STAGED: a
 * lit portal by the player, which walks through it itself; a closed netherrack hall laid from the portal it came out by; the
 * player set down 64 blocks along it, past the 47 within which it can know any portal for being there; its food taken and its
 * health and hunger set low after the restart. The arrival, the restart, the choice and the walk home are its own. Guards in
 * it: a real arrival sets its way home by the portal, and a second restart, in the Overworld, leaves it.
 */
public final class NativeNetherHomeGameTests implements FabricGameTest {
    private static final int OFF = 64;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherHomeRestart", tickLimit = 3600)
    public void afterARestartFarFromItsPortalItStillGoesHomeThroughIt(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 3500);
        BlockPos[] portal = new BlockPos[1], home = new BlockPos[2];
        int[] wait = {0};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Homewise"))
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
                    context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER, "Through to the Nether: " + progress(f));
                    var nether = f.player().getServerWorld();
                    for (BlockPos cell : BlockPos.iterateOutwards(f.player().getBlockPos(), 8, 4, 8)) {
                        if (nether.getBlockState(cell).isOf(Blocks.NETHER_PORTAL) && !nether.getBlockState(cell.down()).isOf(Blocks.NETHER_PORTAL)) {
                            portal[0] = cell.toImmutable();
                            break;
                        }
                    }
                    context.assertTrue(portal[0] != null, "The portal it arrived by");
                    hall(context, nether, portal[0]);
                    // A guard too: a real arrival sets its way home, by the portal. Read before it is moved.
                    home[0] = f.runtime.campaignForTest(f.id).stronghold().netherPortal(f.player());
                    context.assertTrue(home[0] != null && home[0].isWithinDistance(portal[0], 4), "Its way home is the portal it came by, " + portal[0] + ": " + home[0]);
                    f.player().refreshPositionAndAngles(portal[0].getX() + OFF + 0.5, portal[0].getY(), portal[0].getZ() + 0.5, 0, 0);
                })
                .createAndAdd(() -> {
                    context.assertTrue(home[0].equals(f.runtime.campaignForTest(f.id).stronghold().netherPortal(f.player())), "Its way home stands with it far off");
                    context.assertTrue(++wait[0] >= 20, "Its memory saved");
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Saved and disconnected"))
                .createAndAdd(() -> {
                    f.runtime = new PlayerRuntime(context.getWorld().getServer(), f.directory);
                    f.runtime.start();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1, "Reconnect requested"))
                .createAndAdd(() -> {
                    var status = f.runtime.nativeStatuses(Actor.console()).getFirst();
                    context.assertTrue(status.connected() && status.phase() == dev.kindred.persistence.StoredNativePlayer.Phase.ESTABLISHED, "Reconnected: " + status);
                    var player = f.player();
                    context.assertTrue(player.getServerWorld().getRegistryKey() == World.NETHER && !player.getBlockPos().isWithinDistance(portal[0], 12),
                            "Staged: still far from its portal: " + player.getBlockPos());
                    // STAGED: hurt, hungry and nothing to eat, once.
                    player.getInventory().remove(stack -> stack.isOf(Items.BREAD), -1, player.playerScreenHandler.getCraftingInput());
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    if (goalIsOff(f)) f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD);
                    wait[0] = 0;
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign != null && ++wait[0] >= 40, "Its memory read");
                    BlockPos now = campaign.stronghold().netherPortal(f.player());
                    if (!home[0].equals(now)) {
                        // Said once and for good: a timed task's assertion is only tried again.
                        KindredMod.LOGGER.info("NetherHome: after the restart its way home is {}, not {}", now, home[0]);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.OVERWORLD,
                        "Home for food through its portal " + home[0] + ": at " + f.player().getBlockPos() + ", its way home "
                                + f.runtime.campaignForTest(f.id).stronghold().netherPortal(f.player()) + " - " + progress(f)))
                // A guard: a restart in the Overworld leaves its Nether portal. A second at home first: stopped in the very tick
                // it crosses, it is blocked at the reconnect (F-31l, filed from this fixture).
                .createAndAdd(() -> wait[0] = 0)
                .createAndAdd(() -> context.assertTrue(++wait[0] >= 20, "A second at home"))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Saved and disconnected at home"))
                .createAndAdd(() -> {
                    f.runtime = new PlayerRuntime(context.getWorld().getServer(), f.directory);
                    f.runtime.start();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted at home"))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1, "Reconnect requested at home"))
                .createAndAdd(() -> {
                    var status = f.runtime.nativeStatuses(Actor.console()).getFirst();
                    context.assertTrue(status.connected() && status.phase() == dev.kindred.persistence.StoredNativePlayer.Phase.ESTABLISHED, "Reconnected at home: " + status);
                    if (goalIsOff(f)) f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD);
                    wait[0] = 0;
                })
                .createAndAdd(() -> {
                    var campaign = f.runtime.campaignForTest(f.id);
                    context.assertTrue(campaign != null && ++wait[0] >= 40, "Its memory read at home");
                    home[1] = campaign.stronghold().netherPortal(f.player()); // Read once: a timed task's assertion is only tried again.
                })
                .createAndAdd(() -> context.assertTrue(home[0].equals(home[1]), "A restart in the Overworld leaves its Nether portal " + home[0] + ": " + home[1]))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
    }

    private static boolean goalIsOff(NativePaidSkillsGameTests.Fixture f) {
        String said = progress(f);
        return said == null || said.isBlank();
    }

    /** A closed netherrack hall from the portal {@link #OFF} blocks east and more, the portal and its frame kept. */
    private static void hall(TestContext context, ServerWorld nether, BlockPos portal) {
        int east = OFF + 6;
        FixtureGround.keep(context, nether, portal.add(-6, -2, -6), portal.add(east, 5, 6));
        for (int dx = -6; dx <= east; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = -2; dy <= 5; dy++) {
            BlockPos cell = portal.add(dx, dy, dz);
            var state = nether.getBlockState(cell);
            if (state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.OBSIDIAN)) continue;
            boolean shell = dx == -6 || dx == east || Math.abs(dz) == 6 || dy <= -1 || dy == 5;
            nether.setBlockState(cell, (shell ? Blocks.NETHERRACK : Blocks.AIR).getDefaultState());
        }
    }
}
