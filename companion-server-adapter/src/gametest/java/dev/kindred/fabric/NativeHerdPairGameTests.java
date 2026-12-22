package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: a player with food enough leaves the last two animals of a kind it can see, so there is a pair left to
 * breed; one with an empty bag still takes what there is.
 *
 * Technical: F-25c4en, the lead's option 1; {@code docs/evidence/F-25c4en.md}. The plan wants 6 items of food for work below,
 * so with 4 raw beef (12 points) it hunted on into the last two.
 *
 * STAGED, all: {@link NativeFoodStockGameTests}'s field, by day, still cows {@value #OFF} blocks off, a stone sword.
 * Watched for {@value #WATCH} ticks.
 * <ul>
 *   <li><b>Pair</b>: the iron's kit and 4 raw beef, two cows. Fails if either cow dies, or the player does.</li>
 *   <li><b>Three</b>: the same, three cows. Fails unless exactly two are left at the end.</li>
 *   <li><b>Newcomer</b> (a guard): the sword alone, two cows. Fails unless it has taken at least one.</li>
 *   <li><b>Advised</b>: the kit, six bread (30 points) and the advice to put food first, one cow. Before F-25c4en it took it
 *   ({@code goalHuntsFirstWhenAdvisedFoodFirst} staged one cow then). Fails if the cow dies, or if the player stands waiting:
 *   it must have gone {@value #GONE} blocks or more from where it began, on its work or to look elsewhere.</li>
 * </ul>
 */
public final class NativeHerdPairGameTests implements FabricGameTest {
    static final int WATCH = 1200, OFF = 10, GONE = 4;
    private static final int MID = 60, FIELD = 30;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdPair", tickLimit = WATCH + 700)
    public void withFoodEnoughItLeavesTheLastTwo(TestContext context) { run(context, "Pairleft", true, 2, 2, 2, false); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdThree", tickLimit = WATCH + 700)
    public void ofThreeItTakesOneAndLeavesTwo(TestContext context) { run(context, "Pairthree", true, 3, 2, 2, false); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdNewcomer", tickLimit = WATCH + 700)
    public void withAnEmptyBagItTakesWhatThereIs(TestContext context) { run(context, "Pairnew", false, 2, 0, 1, false); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdAdvised", tickLimit = WATCH + 700)
    public void advisedFoodFirstWithFoodEnoughItStillLeavesTheOnlyCow(TestContext context) { run(context, "Pairadvised", true, 1, 1, 1, true); }

    private static void run(TestContext context, String name, boolean stocked, int herd, int least, int most, boolean advised) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 600);
        List<CowEntity> cows = new ArrayList<>();
        int[] ticks = {0};
        double[] gone = {0};
        BlockPos[] from = {null};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    NativeFoodStockGameTests.ground(context, world, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    for (int i = 0; i < herd; i++) cows.add(NativeFoodStockGameTests.cow(context, world, o.add(OFF, 0, -2 + 2 * i)));
                    NativeFoodStockGameTests.set(f.player(), o);
                    from[0] = o;
                    var inventory = f.player().getInventory();
                    inventory.setStack(0, new ItemStack(Items.STONE_SWORD));
                    if (!stocked) return;
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.COBBLESTONE, 32),
                            new ItemStack(Items.STICK, 8), new ItemStack(Items.COAL, 8), new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.FURNACE),
                            new ItemStack(Items.TORCH, 16), advised ? new ItemStack(Items.BREAD, 6) : new ItemStack(Items.BEEF, 4)};
                    for (int i = 0; i < kit.length; i++) inventory.setStack(i + 1, kit[i]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    if (!advised) return;
                    var advice = dev.kindred.core.survival.StrategyAdvice.validated("PRESS_ON", List.of(), "", "Six bread will not last the work below",
                            List.of(), "FOOD", null, null).orElseThrow();
                    context.assertTrue(f.runtime.adviseGoal(f.id, advice), "Advice taken");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    if (verdict[0] == null) {
                        ticks[0]++;
                        long left = cows.stream().filter(CowEntity::isAlive).count();
                        var player = f.player();
                        boolean dead = player == null || !player.isAlive();
                        if (!dead) gone[0] = Math.max(gone[0], Math.sqrt(player.getBlockPos().getSquaredDistance(from[0])));
                        if (!dead && left >= least && ticks[0] < WATCH) throw new GameTestException("Watching: " + ticks[0]);
                        String told = "at " + ticks[0] + " ticks " + left + " of " + herd + " cows left, holding "
                                + (dead ? 0 : NativeFoodStockGameTests.points(player)) + " points, " + Math.round(gone[0]) + " blocks out ("
                                + f.runtime.panelBots(dev.kindred.core.Actor.console()).getFirst().goalProgress() + ")";
                        verdict[0] = dead ? "Died: " + told : left < least ? "Took one of the last two: " + told : left > most ? "Took too few: " + told
                                : advised && gone[0] < GONE ? "Stood waiting: " + told : "";
                        KindredMod.LOGGER.info("Herd pair fixture ({}): {}; {}", name, verdict[0].isEmpty() ? "ok" : verdict[0].substring(0, verdict[0].indexOf(':')), told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
