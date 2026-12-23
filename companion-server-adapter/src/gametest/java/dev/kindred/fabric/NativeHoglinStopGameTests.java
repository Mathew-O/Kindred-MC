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
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt AI player climbing out of a hoglin's reach, stopped because the hoglin is on it and has to be
 * fought, then fights it, rather than turn its back and walk off.
 *
 * Technical: F-25c6i5, STAGED from e40c12 on 202, Kindred's death at tick 212013 (main 6927f5d8): armour 0, no shield, a
 * stone sword and dirt, health {@value #HEALTH}, food {@value #FOOD}; a retreat step ("Take cover from hoglin", the hoglin
 * {@value #OFF} off), "Out of the hoglin's reach: pillar up", stopped "The hoglin is on it; fight back", then "Back off from
 * hoglin", slain within the second. Sol's at tick 243424 went the same way ("Back off from piglin" done, pillar up, the
 * stop, a back-off). Staged: that kit and health in a walled room with {@value #BACK} cells behind it, the hoglin {@value #OFF} off as recorded, after the
 * player, behind a screen that hides it at first, so that the first decision is a retreat, as theirs was; and, as the
 * first block of its climb is down (the recorded climb had one block done), the hoglin set {@value #ON_IT} off it on the
 * floor: how far off it was at the recorded stop is not logged, only that it was within 4. Nothing else is set after that. The two other mobs near Kindred (piglins) are left out.
 *
 * HOGLIN STOP fails when the first decision after such a stop below six health is not a fight. A STAGING ERROR when no such
 * stop comes, or the player dies first, within {@value #WATCH} ticks. Told and not judged: the ticks lived after the stop
 * (watched {@value #AFTER} more), and whether it died.
 */
public final class NativeHoglinStopGameTests implements FabricGameTest {
    static final float HEALTH = 3.5f;
    static final int FOOD = 9, WATCH = 300, AFTER = 200, MID = 60;
    /** The room: this far either side of the player, behind it, and ahead to the hoglin and past it. */
    static final int WIDE = 6, BACK = 4, AHEAD = 12;
    /** How far off the hoglin is set as the climb's first block is down: within HOGLIN_CLOSE (4), where the stop is given. */
    static final double ON_IT = 3.0;
    static final double OFF = 6.4;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hoglinStop", tickLimit = 1600)
    public void badlyHurtAndStoppedFromClimbingToFightTheHoglinItFightsIt(TestContext context) {
        String name = "Hogstop";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        List<String> steps = new CopyOnWriteArrayList<>(), deaths = new CopyOnWriteArrayList<>();
        String[] stop = {null}, next = {null}, end = {null}, verdict = {null};
        var appender = new AbstractAppender("hoglinStop" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith("F-25c6i5: " + name + " way up stopped") && stop[0] == null) stop[0] = line.substring(10);
                if (line.startsWith("F-25c6i5: " + name + " next decision") && next[0] == null) next[0] = line.substring(10);
                if (line.startsWith(name + " died at ")) deaths.add(line);
                if (line.startsWith(name + " goal at ") && steps.size() < 40) steps.add(line.substring(line.indexOf(": ") + 2));
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        HoglinEntity[] hoglin = new HoglinEntity[1];
        double[] floor = {0};
        long[] start = {-1}, stopped = {-1}, onIt = {-1};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(MID - WIDE - 1, -1, MID - BACK - 1)), context.getAbsolutePos(new BlockPos(MID + WIDE + 1, 9, MID + AHEAD + 1)));
                    for (int x = MID - WIDE - 1; x <= MID + WIDE + 1; x++) for (int z = MID - BACK - 1; z <= MID + AHEAD + 1; z++) {
                        // Solid stone under the floor: the harness leaves air under a plot.
                        for (int y = -1; y <= 0; y++) context.setBlockState(x, y, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, Blocks.NETHERRACK);
                        boolean wall = x < MID - WIDE || x > MID + WIDE || z < MID - BACK || z > MID + AHEAD;
                        for (int y = 2; y <= 9; y++) context.setBlockState(x, y, z, wall ? Blocks.NETHERRACK : Blocks.AIR);
                    }
                    // The screen that hides the hoglin at first: three across, three high, half way to it.
                    for (int x = MID - 1; x <= MID + 1; x++) for (int y = 2; y <= 4; y++) context.setBlockState(x, y, MID + 3, Blocks.NETHERRACK);
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    BlockPos at = context.getAbsolutePos(new BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    f.player().setVelocity(Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().age > 80, "Standing, past the join's grace"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(6000);
                    var player = f.player();
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    inventory.setStack(1, new ItemStack(Items.DIRT, 32));
                    inventory.selectedSlot = 1;
                    player.setHealth(HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    hoglin[0] = EntityType.HOGLIN.create(world);
                    hoglin[0].refreshPositionAndAngles(player.getX(), player.getY(), player.getZ() + OFF, 180, 0);
                    hoglin[0].setImmuneToZombification(true); // Out of the Nether it would turn into a zoglin.
                    hoglin[0].setPersistent();
                    world.spawnEntity(hoglin[0]);
                    hoglin[0].getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.ATTACK_TARGET, player);
                    floor[0] = player.getY();
                    start[0] = world.getTime();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime() - start[0];
                    if (stop[0] != null && stopped[0] < 0) stopped[0] = now;
                    // STAGED: the hoglin on it as the climb's first block is down, its own retreat just before. How soon it
                    // comes round the screen is a race the climb mostly wins; the recorded player was caught there.
                    var climber = f.player();
                    if (onIt[0] < 0 && deaths.isEmpty() && climber.isOnGround() && climber.getY() >= floor[0] + 0.9 && steps.stream().anyMatch(l -> l.contains("pillar up"))) {
                        onIt[0] = now;
                        double dx = context.getAbsolutePos(new BlockPos(MID, 2, MID)).getX() + 0.5 - climber.getX(), dz = 1.0;
                        double along = Math.max(1.0E-3, Math.sqrt(dx * dx + dz * dz));
                        hoglin[0].refreshPositionAndAngles(climber.getX() + dx / along * ON_IT, floor[0], climber.getZ() + dz / along * ON_IT, 180, 0);
                        hoglin[0].setVelocity(Vec3d.ZERO);
                    }
                    boolean over = !deaths.isEmpty() || !hoglin[0].isAlive() || (stopped[0] < 0 ? now >= WATCH : now - stopped[0] >= AFTER);
                    if (end[0] == null && over) {
                        end[0] = String.format(java.util.Locale.ROOT, "%s at tick %d, the hoglin on it at %d, %s; hoglin %s; %s; %s; steps %s", deaths.isEmpty() ? "lived" : "died", now, onIt[0],
                                stopped[0] < 0 ? "never stopped" : (now - stopped[0]) + " after the stop", hoglin[0].isAlive() ? "alive" : "dead", stop[0], next[0], steps);
                        KindredMod.LOGGER.info("Hoglin stop fixture ({}): {}", name, end[0]);
                    }
                    context.assertTrue(end[0] != null, "Watching: " + now);
                    // Judged once, at the watch's end: the run goes on while a failed step is asked again, and a stop after it is no part of it.
                    if (verdict[0] == null) {
                        String failure = stop[0] == null || next[0] == null ? "STAGING ERROR: no way up stopped for the hoglin and decided on after"
                                : stop[0].contains("at six health or more") ? "STAGING ERROR: not badly hurt at the stop"
                                : !next[0].contains("after that stop: Fight hoglin") ? "Stopped to fight the hoglin, it did not" : "";
                        verdict[0] = failure.isEmpty() ? "" : GameTestMessages.cap(failure + ": " + end[0]);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    if (hoglin[0].isAlive()) hoglin[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
