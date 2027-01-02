package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * In plain terms: a hungry player with no goal that saw food fall and finds none there looks about for five seconds and then goes on; it doesn't walk to the same
 * spot for the rest of the game.
 *
 * STAGED (F-25c4il): a level field of grass by day, no animal. The player has food 8, a stone sword and nothing to eat, and no goal; its base is its own work. One raw beef is let fall from
 * three blocks up; a walk to it is refused, as its cell is air; it is taken away as it comes to rest, as if another had it.
 * Good: no walk "To where it saw food fall" begins later than {@value #OVER} ticks after the beef is gone, and it lives.
 */
public final class NativeFallenFoodClockGameTests implements FabricGameTest {
    static final int OVER = 200, WATCHED = 800;
    private static final int HALF = 20, MID = 60;
    /** For a count: which of the forty starts, ten sides by four distances, and "off" for main's rule in the same build. */
    private static final int START = System.getenv("KINDRED_TEST_FOOD_START") == null ? 0 : Integer.parseInt(System.getenv("KINDRED_TEST_FOOD_START").trim());
    private static final boolean OFF = "off".equals(System.getenv("KINDRED_TEST_FOOD_CLOCK"));

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fallenFoodClock", tickLimit = WATCHED + 900)
    public void withNoGoalTheLookForFoodThatFellEnds(TestContext context) { play(context, "Nogoal", true); }

    /** The guard: the beef stays where it fell. It is eaten. */
    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fallenFoodThere", tickLimit = WATCHED + 900)
    public void withNoGoalFoodThatFellAndLiesThereIsEaten(TestContext context) { play(context, "Nogoaleats", false); }

    private static void play(TestContext context, String name, boolean gone) {
        PortalRunCampaign.huntKeepsTime = !OFF;
        FixtureGround.whenDone(context, () -> PortalRunCampaign.huntKeepsTime = true);
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCHED + 700);
        double angle = Math.toRadians(36 * (START % 10)), off = 3 + START / 10;
        int[] ticks = {0}, walks = {0}, lastWalk = {-1}, away = {-1}, waited = {0}, refused = {0};
        ItemEntity[] beef = {null};
        // Each walk as it is told ended: this label, by this player.
        var appender = new AbstractAppender("fallenFood" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name + " ") || !line.contains("native_goto")) return;
                if (line.contains("[To where it saw food fall]")) {
                    walks[0]++;
                    lastWalk[0] = ticks[0];
                } else if (line.contains("BLOCKED") && line.contains("[Pick up food]")) refused[0]++;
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
                .createAndAdd(() -> context.assertTrue(++waited[0] > 80, "Past its first ticks"))
                .createAndAdd(() -> {
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 10, MID));
                    NativeFoodStockGameTests.ground(context, context.getWorld(), o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    var player = f.player();
                    player.getInventory().clear();
                    NativeFoodStockGameTests.set(player, o);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getHungerManager().setFoodLevel(8);
                    player.getHungerManager().setSaturationLevel(0);
                    context.getWorld().setTimeOfDay(1000);
                    beef[0] = new ItemEntity(context.getWorld(), o.getX() + 0.5 + Math.cos(angle) * off, o.getY() + 3, o.getZ() + 0.5 + Math.sin(angle) * off, new ItemStack(Items.BEEF, 1), 0, 0, 0);
                    beef[0].setPickupDelay(40);
                    context.getWorld().spawnEntity(beef[0]);
                    FixtureGround.whenDone(context, beef[0]::discard);
                    // Work of its own (its base): food comes ahead of it, and no goal plans, which is the way into the look this asks about.
                    context.assertTrue(f.runtime.setPlaystyleMode(f.source, f.id, dev.kindred.core.progression.PlaystyleProfile.OPTIMAL_SURVIVAL) == 1, "Playing");
                    context.assertTrue(f.runtime.setBases(f.source, true) == 1, "Bases on");
                    if (f.runtime.nativeLifecycle(f.source, "resume", f.id) != 1) throw new GameTestException("Not resumed");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    int t = ++ticks[0];
                    var player = f.player();
                    if (player == null || !player.isAlive()) FixtureGround.failNow(context, "It died after " + t + " ticks");
                    if (gone && away[0] < 0 && beef[0].isOnGround()) {
                        away[0] = t;
                        beef[0].discard();
                    }
                    int food = player.getHungerManager().getFoodLevel();
                    var life = f.runtime.nativeActivityStatus(dev.kindred.core.Actor.console(), f.id);
                    String told = t + " ticks, its walk to the food refused " + refused[0] + " time(s), the food gone at " + away[0] + ", " + walks[0] + " walk(s) to where it fell, the last at " + lastWalk[0]
                            + ", food " + food + ", now " + life.work();
                    context.assertTrue(t >= WATCHED || !gone && food > 8, "Watching: " + told);
                    String verdict = gone ? walks[0] == 0 ? "NOT TESTED: it never went to where the food fell" : lastWalk[0] - away[0] > OVER ? "still walking there" : "ok" : food > 8 ? "ok" : "not eaten";
                    KindredMod.LOGGER.info("FALLEN FOOD {} (start " + START + ", rule " + (OFF ? "off" : "on") + ") {}: {}; {}", name, verdict.equals("ok") ? "held" : "FAILED", verdict, told);
                    if (!verdict.equals("ok")) FixtureGround.failNow(context, verdict + ": " + told);
                })
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
