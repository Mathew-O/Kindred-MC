package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a GameTest: a player struck twice in a second for seven health in all has it said once in the console, with what
 * struck it and what it sees; two such blows six seconds apart are not said.
 *
 * Technical: E-40t's diagnostic line, log only. STAGED on open stone at noon, with a zombie that has no mind four blocks off, given
 * as the attacker; the player has no goal and no armour. The two blows are vanilla's own damage, eleven ticks apart and then 120.
 */
public final class NativeHurtFastLogGameTests implements FabricGameTest {
    private static final int MID = 16;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hurtFastLog", tickLimit = 700)
    public void sevenLostInTwoBlowsIsSaidOnceAndTwoFarApartAreNot(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        var server = context.getWorld().getServer();
        var difficulty = server.getSaveProperties().getDifficulty();
        FixtureGround.whenDone(context, () -> server.setDifficulty(difficulty, true));
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        String name = "Smarted";
        List<String> lines = new CopyOnWriteArrayList<>();
        var by = new net.minecraft.entity.mob.ZombieEntity[1];
        long[] since = new long[1];
        var appender = new AbstractAppender("hurtFastLog", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " hurt fast: ")) lines.add(line);
            }
        };
        // On the root's config, so the Kindred logger's own console output is left as it is.
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    // Its field, past its plot: kept, and put back as the test ends (F-22c75b).
                    FixtureGround.keep(context, context.getAbsolutePos(new net.minecraft.util.math.BlockPos(MID - 12, 0, MID - 12)),
                            context.getAbsolutePos(new net.minecraft.util.math.BlockPos(MID + 12, 8, MID + 12)));
                    for (int x = MID - 12; x <= MID + 12; x++) for (int z = MID - 12; z <= MID + 12; z++) {
                        context.setBlockState(x, 0, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, Blocks.STONE);
                        for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var at = context.getAbsolutePos(new net.minecraft.util.math.BlockPos(MID, 2, MID));
                    f.player().refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                    f.player().setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing on the ground"))
                .createAndAdd(() -> {
                    var player = f.player();
                    player.getInventory().clear();
                    player.setHealth(20);
                    context.getWorld().setTimeOfDay(6000);
                    var zombie = EntityType.ZOMBIE.create(context.getWorld());
                    zombie.setAiDisabled(true);
                    zombie.setPersistent();
                    zombie.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ() + 4, 180, 0);
                    context.getWorld().spawnEntity(zombie);
                    by[0] = zombie;
                })
                // Its own step: one that fails is tried again each tick (a player just in cannot be hurt yet), and the zombie is made once.
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.damage(player.getDamageSources().mobAttack(by[0]), 3.5f), "The first of two blows lands");
                    context.assertTrue(lines.isEmpty(), "Nothing said at 3.5: " + lines);
                    since[0] = context.getWorld().getTime();
                })
                // Eleven ticks: past the half second in which a second blow takes only what it has over the first.
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - since[0] >= 11, "Eleven ticks on"))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.damage(player.getDamageSources().mobAttack(by[0]), 3.5f), "The second lands");
                    context.assertTrue(lines.size() == 1, "Said once: " + lines);
                    String line = lines.get(0);
                    for (String part : List.of("hurt fast: 7.0 in ", "2 hit(s), by zombie 7.0; health ", "sees {zombie=1}", "0 of 4 sides shut", " in overworld; doing ", "(E-40t)"))
                        context.assertTrue(line.contains(part), "The line has \"" + part + "\": " + line);
                    KindredMod.LOGGER.info("{}: {}", name, line);
                    player.setHealth(20);
                    since[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - since[0] >= 120, "Six seconds on"))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.damage(player.getDamageSources().mobAttack(by[0]), 3.5f), "A third blow lands");
                    since[0] = context.getWorld().getTime();
                })
                .createAndAdd(() -> context.assertTrue(context.getWorld().getTime() - since[0] >= 120, "Six seconds on again"))
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player.damage(player.getDamageSources().mobAttack(by[0]), 3.5f), "A fourth lands");
                    context.assertTrue(lines.size() == 1, "Two blows six seconds apart are not said: " + lines);
                    by[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
