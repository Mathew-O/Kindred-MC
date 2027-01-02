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
 * stronghold goal, the kit stocked for the Nether but for its food; the player's food and saturation set, and, where the
 * case has them, rock round the portal's chamber with the player's own stair up to the surface and a cow loose up top; the
 * trip's own gathering given up before it begins (STAGED, as e40c6 202 Sol's had given up: "nothing more for the Nether
 * trip to be had here"), so the next thing is going through. A crossing is read where the player's world turns to the
 * Nether: its food, saturation and the food it holds then. A cow behind fences is no case of "in sight, out of reach":
 * the hunt's made way digs through them (F-25c6j4's evidence).
 */
public final class NativeHungryCrossingGameTests implements FabricGameTest {
    /** How long a case is watched for its crossing. */
    private static final int WATCH = 2400, WATCH_LONG = 4800;
    /** The ground: an open stone floor; sealed in obsidian; the portal in a chamber with its own stair up, no animal; the same with a cow loose up top. */
    private static final int OPEN = 0, SEALED = 2, SHAFT = 3, FORAGE = 4;
    /** The last and the sealed one, the player set down at its portal's foot (F-25c6j2a). */
    private static final int FORAGE_AT_FOOT = 5, SEALED_AT_FOOT = 6;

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

    /**
     * Forager (F-25c6j1). Hungry (food 6, saturation 0), nothing to eat, below ground by its portal in a chamber with its own
     * stair up to the surface; one cow loose on the open grass up top, no barrier between the stair's top and it, within 16
     * of the stair's top and out of sight from the chamber; the surface fenced round its edge only, on a rim of whole blocks (F-22c170), so the cow stays on it.
     * Criterion, fixed before any run (its commit is named in F-25c6j1's evidence): through to the Nether within
     * {@value #WATCH_LONG} ticks with food over 6, and its crossing held for food (a hold line). On main it goes through at
     * food 6, its own out-of-food hunt taking only an animal in sight.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingForager", tickLimit = 6000)
    public void hungryWithAnAnimalUpItsStairItEatsBeforeGoingThrough(TestContext context) {
        run(context, "Forager", 6, 0f, 0, FORAGE, WATCH_LONG, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH_LONG + " ticks: " + done);
            context.assertTrue(food > 6, "Ate before going through: food " + food + "; " + done);
            context.assertTrue(!holds.isEmpty(), "Its crossing held for food: " + done);
        });
    }

    /**
     * Doorstep (F-25c6j2a). As Forager, but it starts at its portal's foot, (3, 2, 4) on the plot, where Forager wanders in about one
     * play in eighty: up on the bottom row of its own portal's frame every step of its climb out was refused, till its look for food
     * gave up after 600 ticks and it went through at food 6. Criterion, fixed before any run of it here: Forager's own. Main is
     * expected to fail at least 7 of 10 (10 of 10 at 2fc0e752); the branch passes at least 19 of 20, and 40 of 40 to join CI.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingDoorstep", tickLimit = 6000)
    public void hungryAtItsPortalsFootItStillClimbsOutAndEats(TestContext context) {
        run(context, "Doorstep", 6, 0f, 0, FORAGE_AT_FOOT, WATCH_LONG, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH_LONG + " ticks: " + done);
            context.assertTrue(food > 6, "Ate before going through: food " + food + "; " + done);
            context.assertTrue(!holds.isEmpty(), "Its crossing held for food: " + done);
        });
    }

    /**
     * Shutin (F-25c6j2a's guard). As Starveling, sealed in with nothing to climb for, but at its portal's foot: its hold gives up
     * and it goes through, as Starveling does. Criterion, fixed before any run: Starveling's own, on both sides, main at least 9 of 10.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingShutin", tickLimit = 3000)
    public void hungryAtItsPortalsFootWithNothingToClimbForItGoesThrough(TestContext context) {
        run(context, "Shutin", 6, 0f, 0, SEALED_AT_FOOT, WATCH, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(holds.stream().anyMatch(line -> line.contains("crossing held: given up")), "Its hold given up before it went through: " + holds + "; " + done);
        });
    }

    /** How far round its plot a portal is looked for: past what a player sees from its start. */
    private static final int STRAY_WITHIN = 48;

    /**
     * Any portal standing round the plot before the case lights its own, taken away until it ends (F-22c171). Provisioned
     * once saw one at the edge of the plot of the case before it, ahead of its own, and spent its watch on the way to it.
     * Where each stood and on what is logged, since how it came there is not known. Its own is lit after this, and one
     * test runs at a time here, so no live test's portal is touched.
     */
    private static void strayPortalsTakenAway(TestContext context, String name) {
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
        world.getPointOfInterestStorage().getInSquare(t -> t.matchesKey(net.minecraft.world.poi.PointOfInterestTypes.NETHER_PORTAL), at, STRAY_WITHIN,
                net.minecraft.world.poi.PointOfInterestStorage.OccupationStatus.ANY).forEach(poi -> {
            BlockPos cell = poi.getPos();
            KindredMod.LOGGER.info("STRAY {} portal at {} before its own is lit: {} there, {} under it, {} from its plot's middle, world tick {} (F-22c171)", name,
                    cell.toShortString(), world.getBlockState(cell).getBlock(), world.getBlockState(cell.down()).getBlock(),
                    cell.subtract(at).toShortString(), world.getTime());
        });
        int taken = FixtureGround.otherPortalsCleared(context, world, at, STRAY_WITHIN);
        KindredMod.LOGGER.info("STRAY {} {} taken away (F-22c171)", name, taken);
    }

