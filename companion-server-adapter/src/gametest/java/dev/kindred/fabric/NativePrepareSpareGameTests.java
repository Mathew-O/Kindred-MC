package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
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
 * In plain terms: an AI player getting ready for the Nether makes its spare pickaxe at a crafting table it sets down, gets
 * the stone for it when it has none, and goes through without it when there is nothing to make one from, rather than
 * waiting at its portal for ever.
 *
 * Technical: F-25c6j5. In earned e40c9 the End trip stayed in Prepare to the run's end after its food was given up:
 * Echo (20261030) 53 minutes with "CRAFT (A spare pickaxe): no task", Sol (101) 53 minutes with "cannot make stick at
 * the table in reach: not the makings", each climbing "to find another way" over and over. STAGED as
 * {@code NativeStrongholdGameTests}' crossing: a lit portal on a stone floor, the stronghold goal, the kit stocked for the
 * Nether with one stone pickaxe of its two; the trip's own gathering given up before it begins (STAGED, as theirs had
 * been: "nothing more for the Nether trip to be had here"); no crafting table anywhere. Criteria, fixed before any run
 * (this commit is named in F-25c6j5's evidence), over {@value #WATCH} ticks:
 * <ul>
 *   <li>(a) Makings: 3 cobblestone and 8 planks held, no table. Through to the Nether holding two stone pickaxes or
 *   better, and no spare given up. On main it stays in Prepare, its spare's craft "no task" for want of a table.</li>
 *   <li>(b) No makings: no stone, no wood held, and no wood to be had; the stone floor in reach (Sol's census case on 101,
 *   "cannot make stick at the table in reach: not the makings"). Through to the Nether, its spare given up first (a line
 *   with "spare pickaxe" and "(F-25c6j5)"). On main it stays in Prepare. Restaged from "sealed in obsidian its stone
 *   pickaxe cannot dig" after the first runs, at the lead's word: the seal left floor to search, so its search for stone
 *   kept making steps and no idle clock began, a staging artefact and not the census case.</li>
 *   <li>(c) Control: no stone held, 8 planks, the stone floor in reach. Through to the Nether holding two stone pickaxes
 *   or better, and no spare given up: it gathers, crafts and goes, and never gives up.</li>
 * </ul>
 */
public final class NativePrepareSpareGameTests implements FabricGameTest {
    /** How long each case is watched for its crossing. */
    static final int WATCH = 2400;
    private static final int MAKINGS = 0, NONE = 1, GATHER = 2, PITTED = 3, DIRT_FLOOR = 4;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareSpareMakings", tickLimit = 3000)
    public void withTheMakingsAndNoTableItSetsOneDownForItsSpareAndGoesThrough(TestContext context) {
        run(context, "Maker", MAKINGS, (crossed, picks, givenUp, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(picks >= 2, "Two pickaxes as it went through: " + picks + "; " + done);
            context.assertTrue(givenUp.isEmpty(), "No spare given up: " + givenUp + "; " + done);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareSpareNone", tickLimit = 3000)
    public void withNothingToMakeItFromItGivesTheSpareUpAndGoesThrough(TestContext context) {
        run(context, "Bare", NONE, (crossed, picks, givenUp, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(!givenUp.isEmpty(), "Its spare given up first: " + done);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareSpareGather", tickLimit = 3000)
    public void withNoStoneHeldItGetsSomeCraftsItsSpareAndGoesThrough(TestContext context) {
        run(context, "Quarry", GATHER, (crossed, picks, givenUp, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(picks >= 2, "Two pickaxes as it went through: " + picks + "; " + done);
            context.assertTrue(givenUp.isEmpty(), "No spare given up: " + givenUp + "; " + done);
        });
    }

    /**
     * Pitted (F-25c6j5b): Quarry's case STAGED in the shape it failed in on #774's CI (job 157444598765): no stone held, 8
     * planks, one stone pickaxe of the kit's two, and its feet one below the plot's floor before the spare's gather begins
     * (the stand's floor block dug out; on #774 its Iron step's first stone had put it there). There the spare's stone dug
     * on down to two below the floor, the table went down in the pit, the spare was made, and the climb out handed over to
     * a walk into the portal that was refused ("No walkable route … [Walk into the portal]"), then "waiting for a feasible
     * step" to the end. Asked of it, as of Quarry: through to the Nether within {@value #WATCH} ticks, two pickaxes as it went
     * through, no spare given up.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareSparePitted", tickLimit = 3000)
    public void fromAPitBelowItsFloorItGetsSomeCraftsItsSpareAndGoesThrough(TestContext context) {
        run(context, "Pitted", PITTED, (crossed, picks, givenUp, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(picks >= 2, "Two pickaxes as it went through: " + picks + "; " + done);
            context.assertTrue(givenUp.isEmpty(), "No spare given up: " + givenUp + "; " + done);
        });
    }

    /**
     * Dirt floor (F-25c6j5c): Pitted's case with the plot's floor dirt and its pit three cells long, the stone under each
     * bare (STAGED; three, the spare's three cobblestone), so no stone lies at the level the walk into its portal starts from and the only
     * stone in sight is below it, still within the gather's own floor. The spare's stone is
     * a preference for that level, not a wall: asked of it, as of Quarry, through to the Nether within {@value #WATCH} ticks
     * with two pickaxes and no spare given up.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "prepareSpareDirtFloor", tickLimit = 3000)
    public void withNoStoneAtItsFloorItDigsLowerForItsSpareAndGoesThrough(TestContext context) {
        run(context, "Dirtfloor", DIRT_FLOOR, (crossed, picks, givenUp, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(picks >= 2, "Two pickaxes as it went through: " + picks + "; " + done);
            context.assertTrue(givenUp.isEmpty(), "No spare given up: " + givenUp + "; " + done);
        });
    }

    interface Check {
        void check(int crossed, int picks, List<String> givenUp, String done);
    }

    private static void run(TestContext context, String name, int kind, Check check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> givenUp = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("prepareSpare" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name) && line.contains("spare pickaxe") && line.contains("(F-25c6j5)")) givenUp.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        int[] ticks = {0}, crossed = {-1}, picks = {-1};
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
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    // Pitted (F-25c6j5b): the stand's floor block dug out, its feet one below the plot's floor, as Quarry's own
                    // first stone left it on #774 (feet at -60 before the spare's gather).
                    // Dirt floor (F-25c6j5b): the plot's floor, all but under its portal's frame, dirt, and a pit of three cells dug
                    // in it where it stands, the stone under each bare: no stone at the walk-in's level, only that, below it
                    // and in sight. (Restaged after its first run: all dirt, the only stone was unseen under it.)
                    if (kind == DIRT_FLOOR) {
                        for (int x = 0; x <= 7; x++) for (int z = 0; z <= 7; z++) {
                            if (z == 3 && x >= 2 && x <= 5) continue;
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, z)), net.minecraft.block.Blocks.DIRT.getDefaultState());
                        }
                        // STAGED: three stones bare (restaged a second time, stated: two left the spare a stone short, and in 8 of
                        // 20 runs on ec5cb976 it explored for the third to the end and never made the spare).
                        for (int x = 3; x <= 5; x++) {
                            if (x > 3) world.setBlockState(context.getAbsolutePos(new BlockPos(x, 1, 7)), net.minecraft.block.Blocks.AIR.getDefaultState());
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 0, 7)), net.minecraft.block.Blocks.STONE.getDefaultState());
                        }
                    }
                    if (kind == PITTED || kind == DIRT_FLOOR) {
                        stand = stand.down();
                        world.setBlockState(stand, net.minecraft.block.Blocks.AIR.getDefaultState());
                    }
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    // One stone pickaxe of the kit's two; the kit's cobblestone taken out; the case's makings in.
                    player.getInventory().setStack(2, ItemStack.EMPTY);
                    player.getInventory().setStack(4, kind == MAKINGS ? new ItemStack(Items.COBBLESTONE, 3) : ItemStack.EMPTY);
                    player.getInventory().setStack(5, kind == NONE ? ItemStack.EMPTY : new ItemStack(Items.OAK_PLANKS, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering given up before it began, as e40c9's three had it.
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    String progress = f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) {
                        crossed[0] = ticks[0];
                        int n = 0;
                        var inventory = player.getInventory();
                        for (int slot = 0; slot < inventory.size(); slot++) {
                            ItemStack stack = inventory.getStack(slot);
                            if (stack.isIn(ItemTags.PICKAXES) && !stack.isOf(Items.WOODEN_PICKAXE) && !stack.isOf(Items.GOLDEN_PICKAXE)) n += stack.getCount();
                        }
                        picks[0] = n;
                    }
                    context.assertTrue(crossed[0] >= 0 || ticks[0] >= WATCH, "Watching for the crossing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    summary[0] = "crossed at " + crossed[0] + ", " + picks[0] + " pickaxe(s); given up " + givenUp + "; its steps:" + trail;
                    KindredMod.LOGGER.info("Prepare-spare fixture {}: {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> check.check(crossed[0], picks[0], givenUp, GameTestMessages.cap(summary[0])))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
