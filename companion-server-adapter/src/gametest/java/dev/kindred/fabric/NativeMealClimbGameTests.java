package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: an AI player at work below ground goes up for food while it still has one meal, not once it is hurt and has
 * none; it does not go up over and over where there is no game, nor in the night.
 *
 * Technical: F-25c4ej, slice D; the design and the lead's guards in {@code docs/evidence/F-25c4ej.md}. Of the first deaths
 * read, the climb for food began at under 10 health with nothing left, when it could no longer heal.
 *
 * STAGED, all: a chamber in solid stone, {@value #DEEP} below a level field of grass; the iron's kit, full health; no
 * hostile mobs; the hour held. Food at 18 and nothing to eat, but in Meal. Restaged before any counted run, the criteria
 * unchanged: with one raw beef and food at 18 it ate the beef at once, as every player does at 18, so it never stood with both.
 * <ul>
 *   <li><b>Meal</b>: by day, one raw beef (3 points) and food at 20, four still cows on top. Passes when it is on top and holds {@value #LOW} points or more; fails if it
 *   has not in {@value #WATCH} ticks, or dies.</li>
 *   <li><b>Empty</b>: by day, the same cows on top. Judged as Meal.</li>
 *   <li><b>Barren</b> (a guard): by day, no cows. Fails if it comes out on top more than once in {@value #LONG} ticks, is
 *   not at its iron's work in their last {@value #SETTLED}, or dies. How often it came up is said. (First written "not back
 *   below at their end": its iron may be mined at any depth, and on top it began a mine where it stood.)</li>
 *   <li><b>Dark</b> (a guard): Empty by night. Fails if it comes within 3 of the top in {@value #NIGHT} ticks, or dies.</li>
 * </ul>
 */
public final class NativeMealClimbGameTests implements FabricGameTest {
    static final int DEEP = 24, LOW = 12, WATCH = 6000, LONG = 9000, NIGHT = 2400, SETTLED = 1200;
    private static final int MID = 60, FIELD = 24;
    private static final int MEAL = 0, BARREN = 1, DARK = 2, EMPTY = 3;

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "mealClimbMeal", tickLimit = WATCH + 800)
    public void withOneMealLeftBelowItComesUpForFoodAndGetsIt(TestContext context) { run(context, "Mealup", MEAL, WATCH); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "mealClimbEmpty", tickLimit = WATCH + 800)
    public void withNothingToEatBelowAndHungerBeginningItComesUpForFoodAndGetsIt(TestContext context) { run(context, "Mealempty", EMPTY, WATCH); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "mealClimbBarren", tickLimit = LONG + 800)
    public void withNoGameOnTopItComesUpOnceAtMostAndGoesBackToWork(TestContext context) { run(context, "Mealnone", BARREN, LONG); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "mealClimbDark", tickLimit = NIGHT + 800)
    public void byNightItStaysBelow(TestContext context) { run(context, "Mealdark", DARK, NIGHT); }

    private static void run(TestContext context, String name, int kind, int watch) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, watch + 700);
        long[] started = {-1};
        int[] ups = {0}, firstUp = {-1}, foodUp = {-1}, pointsUp = {-1}, highest = {-999};
        boolean[] up = {false}, atWork = {false};
        String[] verdict = {null};
        BlockPos[] top = {null};
        long hour = kind == DARK ? 18000 : 1000;
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    world.setTimeOfDay(hour);
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 30, MID)); // Its feet on top.
                    top[0] = o;
                    BlockPos low = o.add(-FIELD - 1, -DEEP - 5, -FIELD - 1), high = o.add(FIELD + 1, 6, FIELD + 1);
                    FixtureGround.keep(context, low, high);
                    FixtureGround.simulated(context, o.add(-FIELD, 0, -FIELD), o.add(FIELD, 0, FIELD));
                    for (BlockPos p : BlockPos.iterate(low, high)) {
                        int y = p.getY() - o.getY();
                        boolean edge = Math.max(Math.abs(p.getX() - o.getX()), Math.abs(p.getZ() - o.getZ())) > FIELD;
                        boolean room = Math.abs(p.getX() - o.getX()) <= 1 && Math.abs(p.getZ() - o.getZ()) <= 1 && y >= -DEEP && y <= -DEEP + 2;
                        world.setBlockState(p, room ? Blocks.AIR.getDefaultState() : y < -1 ? Blocks.STONE.getDefaultState()
                                : y == -1 ? Blocks.GRASS_BLOCK.getDefaultState() : edge && y < 4 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                    }
                    if (kind != BARREN) for (int i = 0; i < 4; i++) cow(context, o.add(14 + 2 * (i / 2), 0, -1 + 2 * (i % 2)));
                    var player = f.player();
                    player.refreshPositionAndAngles(o.getX() + 0.5, o.getY() - DEEP, o.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    player.fallDistance = 0;
                    var inventory = player.getInventory();
                    inventory.clear();
                    ItemStack[] kit = {new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SWORD),
                            new ItemStack(Items.COBBLESTONE, 32), new ItemStack(Items.STICK, 8), new ItemStack(Items.COAL, 8), new ItemStack(Items.CRAFTING_TABLE),
                            new ItemStack(Items.FURNACE), new ItemStack(Items.TORCH, 16), kind == MEAL ? new ItemStack(Items.BEEF, 1) : ItemStack.EMPTY};
                    for (int i = 0; i < kit.length; i++) inventory.setStack(i, kit[i]);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(kind == MEAL ? 20 : 18);
                    player.getHungerManager().setSaturationLevel(0);
                })
                .createAndAdd(() -> {
                    context.assertTrue(f.player().isOnGround(), "Set in place");
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    started[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(hour);
                    if (verdict[0] == null) {
                        int since = (int) (context.getTick() - started[0]);
                        var player = f.player();
                        boolean dead = player == null || !player.isAlive();
                        int points = dead ? 0 : NativeFoodStockGameTests.points(player), y = dead ? -999 : player.getBlockY() - top[0].getY();
                        highest[0] = Math.max(highest[0], y);
                        // On top, and below again only once it is well down: a step about the shaft's mouth is one coming up.
                        if (!up[0] && y >= 0) {
                            up[0] = true;
                            if (ups[0]++ == 0) { firstUp[0] = since; foodUp[0] = player.getHungerManager().getFoodLevel(); pointsUp[0] = points; }
                        } else if (up[0] && !dead && y <= -6) up[0] = false;
                        if (dead) verdict[0] = "Died at " + since;
                        else if (kind == MEAL || kind == EMPTY) {
                            if (up[0] && points >= LOW) verdict[0] = "";
                            else if (since >= watch) verdict[0] = "Never came up and fed";
                        } else if (kind == BARREN) {
                            if (ups[0] > 1) verdict[0] = "Came up again at " + since;
                            else if (since >= watch) verdict[0] = atWork[0] ? "" : "Not back at its iron's work";
                            else if (since >= watch - SETTLED) {
                                String now = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                                if (now.contains("up for food") || now.contains("look for animals")) verdict[0] = "Still after food at " + since;
                                atWork[0] |= now.startsWith("Iron: Mine iron ore");
                            }
                        } else if (y >= -3) verdict[0] = "Came up by night at " + since;
                        else if (since >= watch) verdict[0] = "";
                        if (verdict[0] == null) throw new GameTestException("Watching: " + since);
                        String told = "at " + since + " ticks holding " + points + " points; came up " + ups[0] + " times, first at " + firstUp[0] + " with food " + foodUp[0]
                                + " and " + pointsUp[0] + " points; highest " + highest[0] + " (" + f.runtime.panelBots(Actor.console()).getFirst().goalProgress() + ")";
                        KindredMod.LOGGER.info("Meal climb fixture ({}): {}; {}", name, verdict[0].isEmpty() ? "ok" : verdict[0], told);
                        if (!verdict[0].isEmpty()) verdict[0] = GameTestMessages.cap(verdict[0] + ": " + told);
                    }
                    context.assertTrue(verdict[0].isEmpty(), verdict[0]);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static void cow(TestContext context, BlockPos at) {
        CowEntity cow = EntityType.COW.create(context.getWorld());
        cow.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        cow.setAiDisabled(true);
        cow.setPersistent();
        context.getWorld().spawnEntity(cow);
        FixtureGround.whenDone(context, () -> { if (cow.isAlive()) cow.discard(); });
    }
}
