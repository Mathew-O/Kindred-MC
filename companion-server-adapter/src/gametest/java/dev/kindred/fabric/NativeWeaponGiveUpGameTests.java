package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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
 * In plain terms: a GameTest that the End trip's Prepare stage does not wait forever on a sword it cannot make (F-25c6j6).
 * A kitless respawn, as e40c10's 101 Echo was (dead in the Nether, back with nothing, in "End: Prepare" to its death with
 * "CRAFT (A sword): no task"), and e40c11's pair 3, where the sword term held 21 latched spells (about 187 min): the spare
 * pickaxe has its give-up (F-25c6j5), the sword had none. And an axe of stone or better is a weapon: it opens the term.
 *
 * Technical: F-25c6j6, STAGED. The lit portal of {@link NativeStrongholdGameTests#litPortal}, the stronghold goal, the trip's
 * own gathering ended (as F-25c6j5's fixture), food, and two stone pickaxes (so the spare is met and only the weapon term
 * can hold Prepare), no sword. The gametest world has no trees. Criteria (committed before any run; this commit is named in
 * F-25c6j6's evidence):
 * <ul>
 *   <li>(a) Bare: no weapon, no wood. Pass: its weapon given up ("goes on without, for the Nether trip: a weapon
 *   (F-25c6j6)") before it goes through to the Nether, within {@value #BARE_WATCH} ticks; and, amended below, given up
 *   {@value #BOUND} ticks after its clock's start line ("no weapon as Prepare's gate opens"), within {@value #SLACK}.</li>
 *   <li>(b) Axe: a stone axe, no sword, no wood. Pass: through to the Nether within {@value #WATCH} ticks, no weapon given
 *   up.</li>
 *   <li>(c) Makings: no weapon; 8 planks and 4 cobblestone. Pass: through to the Nether within {@value #WATCH} ticks with a
 *   stone sword held, no weapon given up (a guard: it must pass on main too).</li>
 * </ul>
 * Amended 2026-12-22, before any run of the new clock (the lead's ruling): the give-up is one elapsed bound from the gate
 * opening with no weapon, never restarted by a stall or by progress, in place of the first design's idle and stall clocks;
 * so (a) also asks when it came. The bound is e40c12's p90 from that moment to a weapon in hand (24,783 ticks, corrected for
 * those that died first), 24,000 by the lead's rule. (b) and (c) are unchanged.
 * Staging amended 2026-12-22, the criteria unchanged: the plot's floor is one block of stone over a layer of air the harness
 * leaves, and (a)'s and base (b)'s players dug through it into that layer, which no real ground has (STRONGHOLD's finding on
 * F-25c6j7's fixtures). Now solid stone, two deep over the world's own ground, {@value #GROUND} each way, so its moves
 * elsewhere stay on it. Base: main with F-25c6k7 alone, no F-25c6j7; the seven base runs on the first staging are not counted.
 */
public final class NativeWeaponGiveUpGameTests implements FabricGameTest {
    /** (b) and (c): the j5 fixture's watch. */
    static final int WATCH = 2400;
    /** (a): the weapon's bound, and the crossing, with room. */
    static final int BARE_WATCH = 30000;
    /** (a): the bound, and how near it the give-up must come. */
    static final int BOUND = 24000, SLACK = 100;
    /** Solid ground laid each way from the plot: two moves elsewhere of 24. */
    static final int GROUND = 52;
    private static final int BARE = 0, AXE = 1, MAKINGS = 2;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "weaponGiveUpBare", tickLimit = BARE_WATCH + 1200)
    public void withNothingToMakeAWeaponFromItGivesItUpAndGoesThrough(TestContext context) {
        run(context, "Bladeless", BARE, BARE_WATCH, (crossed, sword, startedAt, givenUpAt, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + BARE_WATCH + " ticks: " + done);
            context.assertTrue(givenUpAt >= 0 && givenUpAt <= crossed, "Its weapon given up before it went through: " + done);
            context.assertTrue(startedAt >= 0 && Math.abs(givenUpAt - startedAt - BOUND) <= SLACK,
                    "Given up " + BOUND + " ticks after its clock started: " + done);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "weaponGiveUpAxe", tickLimit = WATCH + 1200)
    public void aStoneAxeIsAWeaponAndItGoesThrough(TestContext context) {
        run(context, "Axeman", AXE, WATCH, (crossed, sword, startedAt, givenUpAt, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(givenUpAt < 0, "No weapon given up: " + done);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "weaponGiveUpMakings", tickLimit = WATCH + 1200)
    public void withTheMakingsItMakesAStoneSwordAndGoesThrough(TestContext context) {
        run(context, "Swordsmith", MAKINGS, WATCH, (crossed, sword, startedAt, givenUpAt, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(sword, "A stone sword held as it went through: " + done);
            context.assertTrue(givenUpAt < 0, "No weapon given up: " + done);
        });
    }

    interface Check {
        void check(int crossed, boolean sword, int startedAt, int givenUpAt, String done);
    }

    private static void run(TestContext context, String name, int kind, int watch, Check check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true,
                // Its runtime runs the whole watch: the Fixture's own stop (8000) ended Bladeless's 30000-tick watch early.
                watch + 600);
        List<String> lines = new CopyOnWriteArrayList<>();
        int[] ticks = {0}, crossed = {-1}, startedAt = {-1}, givenUpAt = {-1};
        boolean[] sword = {false};
        var appender = new AbstractAppender("weaponGiveUp" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name) || !line.contains("(F-25c6j6)")) return;
                lines.add("@" + ticks[0] + " " + line);
                if (startedAt[0] < 0 && line.contains("no weapon as Prepare's gate opens")) startedAt[0] = ticks[0];
                if (givenUpAt[0] < 0 && line.contains("goes on without, for the Nether trip: a weapon")) givenUpAt[0] = ticks[0];
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, summary = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    // STAGED: solid ground under and round the floor, before the frame.
                    BlockPos low = context.getAbsolutePos(new BlockPos(-GROUND, 0, -GROUND)), high = context.getAbsolutePos(new BlockPos(7 + GROUND, 1, 7 + GROUND));
                    BlockPos min = BlockPos.min(low, high), max = BlockPos.max(low, high);
                    FixtureGround.keep(context, min.down(3), max.up(8));
                    for (BlockPos at : BlockPos.iterate(min, max)) world.setBlockState(at, net.minecraft.block.Blocks.STONE.getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
                    NativeStrongholdGameTests.litPortal(context);
                    world.setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    // STAGED: a respawned body with no weapon. Two stone pickaxes, so only the weapon term holds Prepare; food.
                    inventory.setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COOKED_BEEF, 16));
                    if (kind == AXE) inventory.setStack(3, new ItemStack(Items.STONE_AXE));
                    if (kind == MAKINGS) {
                        inventory.setStack(3, new ItemStack(Items.OAK_PLANKS, 8));
                        inventory.setStack(4, new ItemStack(Items.COBBLESTONE, 4));
                    }
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering ended before it began, as F-25c6j5's fixture has it.
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    var bots = f.runtime.panelBots(dev.kindred.core.Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) {
                        crossed[0] = ticks[0];
                        var inventory = player.getInventory();
                        for (int slot = 0; slot < inventory.size(); slot++) {
                            ItemStack stack = inventory.getStack(slot);
                            if (stack.isIn(ItemTags.SWORDS) && !stack.isOf(Items.WOODEN_SWORD) && !stack.isOf(Items.GOLDEN_SWORD)) sword[0] = true;
                        }
                    }
                    context.assertTrue(crossed[0] >= 0 || ticks[0] >= watch, "Watching for the crossing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    summary[0] = "crossed at " + crossed[0] + ", stone sword or better " + sword[0] + ", weapon given up at " + givenUpAt[0] + ", its clock from " + startedAt[0]
                            + "; its lines " + lines + "; its steps:" + trail;
                    KindredMod.LOGGER.info("Weapon give-up fixture {}: {}", name, GameTestMessages.cap(summary[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> check.check(crossed[0], sword[0], startedAt[0], givenUpAt[0], GameTestMessages.cap(summary[0])))
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
