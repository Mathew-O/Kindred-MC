package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * TRIAL ONLY (F-25c4gt, never merged, never in CI): with "holdkit=on", a player woken after a death with no shield, no
 * chestplate and no iron known does not cross, and does not stand still: it is still about getting iron after
 * {@value #WATCH} ticks. The lead's: if it stands still, the deadline was hiding a missing step.
 *
 * STAGED as {@link NativeTripKitGameTests}' respawn (its lit portal, its own table, the kit Kindred had re-made: a stone
 * sword, two stone pickaxes, 12 cooked beef, 56 cobblestone, four oak logs), but no iron ore anywhere: the gametest world
 * is flat, with none to be found near. Read, from the waking: whether it crossed, its F-25c4gt lines, the longest spell it
 * stood in one cell, how far it moved in the last {@value #LAST} ticks, and its steps. Asserted: not crossed without both,
 * and no spell standing longer than {@value #STILL} ticks.
 */
public final class NativeHoldKitTrialGameTests implements FabricGameTest {
    static final int WATCH = 40000, LAST = 4000, STILL = 3000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "holdKitTrial", tickLimit = WATCH + 1600)
    public void wokenWithNoIronKnownItLooksForItAndNeverCrossesBare(TestContext context) {
        String name = "Holdkit";
        KitHold.holdKitTrial = true;
        FixtureGround.whenDone(context, () -> KitHold.holdKitTrial = false);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 900);
        List<String> lines = new CopyOnWriteArrayList<>();
        int[] ticks = {0}, crossed = {-1}, still = {0}, longest = {0}, longestEnd = {0};
        double[] moved = {0};
        BlockPos[] at = new BlockPos[1], stand = new BlockPos[1];
        net.minecraft.util.math.Vec3d[] lastPos = new net.minecraft.util.math.Vec3d[1];
        ServerPlayerEntity[] dead = new ServerPlayerEntity[1];
        var appender = new AbstractAppender("holdKit" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.contains(name) && (line.contains("F-25c4gt") || line.contains("(F-25c6k7)"))) lines.add("@" + ticks[0] + " " + line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, summary = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    NativeStrongholdGameTests.litPortal(context);
                    world.setBlockState(context.getAbsolutePos(new BlockPos(7, 2, 6)), Blocks.CRAFTING_TABLE.getDefaultState());
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    stand[0] = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand[0].getX() + 0.5, stand[0].getY(), stand[0].getZ() + 0.5, 180, 0);
                    player.setSpawnPoint(world.getRegistryKey(), stand[0], 180, true, false);
                    player.getInventory().clear();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    f.runtime.campaignForTest(f.id).placedWorkstation(context.getAbsolutePos(new BlockPos(7, 2, 6)));
                })
                .createAndAdd(() -> context.assertTrue(++ticks[0] >= 20, "Twenty ticks before the death"))
                .createAndAdd(() -> {
                    dead[0] = f.player();
                    dead[0].getInventory().clear();
                    dead[0].kill();
                    context.assertFalse(dead[0].isAlive(), "Killed");
                })
                .createAndAdd(() -> {
                    ticks[0] = 0;
                    var fresh = f.player();
                    context.assertTrue(fresh != null && fresh != dead[0] && fresh.isAlive(), "Respawned as a fresh body");
                    var inventory = fresh.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new net.minecraft.item.ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new net.minecraft.item.ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new net.minecraft.item.ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(3, new net.minecraft.item.ItemStack(Items.COOKED_BEEF, 12));
                    inventory.setStack(4, new net.minecraft.item.ItemStack(Items.COBBLESTONE, 56));
                    inventory.setStack(5, new net.minecraft.item.ItemStack(Items.OAK_LOG, 4));
                    fresh.setHealth(20);
                    fresh.getHungerManager().setFoodLevel(20);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    if (player != null) {
                        BlockPos here = player.getBlockPos();
                        if (here.equals(at[0])) still[0]++;
                        else {
                            still[0] = 0;
                            at[0] = here.toImmutable();
                        }
                        if (still[0] > longest[0]) {
                            longest[0] = still[0];
                            longestEnd[0] = ticks[0];
                        }
                        if (ticks[0] > WATCH - LAST && lastPos[0] != null) moved[0] += player.getPos().distanceTo(lastPos[0]);
                        lastPos[0] = player.getPos();
                        if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) crossed[0] = ticks[0];
                    }
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 2400) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    context.assertTrue(ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    boolean both = player != null && (player.getInventory().count(Items.SHIELD) > 0 || player.getOffHandStack().isOf(Items.SHIELD))
                            && player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isOf(Items.IRON_CHESTPLATE);
                    summary[0] = String.format(java.util.Locale.ROOT, "crossed at %d, both had %s, longest still %d ticks (ending @%d), moved %.0f blocks in the last %d ticks, at the end: %s; its lines %s; its steps:%s",
                            crossed[0], both, longest[0], longestEnd[0], moved[0], LAST, last[0], lines, trail);
                    KindredMod.LOGGER.info("F-25c4gt fixture {}: {}", name, summary[0]);
                    f.runtime.stop();
                    context.assertTrue(crossed[0] < 0 || both, "Crossed without both: " + GameTestMessages.cap(summary[0]));
                    context.assertTrue(longest[0] <= STILL, "Stood still " + longest[0] + " ticks: " + GameTestMessages.cap(summary[0]));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
