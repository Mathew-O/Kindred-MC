package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
 * In plain terms: an AI player about to step through a portal into the Nether while hungry, with nothing to eat, gets
 * food first; with food in hand it eats and goes; well fed it goes at once; and with no food to be had it does not wait
 * at the portal for ever.
 *
 * Technical: F-25c6j. In E-40's consoles three of seven crossings to the Nether began at food 6 or less or saturation 0,
 * none was seen to eat after, and all three died within five minutes over there (e40c6 202 Sol at food 6, saturation 0,
 * slain by a hoglin 23 s after). STAGED as {@code NativeStrongholdGameTests}' crossing: a lit portal on a stone floor, the
 * stronghold goal, the kit stocked for the Nether but for its food; the player's food and saturation set, and a cow in a
 * pen beside the floor where the case has one; the trip's own gathering given up before it begins (STAGED, as e40c6 202
 * Sol's had given up: "nothing more for the Nether trip to be had here"), so the next thing is going through. A crossing is read where the player's world turns to the Nether: its food,
 * saturation and the food it holds then.
 */
public final class NativeHungryCrossingGameTests implements FabricGameTest {
    /** How long a case is watched for its crossing. */
    private static final int WATCH = 2400, WATCH_LONG = 4800;
    /** The ground: an open stone floor; the portal in a roofed chamber with a cow penned on the surface above; sealed. */
    private static final int OPEN = 0, BURIED = 1, SEALED = 2;

    /**
     * Hungry, nothing to eat, below ground with its portal and the only animal on the surface above, out of sight (as
     * e40c6 202 Sol was, at Y -14 by its cast portal): it gets food before going through. On main it goes at food 6: its
     * own out-of-food hunt takes only an animal in sight.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingCow", tickLimit = 6000)
    public void hungryWithNothingToEatItGetsFoodBeforeGoingThrough(TestContext context) {
        run(context, "Famished", 6, 0f, 0, BURIED, WATCH_LONG, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH_LONG + " ticks: " + done);
            context.assertTrue(food > 6 || held > 0, "Not through hungry with nothing to eat: food " + food + ", " + held + " food held; " + done);
            context.assertTrue(!holds.isEmpty(), "Its crossing held for food: " + done);
        });
    }

    /** Hungry with food held: it eats, then goes through, as on main. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingHeld", tickLimit = 3000)
    public void hungryWithFoodHeldItEatsThenGoesThrough(TestContext context) {
        run(context, "Provisioned", 6, 0f, 8, OPEN, WATCH, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(food > 6, "Ate before going through: food " + food + "; " + done);
            context.assertTrue(holds.isEmpty(), "No crossing held with food in hand: " + holds);
        });
    }

    /** Fed: through at once, with nothing to eat and no crossing held. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingFed", tickLimit = 3000)
    public void wellFedWithNothingToEatItGoesThroughAtOnce(TestContext context) {
        run(context, "Sated", 20, 5f, 0, OPEN, WATCH, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0 && crossed <= 600, "Through to the Nether at once, within 600 ticks: " + crossed + "; " + done);
            context.assertTrue(holds.isEmpty(), "No crossing held well fed: " + holds);
        });
    }

    /**
     * Hungry, nothing to eat and none to be had (its chamber sealed in obsidian its stone pickaxes cannot dig): the hold
     * gives up and it goes through, rather than wait at the portal.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingNone", tickLimit = 3000)
    public void hungryWithNoFoodToBeHadItGivesUpAndGoesThrough(TestContext context) {
        run(context, "Starveling", 6, 0f, 0, SEALED, WATCH, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks, the hold given up: " + done);
            // Through because the hold gave up, not carried into the portal before it was decided (F-25c6j1): on the
            // parked attempt a climb step carried it into the portal block and the in-portal wait took it across.
            context.assertTrue(holds.stream().anyMatch(line -> line.contains("crossing held: given up")), "Its hold given up before it went through: " + holds + "; " + done);
        });
    }

    interface Check {
        void check(int crossed, int food, int held, List<String> holds, String done);
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, Check check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> holds = new CopyOnWriteArrayList<>(), steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("hungryCrossing" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " crossing held")) holds.add(line);
                if (line.startsWith(name + " steps through the portal")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        int[] ticks = {0}, crossed = {-1}, atFood = {-1}, atHeld = {-1};
        boolean[] logged = {false};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    if (ground != OPEN) {
                        // The rock round its chamber: stone under a grass surface at Y 12, or obsidian, sealed.
                        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-3, 0, -3)), context.getAbsolutePos(new BlockPos(10, 16, 14)));
                        var rock = (ground == SEALED ? Blocks.OBSIDIAN : Blocks.STONE).getDefaultState();
                        for (int x = -2; x <= 9; x++) for (int z = -2; z <= 13; z++) {
                            for (int y = 1; y <= 11; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), rock);
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 12, z)), (ground == SEALED ? Blocks.OBSIDIAN : Blocks.GRASS_BLOCK).getDefaultState());
                            for (int y = 13; y <= 16; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                        }
                    }
                    NativeStrongholdGameTests.litPortal(context);
                    // The chamber's roof: litPortal opens Y 2 to 7 over the floor; the rock above it closes it in.
                    world.setTimeOfDay(1000);
                    if (ground == BURIED) {
                        // A pen of fences on the surface above, the cow in it: out of sight of the chamber.
                        for (int x = -1; x <= 8; x++) {
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 13, 7)), Blocks.OAK_FENCE.getDefaultState());
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 13, 12)), Blocks.OAK_FENCE.getDefaultState());
                        }
                        for (int z = 8; z <= 11; z++) {
                            world.setBlockState(context.getAbsolutePos(new BlockPos(-1, 13, z)), Blocks.OAK_FENCE.getDefaultState());
                            world.setBlockState(context.getAbsolutePos(new BlockPos(8, 13, z)), Blocks.OAK_FENCE.getDefaultState());
                        }
                        var animal = context.spawnEntity(EntityType.COW, new BlockPos(4, 13, 10));
                        animal.setPersistent();
                    }
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    // The trip's food as the case has it: none, or a few bread.
                    player.getInventory().setStack(3, bread > 0 ? new ItemStack(Items.BREAD, bread) : ItemStack.EMPTY);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(food);
                    player.getHungerManager().setSaturationLevel(saturation);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering given up before it began, as e40c6 202 Sol's was ("nothing more for the
                    // Nether trip to be had here; goes on without ... 12 food"), so the next thing is going through.
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(" (food ").append(player.getHungerManager().getFoodLevel()).append(");");
                    }
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) {
                        crossed[0] = ticks[0];
                        atFood[0] = player.getHungerManager().getFoodLevel();
                        String held = PortalRunCampaign.foodHeld(player);
                        atHeld[0] = held.equals("none") ? 0 : held.split(",").length;
                    }
                    context.assertTrue(crossed[0] >= 0 || ticks[0] >= watch, "Watching for the crossing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    String done = "crossed at " + crossed[0] + ", food " + atFood[0] + ", " + atHeld[0] + " food kind(s) held; " + holds.size()
                            + " hold line(s) " + (holds.isEmpty() ? "" : holds.getFirst()) + "; step lines " + steps + "; its steps:" + trail;
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{}: {}", name, done);
                    }
                    check.check(crossed[0], atFood[0], atHeld[0], holds, done);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
