package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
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

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a hungry player whose meat falls down a hole beside it goes and gets it, if it can walk down there, and lets it
 * go if it fell into lava or down a deep shaft (F-25c6j3a).
 *
 * Technical: F-25c6j3a, STAGED. Forager's run 15 of F-25c6j2a's forty killed a cow at the rim of its own dug stair and asked for the walk
 * to the beef while it fell: its cell was air, the walk was refused, the food set aside, and it came to rest out of sight. A
 * field of grass over stone, {@value #HALF} each way, day held, no animal. The player stands with 6 health and food 10, a stone sword and
 * nothing to eat. STAGED: in the tick its goal is set going one raw beef is let fall over the hole, {@value #OFF} blocks off, from just
 * over the rim, as a cow killed there leaves it.
 *
 * Criteria (committed before any run; this commit is named in F-25c6j3a's evidence).
 * <ul>
 *   <li>(a) Rimside: the hole is a stair's foot, two deep, one wide, walked down into from its far end; from the rim its floor
 *   is out of sight. Pass: it has eaten the beef (its food rises) within {@value #EATEN} ticks and lives. Main is expected to fail at least 7 of
 *   10; the branch passes 40 of 40. The limit is arithmetic: the refusal 20, the walk round and down 12 blocks at 4.3 a second 56,
 *   a pass's latency 20 and the eating 32, some 128; twice that is 256.</li>
 *   <li>(b) Lavaside, a guard: the hole is a pit three deep with lava on its floor. Pass: it lives, its feet never come
 *   below the rim, and it looks for animals within {@value #ON} ticks (the 100 the food is looked for, 20 for the refusal, 30 to come near, twice).
 *   Main at least 9 of 10; the branch 40 of 40.</li>
 *   <li>(c) Wellside, a guard: the hole is a shaft eight deep and one wide. Pass as (b). Main at least 9 of 10; the branch 40 of 40.</li>
 *   <li>(d) Bothside: as (a), and a second raw beef lies at rest on the grass 4 blocks the other way. Pass: it eats the one at rest
 *   before it goes below the rim, and has eaten both within {@value #BOTH} ticks, and lives. The limit: (a)'s 128, and the other's walk
 *   there and back 38, a pass 20 and the eating 32, some 218; twice that is 436. Main is expected to fail at least 7 of 10; the branch
 *   passes 40 of 40. Added at the lead's word before any count or run of it.</li>
 * </ul>
 */
public final class NativeFallingFoodGameTests implements FabricGameTest {
    static final int HALF = 20, OFF = 3, EATEN = 256, ON = 300, BOTH = 436, WATCH = 500;
    private static final int MID = 60;

    private enum Kind { STAIR, LAVA, WELL, BOTH }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fallingFoodRimside", tickLimit = WATCH + 700)
    public void meatFallenDownAStairItCanWalkIsFetchedAndEaten(TestContext context) { run(context, "Rimside", Kind.STAIR); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fallingFoodLavaside", tickLimit = WATCH + 700)
    public void meatFallenIntoLavaIsLetGo(TestContext context) { run(context, "Lavaside", Kind.LAVA); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fallingFoodWellside", tickLimit = WATCH + 700)
    public void meatFallenDownADeepShaftIsLetGo(TestContext context) { run(context, "Wellside", Kind.WELL); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "fallingFoodBothside", tickLimit = WATCH + 700)
    public void meatAtRestIsEatenBeforeTheMeatThatFell(TestContext context) { run(context, "Bothside", Kind.BOTH); }

    private static void run(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 600);
        List<String> lines = new CopyOnWriteArrayList<>();
        int[] ticks = {0}, ate = {-1}, look = {-1}, lowest = {99}, first = {99}, both = {-1};
        boolean[] dead = {false};
        BlockPos[] at = new BlockPos[1];
        StringBuilder trail = new StringBuilder();
        String[] last = {""}, told = {""};
        var appender = new AbstractAppender("fallingFood" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name) && (line.contains("(F-25c6j3)") || line.contains("(F-25c6j3a)")) && lines.size() < 8) lines.add("@" + ticks[0] + " " + line);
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
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 10, MID));
                    NativeFoodStockGameTests.ground(context, world, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    at[0] = o;
                    hole(world, o, kind);
                    var player = f.player();
                    NativeFoodStockGameTests.set(player, o.add(OFF, 0, 0));
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    player.getHungerManager().setFoodLevel(10);
                    player.getHungerManager().setSaturationLevel(0);
                    player.setHealth(6);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.runtime.atlasForFixtures(f.id) != null, "Set in place, its atlas read"))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                    // STAGED: the beef let fall over the hole.
                    var beef = new ItemEntity(context.getWorld(), at[0].getX() + 0.5, at[0].getY() + 0.9, at[0].getZ() + 0.5, new ItemStack(Items.BEEF, 1), 0, 0, 0);
                    context.getWorld().spawnEntity(beef);
                    FixtureGround.whenDone(context, beef::discard);
                    if (kind == Kind.BOTH) {
                        var lies = new ItemEntity(context.getWorld(), at[0].getX() + OFF + 4.5, at[0].getY(), at[0].getZ() + 0.5, new ItemStack(Items.BEEF, 1), 0, 0, 0);
                        context.getWorld().spawnEntity(lies);
                        FixtureGround.whenDone(context, lies::discard);
                    }
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    var player = f.player();
                    dead[0] = player == null || !player.isAlive();
                    if (!dead[0]) {
                        if (player.getHungerManager().getFoodLevel() > 10 && ate[0] < 0) { ate[0] = ticks[0]; first[0] = lowest[0]; }
                        if (player.getHungerManager().getFoodLevel() >= 15 && both[0] < 0) both[0] = ticks[0];
                        lowest[0] = Math.min(lowest[0], player.getBlockY() - at[0].getY());
                    }
                    var bots = f.runtime.panelBots(Actor.console());
                    String progress = bots.isEmpty() ? last[0] : bots.getFirst().goalProgress();
                    if (progress.contains(" for animals") && look[0] < 0) look[0] = ticks[0];
                    if (!progress.equals(last[0])) {
                        last[0] = progress;
                        if (trail.length() < 700) trail.append(" @").append(ticks[0]).append(' ').append(progress).append(';');
                    }
                    context.assertTrue(dead[0] || ticks[0] >= WATCH || (kind == Kind.BOTH ? both[0] : ate[0]) >= 0, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    told[0] = (dead[0] ? "died" : "alive") + " at " + ticks[0] + "; ate at " + ate[0] + "; its first look at " + look[0] + "; lowest " + lowest[0]
                            + "; both at " + both[0] + ", lowest before the first " + first[0]
                            + "; lines " + lines + "; steps" + trail;
                    KindredMod.LOGGER.info("Falling food fixture {}: {}", name, GameTestMessages.cap(told[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> {
                    String t = GameTestMessages.cap(told[0]);
                    context.assertTrue(!dead[0], "Alive: " + t);
                    if (kind == Kind.STAIR) context.assertTrue(ate[0] >= 0 && ate[0] <= EATEN, "The beef eaten: " + t);
                    else if (kind == Kind.BOTH) {
                        context.assertTrue(first[0] >= 0, "The one at rest first: " + t);
                        context.assertTrue(both[0] >= 0 && both[0] <= BOTH, "Both eaten: " + t);
                    } else {
                        context.assertTrue(lowest[0] >= 0, "Not down after it: " + t);
                        context.assertTrue(look[0] >= 0 && look[0] <= ON, "On to a look: " + t);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The hole at {@code o}, one wide: the foot of a stair that comes down to it from the side away from the player, or a pit over lava, or a deep shaft. */
    private static void hole(ServerWorld world, BlockPos o, Kind kind) {
        int deep = switch (kind) { case STAIR, BOTH -> 2; case LAVA -> 3; case WELL -> 8; };
        for (int y = 1; y <= deep; y++) world.setBlockState(o.down(y), Blocks.AIR.getDefaultState());
        if (kind == Kind.STAIR || kind == Kind.BOTH) world.setBlockState(o.add(-1, -1, 0), Blocks.AIR.getDefaultState());
        if (kind == Kind.LAVA) world.setBlockState(o.down(deep), Blocks.LAVA.getDefaultState());
    }
}
