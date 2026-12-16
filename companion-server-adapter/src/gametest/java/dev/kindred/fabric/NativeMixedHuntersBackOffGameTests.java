package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt AI player with a zombie and a skeleton after it backs off from them, even when the spot
 * it stands on is the only one nearby well away from a drop; it does not stay standing in the skeleton's line of fire.
 *
 * Technical: F-25c6h. Held clear of edges, a back-off already on the best stand clear of edges it can reach stays there
 * (the knockback-lava tunnel); from a skeleton that left the player in its line, and it was shot (e40a16 922f4fd 707
 * Kindred 14534, 3 of 3 on 4963d43a, main 0 of 3). So a back-off is held clear of edges only from hunters that all
 * strike in melee; with a shooter among them it is main's. STAGED: a roofed passage one wide, east to west, a stone wall
 * along its south side and, beyond the wall from one block west of the player to twenty-two west, a pit eight deep, so
 * the player's own stand is clear of edges within 1.6 and every stand west of it is not; the player at its middle, five
 * health, an iron chestplate, an iron sword and bread, no blocks; a zombie six blocks east and a skeleton ten east, both
 * after it; night, NORMAL difficulty. A back-off must take it 3 blocks along the passage (only movement while a back-off
 * is its step counts), and no back-off plan of its is held clear of edges while the skeleton is among its hunters.
 */
public final class NativeMixedHuntersBackOffGameTests implements FabricGameTest {
    private static final int MID = 30;
    /** How far along the passage a back-off must take it, counted only while a back-off is its step (a blow or a fight moves it too). */
    private static final double AWAY = 3;
    private static final int WATCH = 600;

    @GameTest(templateName = FixtureGround.WIDE, batchId = "mixedHunters", tickLimit = 900)
    public void hurtWithAZombieAndASkeletonAfterItOnTheOnlyStandClearOfEdgesItStillBacksOff(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Mixed";
        List<String> fallbacks = new CopyOnWriteArrayList<>(), noRoutes = new CopyOnWriteArrayList<>(), held = new CopyOnWriteArrayList<>(),
                heldMeleeOnly = new CopyOnWriteArrayList<>();
        net.minecraft.entity.mob.HostileEntity[] skeleton = new net.minecraft.entity.mob.HostileEntity[1];
        var appender = new AbstractAppender("mixedHunters", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " walk toward ") && line.contains("no stand clear of edges")) fallbacks.add(line);
                if (line.startsWith("No route from ")) noRoutes.add(line);
                // Held clear of edges while the skeleton is among the hunters a back-off counts (after the player, within its
                // 16 blocks across and 6 up or down): that is what may not be. Once it is out of that box the zombie alone is
                // the hunter, and a back-off from it is held clear of edges, as it should be. Logged on the server thread.
                if (line.startsWith(name + " walk toward ") && line.contains("kept clear of edges")) {
                    var shooter = skeleton[0];
                    var player = f.player();
                    boolean among = shooter != null && shooter.isAlive() && shooter.getTarget() == player
                            && player.getBoundingBox().expand(16, 6, 16).intersects(shooter.getBoundingBox());
                    (among ? held : heldMeleeOnly).add(line);
                }
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        long[] since = {-1};
        int[] backedOffAt = {-1};
        double[] startX = {0}, furthest = {0}, stepFrom = {Double.NaN};
        boolean[] died = {false}, logged = {false};
        StringBuilder steps = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - 26, 0, MID - 3)), context.getAbsolutePos(new BlockPos(MID + 14, 10, MID + 4)));
                    for (int x = MID - 26; x <= MID + 14; x++) for (int z = MID - 3; z <= MID + 4; z++) for (int y = 0; y <= 10; y++)
                        context.setBlockState(x, y, z, Blocks.STONE);
                    // The passage: floor at 6, feet at 7, roof at 9.
                    for (int x = MID - 24; x <= MID + 12; x++) for (int y = 7; y <= 8; y++) context.setBlockState(x, y, MID, Blocks.AIR);
                    // Beyond the wall at MID + 1, from one block west to twenty-two west, a pit eight deep: two cells off every
                    // stand west of the player, deeper than a safe drop; the player's own stand is clear of it within 1.6.
                    for (int x = MID - 22; x <= MID - 1; x++) for (int y = 1; y <= 8; y++) context.setBlockState(x, y, MID + 2, Blocks.AIR);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new BlockPos(MID, 7, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround()
                        && f.player().getBlockPos().equals(context.getAbsolutePos(new BlockPos(MID, 7, MID))), "Standing in the passage"))
                .createAndAdd(() -> {
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.BREAD, 4));
                    player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    player.setHealth(5);
                    player.getHungerManager().setFoodLevel(16);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(14000);
                    startX[0] = player.getX();
                    var z = context.spawnEntity(net.minecraft.entity.EntityType.ZOMBIE, new Vec3d(MID + 6.5, 7, MID + 0.5));
                    z.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    z.setPersistent();
                    z.setTarget(player);
                    var s = context.spawnEntity(net.minecraft.entity.EntityType.SKELETON, new Vec3d(MID + 10.5, 7, MID + 0.5));
                    skeleton[0] = s;
                    s.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    s.setPersistent();
                    s.setTarget(player);
                    since[0] = context.getTick();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(14000);
                    int now = (int) (context.getTick() - since[0]);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        steps.append(" @").append(now).append(' ').append(progress)
                                .append(String.format(java.util.Locale.ROOT, " (x %+.1f)", player.getX() - startX[0])).append(';');
                    }
                    boolean backingOff = progress.contains("Back off from ");
                    if (backingOff && backedOffAt[0] < 0) backedOffAt[0] = now;
                    if (!backingOff) stepFrom[0] = Double.NaN;
                    else if (Double.isNaN(stepFrom[0])) stepFrom[0] = player.getX();
                    else furthest[0] = Math.max(furthest[0], Math.abs(player.getX() - stepFrom[0]));
                    died[0] |= !player.isAlive();
                    context.assertTrue(now >= WATCH || died[0], "Watched " + WATCH + " ticks: " + now);
                })
                .createAndAdd(() -> {
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("Mixed: first back-off at {}, at most {} blocks along the passage in a back-off step; died {}; {} plan(s) held "
                                + "clear of edges with the skeleton among its hunters, {} with the zombie alone, {} fallback line(s), {} no-route line(s); its steps:{}", backedOffAt[0],
                                String.format(java.util.Locale.ROOT, "%.1f", furthest[0]), died[0], held.size(), heldMeleeOnly.size(), fallbacks.size(), noRoutes.size(), steps);
                    }
                    context.assertTrue(backedOffAt[0] >= 0, "A back-off tried; its steps:" + steps);
                    context.assertTrue(held.isEmpty(), "No back-off held clear of edges with a skeleton among its hunters: " + held);
                    context.assertTrue(furthest[0] >= AWAY, "A back-off took it " + AWAY + " blocks along the passage: "
                            + String.format(java.util.Locale.ROOT, "%.1f", furthest[0]) + "; " + noRoutes.size() + " no-route line(s); its steps:" + steps);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
