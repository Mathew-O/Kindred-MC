package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * In plain terms: an AI player shut in a room it cannot dig out of, hungry with nothing to eat, does not climb about the
 * room for ever looking for a way out to the animals, its steps gaining no height.
 *
 * Technical: F-25c6j2 (found by CENSUS 2). SEEK_FOOD's "Climb out to look for animals" ({@code PortalRunCampaign.wayUp},
 * held by {@code heldClimb}) went "to the wall", "back the way it came" and "step up" with no height gained in a sealed
 * space: a stuck spell. STAGED as F-25c6j1's {@code NativeHungryCrossingGameTests} Starveling case: its lit portal in a
 * chamber sealed in obsidian that its stone pickaxes cannot dig, the stronghold goal, the kit stocked for the Nether but
 * for its food, food 6 and saturation 0; unlike that case the trip's gathering is not given up, so its food is due and
 * SEEK_FOOD is chosen. Each climb step of SEEK_FOOD is read from its skill's outcome line, with the height its body stood at. Passes if, once
 * the climb has been chosen, it is not chosen {@value #LOOP} times or more on end with no height gained over the highest
 * it had stood.
 */
public final class NativeClimbLoopGameTests implements FabricGameTest {
    /** How long it is watched. */
    private static final int WATCH = 2400;
    /** Climb steps on end with no height gained that make a loop. */
    private static final int LOOP = 10;
    private static final String CLIMB = "Climb out to look for animals";
    private static final Pattern OUTCOME = Pattern.compile("native_\\w+ (COMPLETED|BLOCKED|CANCELLED)[^\\[]*\\[(.*)\\]$");

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "climbLoopSealed", tickLimit = 4000)
    public void hungryInARoomItCannotDigOutOfItDoesNotClimbAboutForEver(TestContext context) {
        String name = "Shutin";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> climbs = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("climbLoop" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                // Each climb step's outcome, as its skill line gives it ("<name> native_goto COMPLETED [Climb out ...: to the wall]"),
                // with the height its body stood at then: the goal's own line is said only when its step's label changes.
                var m = OUTCOME.matcher(line);
                if (line.startsWith(name + " native_") && m.find() && m.group(2).startsWith(CLIMB)) {
                    var player = f.player();
                    climbs.add((player == null ? Integer.MIN_VALUE : player.getBlockY()) + " " + m.group(1) + " " + m.group(2));
                }
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        int[] ticks = {0};
        boolean[] logged = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // STAGED: the rock round its chamber, obsidian its stone pickaxes cannot dig, sealed over at Y 12.
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-3, 0, -3)), context.getAbsolutePos(new BlockPos(10, 16, 14)));
                    var rock = Blocks.OBSIDIAN.getDefaultState();
                    for (int x = -2; x <= 9; x++) for (int z = -2; z <= 13; z++) {
                        for (int y = 1; y <= 12; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), rock);
                        for (int y = 13; y <= 16; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                    }
                    // The chamber: litPortal opens Y 2 to 7 over the floor, x and z 0 to 7; the rock closes it in.
                    NativeStrongholdGameTests.litPortal(context);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    player.getInventory().setStack(3, ItemStack.EMPTY); // No food held.
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(6);
                    player.getHungerManager().setSaturationLevel(0f);
                })
                .createAndAdd(() -> FixtureGround.lightSettled(context, f.player().getBlockPos()))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    // Kept hungry, never starving to death: the case is the climb, not the hunger's damage.
                    var player = f.player();
                    if (player.getHealth() < 10) player.setHealth(10);
                    context.assertTrue(++ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    // The longest run of climb steps on end with no height gained over the highest it had stood.
                    int highest = Integer.MIN_VALUE, run = 0, longest = 0;
                    var kinds = new java.util.TreeMap<String, Integer>();
                    for (String line : climbs) {
                        String[] parts = line.split(" ", 3);
                        int y = Integer.parseInt(parts[0]);
                        String step = parts[2];
                        int colon = step.lastIndexOf(": ");
                        kinds.merge(parts[1] + " " + (colon < 0 ? step : step.substring(colon + 2).replaceAll("-?\\d+, -?\\d+, -?\\d+", "#")), 1, Integer::sum);
                        if (y > highest) { highest = y; run = 0; } else run++;
                        longest = Math.max(longest, run);
                    }
                    String done = climbs.size() + " climb steps; longest run with no height gained " + longest + "; highest y " + highest
                            + "; by kind " + kinds + "; last " + (climbs.isEmpty() ? "-" : climbs.getLast());
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{} climb loop (F-25c6j2 fixture): {}", name, done);
                    }
                    context.assertTrue(!climbs.isEmpty(), "SEEK_FOOD's climb chosen: " + done);
                    context.assertTrue(longest < LOOP, "Not climbing about with no height gained: " + done);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
