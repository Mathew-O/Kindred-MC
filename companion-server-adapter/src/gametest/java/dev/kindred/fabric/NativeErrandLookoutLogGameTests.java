package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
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
 * In plain terms: the log lines of a player hurt and out of food say once when it first sees a mob, once when that mob first
 * hurts it, and once how its errand ended (F-25c4ey1).
 *
 * Technical: F-25c4ey1's lines, log only. STAGED on open grass at day: the player at 6 health and food 10 with a sword and nothing
 * to eat, on its own goal; a husk without a mind {@value #OFF} blocks off in plain sight. Once it is told as seen, a blow of
 * vanilla's own damage with the husk as the attacker, two more, then its food raised as if it had eaten.
 */
public final class NativeErrandLookoutLogGameTests implements FabricGameTest {
    private static final int MID = 60, HALF = 40, OFF = 12;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "errandLookoutLog", tickLimit = 1200)
    public void aMobIsToldOnceAsSeenAndOnceAsItHurtsAndTheErrandAsItEnds(TestContext context) {
        String name = "Lookout";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = new CopyOnWriteArrayList<>();
        HuskEntity[] husk = {null};
        long[] since = {0};
        int[] blows = {0};
        var appender = new AbstractAppender("errandLookoutLog", null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name) && line.contains("(F-25c4ey1)")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    NativeFoodStockGameTests.ground(context, world, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    world.setTimeOfDay(1000);
                    NativeFoodStockGameTests.set(f.player(), o);
                    f.player().getInventory().clear();
                    f.player().getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    f.player().getHungerManager().setFoodLevel(10);
                    f.player().getHungerManager().setSaturationLevel(0);
                    f.player().setHealth(6);
                    husk[0] = EntityType.HUSK.create(world);
                    husk[0].setAiDisabled(true);
                    husk[0].setPersistent();
                    husk[0].refreshPositionAndAngles(o.getX() + OFF + 0.5, o.getY(), o.getZ() + 0.5, 90, 0);
                    world.spawnEntity(husk[0]);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.assertTrue(lines.size() == 1, "The husk told as seen: " + lines);
                    for (String part : List.of("first sees a husk, ", " off, not after it; health 6.0, food 10; ")) {
                        context.assertTrue(lines.get(0).contains(part), "The line has \"" + part + "\": " + lines);
                    }
                    since[0] = context.getWorld().getTime();
                })
                // Three blows eleven ticks apart, past the half second in which a second takes nothing: told at the first alone.
                .createAndAdd(() -> {
                    long now = context.getWorld().getTime();
                    if (now - since[0] >= 11 && blows[0] < 3) {
                        f.player().setHealth(6);
                        if (f.player().damage(f.player().getDamageSources().mobAttack(husk[0]), 1)) blows[0]++;
                        since[0] = now;
                    }
                    context.assertTrue(blows[0] >= 3 && now - since[0] >= 11, "Three blows: " + blows[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(lines.size() == 2 && lines.get(1).contains("first hurt by a husk, ") && lines.get(1).contains(" ticks after it was first seen, "),
                            "The first blow told, and once: " + lines);
                    f.player().getHungerManager().setFoodLevel(16);
                })
                .createAndAdd(() -> context.assertTrue(lines.size() == 3, "The errand's end told: " + lines))
                .createAndAdd(() -> {
                    context.assertTrue(lines.get(2).contains(": ate; mobs seen 1, hurt by 1"), "How it ended: " + lines);
                    KindredMod.LOGGER.info("Errand lookout fixture: {}", lines);
                    husk[0].discard();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
