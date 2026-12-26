package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a player that is hurt and has nothing to eat goes back to where it saw animals, as a person would
 * (F-25c4ey). On e40c14 84 of 91 such errands began within 200 blocks of a place the player had walked up to an animal
 * earlier, all 23 that ended in its death among them. It forgot a sighting after a minute and looked anywhere.
 *
 * Technical: F-25c4ey, STAGED. A field of grass over stone, {@value #HALF} each way, open to the sky, day held. Two still cows
 * in a paddock of stone four high, its one gap three wide at the corner that faces the player's far corner; from there the
 * herd is {@value #OFF} off or a little less, behind its wall and past the 24 a player sees animals within. STAGED: the player is put
 * beside the cows with a stone sword and 5 bread (food enough, so it leaves the pair) for {@value #MET} ticks of its goal, its
 * own sight of them all it gets; then put in the far corner with the sword alone, 6 health and food 10, where nothing heals.
 *
 * Criteria (committed before any run; this commit is named in F-25c4ey's evidence). Each watched {@value #WATCH} ticks from there.
 * <ul>
 *   <li>(a) Herder: pass if its food rises, eaten from the cows, and it lives. Main is expected to fail at least 7 of 10; the
 *   branch passes at least 19 of 20.</li>
 *   <li>(b) Mistaken: as (a), but the cows are moved, once it is in the far corner, into a shut box in another corner. Pass: it
 *   comes within {@value #THERE} of where it saw them; the place is struck off, by its line; it never sets off for that place
 *   again; it never comes within {@value #THERE} of the box, where they are now, before it has struck the place off; and it looks
 *   for animals elsewhere within {@value #ON} ticks of striking it off. The branch at least 19 of 20.</li>
 *   <li>(c) Returner: as (a), its server stopped and started again between, and its atlas read back. The branch at least 19 of
 *   20.</li>
 *   <li>(d) Stranger, a guard: it never met the cows. Pass: its first step for food is a look for animals, within {@value #FIRST}
 *   ticks, as before, and no walk to a remembered place comes. Main at least 9 of 10, the branch at least 19 of 20.</li>
 *   <li>(e) Eleven: as (a), at 11 health, where before no errand began. Main is expected to fail at least 7 of 10; the branch
 *   passes at least 19 of 20.</li>
 *   <li>(g) Stepper: as (a), but the paddock stands on bedrock {@value #LEDGE} high, and the player has 24 cobblestone too: no walk goes
 *   there, and it has to make steps up, in the air between them. Pass as (a). Main is expected to fail at least 7 of 10; the
 *   branch passes at least 19 of 20. Added before any run of it, on the lead's find that the first step up of a made way left
 *   the place for good. Its gap was put on the far side after two uncounted runs, the criteria unchanged: from below it saw the
 *   cows through the near one, and an older rule, which waits to land, took it up to them.</li>
 *   <li>(h) Nowhere: at 11 health and food 5, as the replay e40a20 707 Echo 80020 begins, with no place known, no animal, and a trunk of
 *   three oak logs {@value #TRUNK} off in plain sight. Pass: a log is in its bag within {@value #WORK} ticks, no step of the errand before it, and it lives. The
 *   limit: the walk {@value #TRUNK} blocks at 4.3 a second 56, a log by hand 60, two passes 40, some 156, twice. The rule before, at 7288e82a6, is expected
 *   to fail at least 7 of 10, and the narrower one passes 40 of 40. Added before any run of it, on #914's gate read by hand: that
 *   replay was stuck 3 of 3 with the errand from 12 health and 0 of 3 on main, looking for animals where there were none.</li>
 * </ul>
 * Staging amended before any count, the criteria unchanged: its goal is stopped before it is put in the far corner and set going
 * again there. In one uncounted run a walk begun beside the herd went on after the move and took it back in sight of the cows.
 * The limit, from the design: the walk about 70 blocks at 4.3 a second, 330 ticks; two cows at some four strikes each, 200;
 * a pass's latency and the eating, 200. Some 730; {@value #WATCH} leaves two thirds more.
 */
public final class NativeHerdMemoryGameTests implements FabricGameTest {
    static final int HALF = 44, OFF = 60, MET = 120, WATCH = 1200, THERE = 12, ON = 400, FIRST = 200, LEDGE = 3, TRUNK = 12, WORK = 312;
    private static final int MID = 60;

    private enum Kind { HERD, GONE, RESTART, NEVER, ELEVEN, SHUT, LEDGE, NOWHERE }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryHerder", tickLimit = WATCH + 900)
    public void hurtAndHungryItGoesBackToTheHerdItMet(TestContext context) { run(context, "Herder", Kind.HERD); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryMistaken", tickLimit = WATCH + 900)
    public void aPlaceTheHerdHasLeftIsStruckOffAndNotGoneBackTo(TestContext context) { run(context, "Mistaken", Kind.GONE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryReturner", tickLimit = WATCH + 1500)
    public void afterARestartItStillKnowsThePlace(TestContext context) { run(context, "Returner", Kind.RESTART); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryStranger", tickLimit = WATCH + 900)
    public void withNoPlaceKnownItLooksAsBefore(TestContext context) { run(context, "Stranger", Kind.NEVER); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryEleven", tickLimit = WATCH + 900)
    public void atElevenHealthItGoesForFoodToo(TestContext context) { run(context, "Eleven", Kind.ELEVEN); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryShutout", tickLimit = WATCH + 900)
    public void aPlaceItCannotGetToIsLeftAndNotTriedAgainNext(TestContext context) { run(context, "Shutout", Kind.SHUT); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryStepper", tickLimit = WATCH + 900)
    public void upALedgeOnItsOwnStepsItGetsBackToTheHerd(TestContext context) { run(context, "Stepper", Kind.LEDGE); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "herdMemoryNowhere", tickLimit = WATCH + 900)
    public void atElevenHealthWithNowhereToGoItGoesOnWithItsWork(TestContext context) { run(context, "Nowhere", Kind.NOWHERE); }

    private static void run(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + (kind == Kind.RESTART ? 1400 : 800));
        var server = context.getWorld().getServer();
        List<CowEntity> cows = new ArrayList<>();
        List<String> lines = new CopyOnWriteArrayList<>();
        int[] ticks = {0}, struck = {-1}, looked = {-1}, firstLook = {-1}, set = {0}, again = {0}, food = {0}, log = {-1}, errand = {-1};
        double[] nearOld = {999}, nearNew = {999};
        boolean[] ate = {false}, dead = {false}, toPlace = {false};
        BlockPos[] at = new BlockPos[3]; // The far corner, the herd, the box.
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, told = {""};
        var appender = new AbstractAppender("herdMemory" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (!line.startsWith(name) || !line.contains("(F-25c4ey)")) return;
                if (line.contains(kind == Kind.SHUT ? "leaves where it saw animals" : "strikes off") && struck[0] < 0) struck[0] = ticks[0];
                if (lines.size() < 12) lines.add("@" + ticks[0] + " " + line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        var run = context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    NativeFoodStockGameTests.ground(context, world, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    at[0] = o.add(-24, 0, -24);
                    at[1] = o.add(18, kind == Kind.LEDGE ? LEDGE : 0, 18);
                    if (kind == Kind.LEDGE) ledge(world, at[1], 11);
                    at[2] = o.add(36, 0, -36);
                    paddock(world, at[1], 8, kind == Kind.LEDGE ? 1 : -1);
                    paddock(world, at[2], 2, 0);
                    if (kind == Kind.NOWHERE) for (int y = 0; y < 3; y++) world.setBlockState(at[0].add(TRUNK, y, 0), Blocks.OAK_LOG.getDefaultState());
                    else for (int i = 0; i < 2; i++) cows.add(NativeFoodStockGameTests.cow(context, world, at[1].add(1, 0, -1 + 2 * i)));
                    // STAGED: beside the herd, food enough, or for the Stranger at once in the far corner.
                    NativeFoodStockGameTests.set(f.player(), kind == Kind.NEVER || kind == Kind.NOWHERE ? at[0] : at[1].add(-4, 0, 0));
                    f.player().getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    f.player().getInventory().setStack(1, new ItemStack(Items.BREAD, 5));
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.runtime.atlasForFixtures(f.id) != null, "Set in place, its atlas read"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.assertTrue(++ticks[0] >= (kind == Kind.NEVER || kind == Kind.NOWHERE ? 2 : MET), "Beside the herd: " + ticks[0]);
                    context.assertTrue(cows.stream().allMatch(CowEntity::isAlive), "Both cows left alone");
                });
        // Stopped, so that no walk begun beside the herd goes on after it is put in the far corner.
        run.createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "stop", f.id) == 1, "Stopped"));
        if (kind == Kind.RESTART) {
            run.createAndAdd(() -> f.runtime.stop())
                    .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Stopped for the restart"))
                    .createAndAdd(() -> { f.runtime = new PlayerRuntime(server, f.directory, NativePlayerSaves::read, writer -> writer); f.runtime.start(); })
                    .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Restarted"))
                    .createAndAdd(() -> context.assertTrue(f.runtime.nativeLifecycle(f.source, "connect", f.id) == 1, "Connected again"))
                    .createAndAdd(() -> f.established(context))
                    .createAndAdd(() -> context.assertTrue(f.runtime.atlasForFixtures(f.id) != null, "Its atlas read again"));
        }
        run.createAndAdd(() -> {
                    // STAGED: in the far corner, hurt, its bag empty but for the sword.
                    var player = f.player();
                    NativeFoodStockGameTests.set(player, at[0]);
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    if (kind == Kind.LEDGE) player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 24));
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    player.setHealth(kind == Kind.ELEVEN || kind == Kind.NOWHERE ? 11 : 6);
                    if (kind == Kind.NOWHERE) player.getHungerManager().setFoodLevel(5);
                    if (kind == Kind.SHUT) bedrock(context.getWorld(), at[1], 8);
                    if (kind == Kind.GONE) for (int i = 0; i < 2; i++) {
                        cows.get(i).refreshPositionAndAngles(at[2].getX() + 0.5, at[2].getY(), at[2].getZ() - 0.5 + i, 0, 0);
                    }
                    food[0] = 10;
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(at[0]), "In the far corner"))
                .createAndAdd(() -> {
                    ticks[0] = 0;
                    lines.clear();
                    struck[0] = -1;
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal again");
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    var player = f.player();
                    dead[0] = player == null || !player.isAlive();
                    if (!dead[0]) {
                        ate[0] |= player.getHungerManager().getFoodLevel() > food[0];
                        double old = Math.sqrt(player.getBlockPos().getSquaredDistance(at[1]));
                        nearOld[0] = Math.min(nearOld[0], old);
                        if (struck[0] < 0) nearNew[0] = Math.min(nearNew[0], Math.sqrt(player.getBlockPos().getSquaredDistance(at[2])));
                    }
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    boolean place = progress.contains("where it saw animals");
                    if (place && !toPlace[0]) { set[0]++; if (struck[0] >= 0) again[0]++; }
                    if (progress.contains("fight back") || place) toPlace[0] = place || toPlace[0];
                    else toPlace[0] = false;
                    boolean look = progress.contains(" for animals");
                    if (progress.contains("hurt and out of food") && errand[0] < 0) errand[0] = ticks[0];
                    if (!dead[0] && log[0] < 0 && player.getInventory().count(Items.OAK_LOG) > 0) log[0] = ticks[0];
                    if (look && firstLook[0] < 0) firstLook[0] = ticks[0];
                    if (look && struck[0] >= 0 && looked[0] < 0) looked[0] = ticks[0];
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (trail.length() < 700) trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    boolean over = dead[0] || ticks[0] >= WATCH || kind == Kind.NOWHERE && log[0] >= 0 || ate[0] && kind != Kind.GONE && kind != Kind.NEVER && kind != Kind.SHUT;
                    context.assertTrue(over, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    told[0] = (dead[0] ? "died" : ate[0] ? "ate" : "did not eat") + " at " + ticks[0] + "; to the place " + set[0] + " times, " + again[0]
                            + " after striking it off at " + struck[0] + "; its first look at " + firstLook[0] + ", the next after at " + looked[0]
                            + "; a log at " + log[0] + ", the errand's first step at " + errand[0] + "; nearest the old place " + Math.round(nearOld[0]) + ", the box before that " + Math.round(nearNew[0]) + "; lines " + lines + "; steps" + trail;
                    KindredMod.LOGGER.info("Herd memory fixture {}: {}", name, GameTestMessages.cap(told[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    String t = GameTestMessages.cap(told[0]);
                    context.assertTrue(!dead[0], "Alive: " + t);
                    switch (kind) {
                        case HERD, RESTART, ELEVEN, LEDGE -> context.assertTrue(ate[0], "It ate: " + t);
                        case GONE -> {
                            context.assertTrue(nearOld[0] <= THERE, "It went where it saw them: " + t);
                            context.assertTrue(struck[0] >= 0, "The place struck off: " + t);
                            context.assertTrue(again[0] == 0, "Not gone back to: " + t);
                            context.assertTrue(nearNew[0] > THERE, "Not to where they are now: " + t);
                            context.assertTrue(looked[0] >= 0 && looked[0] <= struck[0] + ON, "On to a new look: " + t);
                        }
                        case SHUT -> {
                            context.assertTrue(set[0] >= 1, "It set off for the place: " + t);
                            context.assertTrue(struck[0] >= 0, "The place left: " + t);
                            context.assertTrue(again[0] == 0, "Not set off for again: " + t);
                            context.assertTrue(looked[0] >= 0 && looked[0] <= struck[0] + ON, "On to a new look: " + t);
                        }
                        case NOWHERE -> {
                            context.assertTrue(log[0] >= 0 && log[0] <= WORK, "Its work gone on with: " + t);
                            context.assertTrue(errand[0] < 0, "No errand before it: " + t);
                        }
                        case NEVER -> context.assertTrue(firstLook[0] >= 0 && firstLook[0] <= FIRST && set[0] == 0, "A look as before: " + t);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Ground {@value #LEDGE} up in bedrock, {@code r} out from under {@code at}: no walk goes up it and no pick digs into it. */
    private static void ledge(ServerWorld world, BlockPos at, int r) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -LEDGE; y < 0; y++) world.setBlockState(at.add(x, y, z), Blocks.BEDROCK.getDefaultState());
    }

    /** The paddock's wall in bedrock, its gap shut and its foot too. */
    private static void bedrock(ServerWorld world, BlockPos at, int r) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.abs(x) != r && Math.abs(z) != r) continue;
            for (int y = -4; y < 4; y++) world.setBlockState(at.add(x, y, z), Blocks.BEDROCK.getDefaultState());
        }
    }

    /** A wall of stone four high round {@code at}, {@code r} off, with a gap three wide at its corner toward the far corner (-1), away from it (1) or none (0). */
    private static void paddock(ServerWorld world, BlockPos at, int r, int gap) {
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (Math.abs(x) != r && Math.abs(z) != r || gap != 0 && gap * (x + z) >= 2 * r - 2) continue;
            for (int y = 0; y < 4; y++) world.setBlockState(at.add(x, y, z), Blocks.STONE.getDefaultState());
        }
    }
}
