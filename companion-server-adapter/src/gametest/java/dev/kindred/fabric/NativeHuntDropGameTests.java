package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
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
 * In plain terms: an AI player out of food that kills an animal whose meat falls where it cannot walk does not keep
 * trying to walk to it; it lets that meat go and gets on.
 *
 * Technical: F-25c6j3. The stronghold trip's HUNT step ("Out of food; hunt an animal in sight") asked "Pick up food" of a
 * drop no walk reached, again and again: the walk refused, nothing set the drop aside, and the step ahead of the crossing
 * gave the same walk each pass (F-25c6j1's Famished, run 5 of its second build: a cow killed in its pen, the meat inside).
 * STAGED as {@code NativeStrongholdGameTests}' crossing: a lit portal on a stone floor, the stronghold goal, the kit stocked
 * for the Nether but for its food, food 10 (hungry enough to hunt, not so hungry that F-25c6j1's crossing hold is asked),
 * the trip's own gathering given up before it begins. STAGED: one raw beef, as a cow's kill can leave it, lying two cells
 * into a pocket one block high at its eyes' height, three blocks off, in plain sight through the pocket's mouth: no walk
 * stands in a cell one high, and from the mouth the beef is out of a pickup's reach. One beef is what F-25c6j1's run 7
 * left: the loose pickup passes it over (not a kept item, and not worth its detour: the diagnostic read keep false and
 * worth false at 1.7 to 2.7 blocks, while two or three beef were worth it), so the hunt's own pickup is the one asked.
 * Asserted, over {@value #WATCH} ticks: it asks "Pick up food" (not
 * vacuous), a set-aside line is said for the beef, and, given bread then (STAGED), it goes through to the Nether. On main it asks for the beef until
 * the watch ends.
 */
public final class NativeHuntDropGameTests implements FabricGameTest {
    /** How long the case is watched. */
    private static final int WATCH = 2400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "huntDropFenced", tickLimit = 3000)
    public void meatFallenWhereNoWalkGoesIsSetAsideAndTheTripGoesOn(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Penhunter";
        List<String> asides = new CopyOnWriteArrayList<>(), pickups = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("huntDrop" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " sets aside the drop") || line.startsWith(name + " sets aside the food drop")) asides.add(line);
                if (line.startsWith(name + " goal at") && line.endsWith("Pick up food")) pickups.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        int[] ticks = {0}, crossed = {-1};
        boolean[] hunted = {false}, fed = {false};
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
                    world.setTimeOfDay(1000);
                    // The pocket: stone over x 5 to 7, z 5 to 7, y 2 to 4, and a mouth one high at y 3 along z 6 from x 5 to 6.
                    for (int x = 5; x <= 7; x++) for (int z = 5; z <= 7; z++) for (int y = 2; y <= 4; y++) {
                        boolean mouth = y == 3 && z == 6 && x <= 6;
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), (mouth ? Blocks.AIR : Blocks.STONE).getDefaultState());
                    }
                    BlockPos lies = context.getAbsolutePos(new BlockPos(6, 3, 6));
                    world.spawnEntity(new net.minecraft.entity.ItemEntity(world, lies.getX() + 0.5, lies.getY(), lies.getZ() + 0.5,
                            new ItemStack(net.minecraft.item.Items.BEEF, 1), 0, 0, 0));
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 6));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 90, 0);
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(3, ItemStack.EMPTY);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0f);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering given up before it began, as F-25c6j1's cases have it, so its next step
                    // after the hunt is going through.
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (progress.endsWith("Pick up food")) hunted[0] = true;
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    // STAGED: the meat set aside, it is given bread: with nothing to eat its crossing is held (F-25c4ea1), and the case is about the meat.
                    if (!fed[0] && !asides.isEmpty()) {
                        fed[0] = true;
                        player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.BREAD, 8));
                    }
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) crossed[0] = ticks[0];
                    context.assertTrue(crossed[0] >= 0 || ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    summary[0] = "crossed at " + crossed[0] + "; hunted " + hunted[0] + "; " + pickups.size() + " pick-up step(s); set aside "
                            + asides + "; its steps:" + trail;
                    KindredMod.LOGGER.info("Hunt-drop fixture: {}", GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    String done = GameTestMessages.cap(summary[0]);
                    context.assertTrue(hunted[0], "It asked for the beef: " + done);
                    context.assertTrue(!asides.isEmpty(), "The meat no walk reaches set aside: " + done);
                    context.assertTrue(crossed[0] >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
