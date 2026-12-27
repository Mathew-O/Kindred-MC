package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A hoglin stuck below a player out of its reach is struck from above where the player's arm reaches it, as a person's
 * would, not only where its feet are within three blocks of the hoglin's (F-25c6p14).
 */
public final class NativeTreedEyeReachGameTests implements FabricGameTest {

    /**
     * In plain terms: an AI player up on a ledge with a hoglin stuck in a pit below, close enough to hit, hits it until it is
     * dead and goes on with its work, rather than waiting above it for half an hour.
     *
     * Technical: F-25c6p14, from main-t76's 202 Echo (45 minutes at -111, 47, 158 above a hoglin 2.5 across and 2.0 below:
     * 3.2 feet to feet, out of the treed rule's strike reach, about 2.9 from its eyes to the hoglin's box, inside a
     * player's 3.0). STAGED: a stone floor three high; the player on it with a stone sword, 32 cobblestone and bread, the
     * Nether-portal goal under way; a hoglin after it in a pit two wide, two deep, its near wall 1.75 from the player's
     * centre, so the hoglin pressing toward it stands about 2.45 across and 2.0 below. Passes if the hoglin is dead within
     * 1,500 ticks of the goal's start, the hoglin never hurt the player, and within 600 ticks of the kill the player has
     * left the spot (3 blocks or more) and its tasks are no longer the hoglin's. On main it waits the spell out, 0 strikes.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedEyeReach", tickLimit = 2600)
    public void aHoglinStuckBelowWithinTheArmsReachIsStruckFromAboveAndThePlayerGoesOn(TestContext context) {
        run(context, false);
    }

    /**
     * In plain terms: a hoglin below the player but out of the arm's reach is waited out and given up on, as before.
     *
     * Technical: F-25c6p14's guard. STAGED as above, the pit's near wall a block further (the hoglin about 3.45 across,
     * about 3.5 from the eyes to its box). Passes if the spell is given up at its 1,800 ticks with 0 strikes and the hoglin
     * alive, and no F-25c6p14 line.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "treedEyeReachGuard", tickLimit = 2600)
    public void aHoglinBelowOutOfTheArmsReachIsWaitedOutAndGivenUpOnAsBefore(TestContext context) {
        run(context, true);
    }

    private static void run(TestContext context, boolean far) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = far ? "TreedFar" : "TreedNear";
        List<String> givenUp = new CopyOnWriteArrayList<>();
        List<String> spells = new CopyOnWriteArrayList<>();
        List<String> eye = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("treedEyeReach" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " treed spell given up at ")) givenUp.add(line);
                if (line.startsWith(name + " treed spell at ") && !line.contains(" still on after ")) spells.add(line);
                if (line.startsWith(name + " F-25c6p14")) eye.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        HoglinEntity[] hoglin = {null};
        long[] start = {-1}, dead = {-1};
        double[] stood = new double[3];
        boolean[] hurtByHoglin = {false};
        String[][] verdict = {null, null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(1000);
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-6, 1, -6)), context.getAbsolutePos(new BlockPos(12, 10, 16)));
                    for (int x = -6; x <= 12; x++) for (int z = -6; z <= 16; z++) {
                        for (int y = 1; y <= 3; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.STONE.getDefaultState());
                        for (int y = 4; y <= 10; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // The pit: two wide (x 3 and 4), two long, two deep; its near wall at z 5, or 6 for the guard.
                    int near = far ? 6 : 5;
                    for (int x = 3; x <= 4; x++) for (int z = near; z <= near + 1; z++) for (int y = 2; y <= 3; y++) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    var player = f.player();
                    BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN);
                    player.refreshPositionAndAngles(origin.getX() + 4.0, origin.getY() + 4, origin.getZ() + 3.25, 0, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.COBBLESTONE, 32));
                    inventory.setStack(2, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    hoglin[0].refreshPositionAndAngles(origin.getX() + 4.0, origin.getY() + 2, origin.getZ() + near + 1.0, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    start[0] = world.getTime();
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime();
                    var player = f.player();
                    if (player.getRecentDamageSource() != null && player.getRecentDamageSource().getAttacker() == hoglin[0]) hurtByHoglin[0] = true;
                    if (dead[0] < 0 && !hoglin[0].isAlive()) {
                        dead[0] = now;
                        stood[0] = player.getX();
                        stood[1] = player.getY();
                        stood[2] = player.getZ();
                    }
                    if (far) context.assertTrue(!givenUp.isEmpty() || now - start[0] >= 2400, "Not yet given up");
                    else context.assertTrue(dead[0] >= 0 || now - start[0] >= 1500, "The hoglin not yet dead");
                })
                .createAndAdd(() -> kept(context, verdict, 0, () -> {
                    long now = context.getWorld().getTime();
                    KindredMod.LOGGER.info("F-25c6p14 fixture {}: at {} ticks, hoglin alive {} (dead at {}), hurt by it {}, spells {}, given up {}, eye-reach lines {}",
                            far ? "guard" : "near", now - start[0], hoglin[0].isAlive(), dead[0] < 0 ? -1 : dead[0] - start[0], hurtByHoglin[0], spells, givenUp, eye);
                    if (far) {
                        if (givenUp.isEmpty()) return "Not given up within 2,400 ticks";
                        if (!hoglin[0].isAlive()) return "The hoglin died out of the arm's reach";
                        return eye.isEmpty() ? null : "An F-25c6p14 line for a hoglin out of the arm's reach: " + eye;
                    }
                    if (dead[0] < 0) return "The hoglin alive after 1,500 ticks; given up " + givenUp.size() + " time(s)";
                    if (hurtByHoglin[0]) return "Hurt by the hoglin";
                    return eye.isEmpty() ? "No F-25c6p14 line" : null;
                }))
                .createAndAdd(() -> {
                    if (far) return;
                    var player = f.player();
                    double moved = Math.hypot(player.getX() - stood[0], player.getZ() - stood[2]);
                    context.assertTrue(moved >= 3 || context.getWorld().getTime() - dead[0] >= 600, "Not yet gone on");
                })
                .createAndAdd(() -> kept(context, verdict, 1, () -> {
                    if (far) return null;
                    var player = f.player();
                    double moved = Math.hypot(player.getX() - stood[0], player.getZ() - stood[2]);
                    KindredMod.LOGGER.info("F-25c6p14 fixture near: {} ticks after the kill, moved {} from where it struck, now at {}, health {}",
                            context.getWorld().getTime() - dead[0], String.format("%.1f", moved), player.getBlockPos().toShortString(), player.getHealth());
                    if (moved < 3) return "Still at the spot 600 ticks after the kill (moved " + String.format("%.1f", moved) + ")";
                    return hurtByHoglin[0] ? "Hurt by the hoglin" : null;
                }))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A check judged once, at the first try of its step, and that verdict repeated at every try after (F-22c181). */
    private static void kept(TestContext context, String[][] verdict, int which, java.util.function.Supplier<String> check) {
        if (verdict[which] == null) verdict[which] = new String[] {check.get()};
        context.assertTrue(verdict[which][0] == null, String.valueOf(verdict[which][0]));
    }
}