    interface Check {
        void check(int crossed, int food, int held, List<String> holds, String done);
    }

    /** As {@link Check}, with the lowest its feet went, over the plot's floor, while its hold was on and not given up. */
    interface DepthCheck {
        void check(int crossed, int food, int held, List<String> holds, int lowest, String done);
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, Check check) {
        run(context, name, food, saturation, bread, ground, watch, (crossed, atFood, held, holds, lowest, done) -> check.check(crossed, atFood, held, holds, done));
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int where, int watch, DepthCheck check) {
        net.minecraft.entity.passive.CowEntity[] cow = {null};
        boolean foot = where == FORAGE_AT_FOOT || where == SEALED_AT_FOOT;
        int ground = where == FORAGE_AT_FOOT ? FORAGE : where == SEALED_AT_FOOT ? SEALED : where;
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
        int[] ticks = {0}, crossed = {-1}, atFood = {-1}, atHeld = {-1}, lowest = {Integer.MAX_VALUE};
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
                        int far = ground == SHAFT || ground == FORAGE ? 21 : 10;
                        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-3, 0, -3)), context.getAbsolutePos(new BlockPos(far, 16, 14)));
                        var rock = (ground == SEALED ? Blocks.OBSIDIAN : Blocks.STONE).getDefaultState();
                        for (int x = -2; x <= far - 1; x++) for (int z = -2; z <= 13; z++) {
                            for (int y = 1; y <= 11; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), rock);
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 12, z)), (ground == SEALED ? Blocks.OBSIDIAN : Blocks.GRASS_BLOCK).getDefaultState());
                            for (int y = 13; y <= 16; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                        }
                    }
                    strayPortalsTakenAway(context, name);
                    NativeStrongholdGameTests.litPortal(context);
                    // The chamber's roof: litPortal opens Y 2 to 7 over the floor; the rock above it closes it in.
                    world.setTimeOfDay(1000);
                    if (ground == SHAFT || ground == FORAGE) {
                        // Its own stair from the chamber up to the surface, along z 7 eastward, three high (as its climb out
                        // leaves one), its top at (19, 13, 7) on the grass.
                        for (int k = 0; k <= 11; k++) for (int y = 2 + k; y <= 4 + k; y++) {
                            world.setBlockState(context.getAbsolutePos(new BlockPos(8 + k, y, 7)), Blocks.AIR.getDefaultState());
                        }
                        if (ground == FORAGE) {
                            // The surface's edge fenced round (x -2 to 20, z -2 to 13), only so the cow stays on it; the cow
                            // loose on the grass at (8, 13, 2): about 12 from the stair's top, nothing between. The fence on
                            // a rim of whole blocks (F-22c170): the beef of a cow killed against a fence on the grass lay in
                            // the fence's own cell, where no walk goes, and the player went through hungry.
                            for (int x = -2; x <= 20; x++) for (int z = -2; z <= 13; z++) {
                                if (x == -2 || x == 20 || z == -2 || z == 13) {
                                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, 13, z)), Blocks.STONE.getDefaultState());
                                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, 14, z)), Blocks.OAK_FENCE.getDefaultState());
                                }
                            }
                            cow[0] = context.spawnEntity(EntityType.COW, new BlockPos(8, 13, 2));
                            cow[0].setPersistent();
                        }
                    }
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(ground == SHAFT ? new BlockPos(19, 13, 7) : new BlockPos(3, 2, foot ? 4 : 7));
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
                    // Its depth while its hold is on (F-25c6j4): held, not given up, and still as hungry as the hold asks (food 6
                    // or less: fed, the hold is over and it goes to its portal); over the plot's floor, the plot's own Y.
                    if (!holds.isEmpty() && holds.stream().noneMatch(line -> line.contains("crossing held: given up"))
                            && player.getHungerManager().getFoodLevel() <= 6
                            && player.getServerWorld().getRegistryKey() == World.OVERWORLD) {
                        lowest[0] = Math.min(lowest[0], player.getBlockY() - context.getAbsolutePos(BlockPos.ORIGIN).getY());
                    }
                    // Told only: where its cow is, on the plot, and whether the player could see it.
                    if (cow[0] != null && ticks[0] % 20 == 0 && crossed[0] < 0 && context.getWorld().getRegistryKey() == player.getServerWorld().getRegistryKey()) {
                        BlockPos plot = context.getAbsolutePos(BlockPos.ORIGIN);
                        KindredMod.LOGGER.info("COW {} @{}: {} at {}, the player at {}, {} it", name, ticks[0], cow[0].isAlive() ? "alive" : "gone",
                                cow[0].getBlockPos().subtract(plot).toShortString(), player.getBlockPos().subtract(plot).toShortString(), player.canSee(cow[0]) ? "sees" : "does not see");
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
                            + " hold line(s) " + (holds.isEmpty() ? "" : holds.getFirst()) + "; lowest while held " + lowest[0] + "; step lines " + steps + "; its steps:" + trail;
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{}: {}", name, done);
                    }
                    check.check(crossed[0], atFood[0], atHeld[0], holds, lowest[0], done);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
