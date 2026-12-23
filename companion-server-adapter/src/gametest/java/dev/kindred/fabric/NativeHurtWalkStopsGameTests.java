package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a badly hurt player out walking stops its walk when it has decided to get away from a mob that shoots at it,
 * and does that, instead of walking on in the open until it is dead (F-25c4ey2).
 *
 * Technical: F-25c4ey2, STAGED. On e40c13 and e40c14 9 of 163 deaths came with the plan saying fight back, 8 to 145 ticks long,
 * while the walk or work from before ran on; a skeleton's in four. Under six health a running step stopped only for a mob on foot
 * in reach. Here a field of grass, {@value #HALF} each way, day held; the player at {@value #HURT} health and food 10, where nothing heals, a
 * stone sword and 16 cobblestone, on its own goal. Hurt and out of food it walks out to look for animals. Once such a walk has run
 * {@value #WALKED} ticks a skeleton with a bow and a helmet stands {@value #OFF} off to the side of it, the player its target.
 *
 * Criteria, committed before any run:
 * <ul>
 *   <li>(a) Shotat: pass if the walk ends within {@value #STOP} ticks of the plan first naming a step against the skeleton, and another
 *   step is running within {@value #BEGUN} of it. Main is expected to fail at least 7 of 10; the branch passes at least 19 of 20,
 *   and 40 of 40 to join CI. Its death within the watch is told beside it, not judged.</li>
 *   <li>(b) Walled, a guard: a wall of stone four high between them, on all four sides of the skeleton. Pass: in {@value #WATCH} ticks no walk ends for this rule. Main at least 9 of
 *   10, the branch as (a).</li>
 *   <li>(c) Eater, a guard: it has one bread and has begun to eat it as the skeleton comes. Pass: it finishes: its food rises within
 *   {@value #EATEN} ticks. Main at least 9 of 10, the branch as (a).</li>
 *   <li>(d) Aheadof, the case that shows whether stopping is worth it (the lead's): as (a), but two, as 606 Sol had: one {@value #AHEAD} ahead of its walk and {@value #BY}
 *   to the side, one some 9 off, half to the other side. In the nine deaths the mob stood ahead of the walk or beside it, and in eight the player died nearer to it than
 *   where it had decided; 606 Sol walked 11 blocks almost straight at one 17 off. No bar of 7 in 10,
 *   since main lives through it more often than not: 40 runs a side in turns on one machine, health at {@value #WATCH} ticks, a death as 0. The
 *   change lands only if it has fewer deaths (Fisher) or more health (rank test) than main at one-sided p of 0.05 or less, the
 *   other not worse at p below 0.10, and neither worse in (a) at p below 0.10, its 40 against main's 20. If not, the row closes,
 *   with no second staging (the lead's line, set before the count). This case passes if the player is alive, and does not join CI.</li>
 * </ul>
 * Staging of (b) amended after one run of a count, which was begun again from nothing on both sides, the criteria unchanged: the wall
 * was a straight one, the player's looks took it round its end, the skeleton came round too, and it was in plain sight 8 off.
 */
public final class NativeHurtWalkStopsGameTests implements FabricGameTest {
    static final int HALF = 44, HURT = 5, WALKED = 20, OFF = 12, STOP = 10, BEGUN = 20, WATCH = 200, EATEN = 60, AHEAD = 17, BY = 3;
    private static final int MID = 60;

    private enum Kind { SHOT, WALL, EATS, AHEAD }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtWalkShot", tickLimit = 1600)
    public void shotAtOnItsWalkItStopsAndDoesWhatItDecided(TestContext context) { run(context, "Shotat", Kind.SHOT); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtWalkWalled", tickLimit = 1600)
    public void behindAWallTheSkeletonDoesNotStopItsWalk(TestContext context) { run(context, "Walled", Kind.WALL); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtWalkEats", tickLimit = 1600)
    public void eatingItFinishesItsFood(TestContext context) { run(context, "Eater", Kind.EATS); }

    @GameTest(templateName = FixtureGround.WIDE, skyAccess = true, batchId = "hurtWalkAhead", tickLimit = 1600)
    public void withTheSkeletonAheadOfItsWalkItComesThroughAlive(TestContext context) { run(context, "Aheadof", Kind.AHEAD); }

    private static void run(TestContext context, String name, Kind kind) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, 1500);
        SkeletonEntity[] skeleton = {null, null};
        int[] ticks = {-1}, walking = {0}, decided = {-1}, ended = {-1}, begun = {-1}, byRule = {0}, lastEnd = {-9}, fed = {-1}, food = {0};
        boolean[] dead = {false}, said = {false};
        float[] health = {0};
        String[] walk = {""}, told = {""}, plan = {""}, why = {""};
        List<String> ends = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("hurtWalk" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (ticks[0] < 0 || !line.contains(name)) return;
                if (line.contains("(F-25c4ey2)")) byRule[0]++;
                if (line.startsWith(name + " native_goto ") && line.contains("[Explore ")) {
                    lastEnd[0] = ticks[0];
                    if (decided[0] >= 0 && ended[0] < 0) { ended[0] = ticks[0]; why[0] = line; }
                    if (ends.size() < 8) ends.add("@" + ticks[0] + " " + line);
                }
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
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    NativeFoodStockGameTests.ground(context, world, o.add(-HALF, 0, -HALF), o.add(HALF, 0, HALF));
                    NativeFoodStockGameTests.set(f.player(), o);
                    f.player().getInventory().setStack(0, new ItemStack(Items.STONE_SWORD));
                    f.player().getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 16));
                    if (kind == Kind.EATS) f.player().getInventory().setStack(2, new ItemStack(Items.BREAD));
                    f.player().getHungerManager().setFoodLevel(10);
                    f.player().getHungerManager().setSaturationLevel(0);
                    f.player().setHealth(HURT);
                    food[0] = 10;
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    if (kind == Kind.EATS) context.assertTrue(player.isUsingItem(), "Eating");
                    else {
                        boolean on = progress(f).contains("Explore ") && player.getVelocity().horizontalLengthSquared() > 1e-3;
                        walking[0] = on ? walking[0] + 1 : 0;
                        context.assertTrue(walking[0] >= WALKED, "On its walk to look for animals: " + progress(f));
                    }
                    walk[0] = f.runtime.nativeTaskForTest(f.id)[0];
                    // STAGED: to the side of its way that is nearer the middle, so that it stands on the field.
                    var way = player.getVelocity().multiply(1, 0, 1);
                    way = way.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : way.normalize();
                    BlockPos o = context.getAbsolutePos(new BlockPos(MID, 8, MID));
                    Vec3d side = new Vec3d(-way.z, 0, way.x), in = Vec3d.ofBottomCenter(o).subtract(player.getPos());
                    if (side.dotProduct(in) < 0) side = side.negate();
                    Vec3d at = player.getPos().add(side.multiply(kind == Kind.AHEAD ? BY : OFF)).add(way.multiply(kind == Kind.AHEAD ? AHEAD : 4));
                    var world = context.getWorld();
                    if (kind == Kind.WALL) {
                        BlockPos shut = BlockPos.ofFloored(at);
                        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 4; y++) {
                            if (Math.abs(x) == 2 || Math.abs(z) == 2) world.setBlockState(shut.add(x, y, z), Blocks.STONE.getDefaultState());
                        }
                    }
                    // In (d) a second one, as 606 Sol had: nearer, half to the side.
                    Vec3d[] stands = kind == Kind.AHEAD ? new Vec3d[] {at, player.getPos().add(side.multiply(-7)).add(way.multiply(5))} : new Vec3d[] {at};
                    for (int i = 0; i < stands.length; i++) {
                        skeleton[i] = FixtureGround.hostile(context, EntityType.SKELETON, context.getRelative(stands[i]));
                        skeleton[i].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                        skeleton[i].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                        skeleton[i].setTarget(player);
                    }
                    ticks[0] = 0;
                })
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    ticks[0]++;
                    var player = f.player();
                    dead[0] |= player == null || !player.isAlive();
                    if (!dead[0]) {
                        if (player.getHungerManager().getFoodLevel() > food[0] && fed[0] < 0) fed[0] = ticks[0];
                        String now = progress(f);
                        if (decided[0] < 0 && now.contains("fight back") && now.contains("skeleton")) {
                            decided[0] = ticks[0];
                            plan[0] = now;
                            // Its line is read a tick after it was decided: a walk ended in that tick ended for it.
                            if (lastEnd[0] >= ticks[0] - 2) ended[0] = lastEnd[0];
                            walk[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        }
                        String[] task = f.runtime.nativeTaskForTest(f.id);
                        if (decided[0] >= 0 && begun[0] < 0 && !task[0].isEmpty() && !task[0].equals(walk[0])
                                && !Set.of("COMPLETED", "BLOCKED", "CANCELLED").contains(task[1])) begun[0] = ticks[0];
                    }
                    context.assertTrue(dead[0] || ticks[0] >= WATCH, "Watching: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    if (!said[0]) {
                        said[0] = true;
                        told[0] = "decided at " + decided[0] + " (" + plan[0] + "), the walk ended at " + ended[0] + ", another step at " + begun[0] + "; stopped by the rule " + byRule[0]
                                + "; fed at " + fed[0] + "; " + (dead[0] ? "died at " + ticks[0] : "alive, health " + f.player().getHealth()) + "; walks' ends " + ends;
                        health[0] = dead[0] ? 0 : f.player().getHealth();
                        KindredMod.LOGGER.info("Hurt walk fixture {}: {}", name, GameTestMessages.cap(told[0]));
                        for (var one : skeleton) if (one != null) one.discard();
                        f.runtime.stop();
                    }
                    String t = GameTestMessages.cap(told[0]);
                    switch (kind) {
                        case SHOT -> {
                            context.assertTrue(decided[0] >= 0, "Not tested: it never decided against the skeleton: " + t);
                            context.assertTrue(ended[0] >= 0 && ended[0] - decided[0] <= STOP, "Its walk stops: " + t);
                            context.assertTrue(begun[0] >= 0 && begun[0] - decided[0] <= BEGUN, "What it decided begins: " + t);
                        }
                        case AHEAD -> context.assertTrue(!dead[0], "Alive: " + t);
                        case WALL -> context.assertTrue(byRule[0] == 0 && !dead[0], "Its walks go on: " + t);
                        case EATS -> context.assertTrue(fed[0] >= 0 && fed[0] <= EATEN, "It finishes its food: " + t);
                    }
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        var bots = f.runtime.panelBots(Actor.console());
        return bots.isEmpty() ? "" : bots.getFirst().goalProgress();
    }
}
