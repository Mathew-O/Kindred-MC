package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: an AI player on a magma block with nowhere beside it to step to crouches, so the hot floor does not hurt it, and walks off; it does not
 * stand there with everything it tries called off until it is dead.
 *
 * Technical: F-25c6n15. Magma under it is a hazard; with none of the eight cells beside it one to step to, the hazard interrupt cancelled every task and gave none in its place. e40c14's
 * 101 Kindred (268172) died so, and on RUNNER 2's scene of its first death (218482) main died 7 of 10.
 *
 * STAGED on the test's own plot, by day, no mobs: a walled way one wide, its first four cells magma, health {@value #HEALTH}, food {@value #FOOD} (it does not heal), standing on the first; a walk to the way's
 * far end asked of it whenever it has nothing to do, as its plan would.
 *
 * Criteria, fixed before any counted run, over {@value #WATCH} ticks:
 * <ul>
 * <li>Hotlevel, Hotdown, Hotup: solid ground after the magma, on its level, one down, one up. Passes when it stands on it, alive. Each kept if the code without the change fails at least 7 of 10; the
 * change at least 19 of 20.</li>
 * <li>Hotnowhere: magma all the way. Passes when it is alive at the end. The same bar.</li>
 * <li>Hotfire: as Hotlevel at full health, with a skeleton in the end wall, its helmet on, shooting along the way (a STAGING ERROR if it is never seen). Passes as Hotlevel. The change at least 19 of 20; the count without reported. By {@link NativePlayerBody}'s
 * rule it walks upright here.</li>
 * <li>Hotbeside: only its first cell magma. Passes when it is off it within {@value #BESIDE} ticks with no line of F-25c6n15's. The code without at least 9 of 10; the change 19 of 20.</li>
 * <li>Hotshaft: F-25c6d's shaft, magma at its foot and stone two high round it, health {@value #SHAFT_HEALTH}, a stone pickaxe, bread, a goal of its own running. Passes when it is alive at the end, has stood on ground
 * that does not burn outside the shaft, and no more than {@value #SHAFT_CANCELS} tasks were called off for the hazard. The code without fails at least 7 of 10; the change 40 of 40.</li>
 * </ul>
 */
public final class NativeHotFloorGameTests implements FabricGameTest {
    static final int WATCH = 600, BESIDE = 60, HEALTH = 10, FOOD = 17, SHAFT_HEALTH = 20, SHAFT_CANCELS = 5;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorLevel", tickLimit = 1200)
    public void onMagmaWithGroundFartherOnItWalksOff(TestContext context) { run(context, "Hotlevel", 4, 0); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorDown", tickLimit = 1200)
    public void onMagmaWithGroundOneDownItStepsDown(TestContext context) { run(context, "Hotdown", 4, -1); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorUp", tickLimit = 1200)
    public void onMagmaWithGroundOneUpItClimbsOff(TestContext context) { run(context, "Hotup", 4, 1); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorNowhere", tickLimit = 1200)
    public void onMagmaWithNoWayOffItLives(TestContext context) { run(context, "Hotnowhere", 6, 0); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorBeside", tickLimit = 1200)
    public void onMagmaWithGroundBesideItStepsOffAsBefore(TestContext context) { run(context, "Hotbeside", 1, 0); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorFire", tickLimit = 1200)
    public void onMagmaUnderFireItWalksOffAlive(TestContext context) { run(context, "Hotfire", 4, 0); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hotFloorShaft", tickLimit = 1200)
    public void inAShaftOnMagmaItGetsItselfOutAndItsTasksAreNotCalledOffForGood(TestContext context) {
        final int mid = 8;
        String name = "Hotshaft";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        java.util.concurrent.atomic.AtomicInteger cancelled = new java.util.concurrent.atomic.AtomicInteger();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("hotFloor" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " native_") && line.contains("CANCELLED: Hazard/threat detected")) cancelled.incrementAndGet();
            }
        };
        var logging = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logging.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logging.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logging.updateLoggers(); appender.stop(); });
        BlockPos[] at = new BlockPos[1];
        int[] tick = {0}, out = {-1};
        String[] end = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> {
                    FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(mid - 6, 0, mid - 6)), context.getAbsolutePos(new BlockPos(mid + 6, 8, mid + 6)));
                    for (int x = mid - 6; x <= mid + 6; x++) for (int z = mid - 6; z <= mid + 6; z++) {
                        context.setBlockState(x, 0, z, Blocks.STONE);
                        context.setBlockState(x, 1, z, Blocks.STONE);
                        for (int y = 2; y <= 8; y++) context.setBlockState(x, y, z, Blocks.AIR);
                    }
                    f.runtime.createNative(f.source, name);
                })
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    context.setBlockState(mid, 1, mid, Blocks.MAGMA_BLOCK);
                    for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        context.setBlockState(mid + d[0], 2, mid + d[1], Blocks.STONE);
                        context.setBlockState(mid + d[0], 3, mid + d[1], Blocks.STONE);
                    }
                    at[0] = context.getAbsolutePos(new BlockPos(mid, 2, mid));
                    var player = f.player();
                    player.refreshPositionAndAngles(at[0].getX() + 0.5, at[0].getY(), at[0].getZ() + 0.5, 0, 0);
                    player.setVelocity(Vec3d.ZERO);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.STONE_PICKAXE));
                    inventory.setStack(1, new net.minecraft.item.ItemStack(net.minecraft.item.Items.BREAD, 8));
                    player.setHealth(SHAFT_HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, dev.kindred.core.survival.SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (end[0] == null) {
                        tick[0]++;
                        boolean dead = !player.isAlive();
                        if (!dead && out[0] < 0 && player.isOnGround() && !player.getBlockPos().equals(at[0])
                                && !player.getWorld().getBlockState(PlayerRuntime.supportOf(player)).isOf(Blocks.MAGMA_BLOCK)) out[0] = tick[0];
                        if (dead || tick[0] >= WATCH) {
                            String said = dead ? "failed: died" : out[0] < 0 ? "failed: still in the shaft" : cancelled.get() > SHAFT_CANCELS ? "failed: its tasks called off for the hazard" : "passed: out of the shaft";
                            end[0] = String.format(Locale.ROOT, "%s, %d ticks, health %.1f, out at %d, %d task(s) called off for the hazard", said, tick[0], player.getHealth(), out[0], cancelled.get());
                            KindredMod.LOGGER.info("Hot floor ({}): {}", name, end[0]);
                        }
                    }
                    context.assertTrue(end[0] != null, "Watching: " + tick[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(end[0].startsWith("passed"), GameTestMessages.cap(name + ": " + end[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** The way runs from x 1 to 6 at z 3, its floor at y 3 (feet 4); {@code hot} cells of magma, then stone {@code rise} over that level. */
    private static void run(TestContext context, String name, int hot, int rise) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("hotFloor" + name, null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " ") && line.contains("F-25c6n15")) lines.add(line);
            }
        };
        var logging = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logging.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logging.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logging.updateLoggers(); appender.stop(); });
        int[] tick = {0};
        String[] end = {null};
        boolean[] seen = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(1000);
                    for (int x = 0; x <= 7; x++) for (int z = 2; z <= 4; z++) for (int y = 1; y <= 7; y++) {
                        boolean way = z == 3 && x >= 1 && x <= 6;
                        int floor = x <= hot ? 3 : 3 + rise;
                        context.setBlockState(x, y, z, !way || y < floor ? Blocks.STONE : y > floor ? Blocks.AIR : x <= hot ? Blocks.MAGMA_BLOCK : Blocks.STONE);
                    }
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(1, 4, 3));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90, 0);
                    player.setVelocity(Vec3d.ZERO);
                    boolean fire = name.equals("Hotfire");
                    player.setHealth(fire ? 20 : HEALTH);
                    player.getHungerManager().setFoodLevel(FOOD);
                    player.getHungerManager().setSaturationLevel(0);
                    if (fire) {
                        // In an alcove in the end wall, on the way's own level, looking along it.
                        for (int y = 4; y <= 6; y++) context.setBlockState(7, y, 3, Blocks.AIR);
                        var skeleton = context.spawnEntity(net.minecraft.entity.EntityType.SKELETON, new BlockPos(7, 4, 3));
                        skeleton.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new net.minecraft.item.ItemStack(net.minecraft.item.Items.IRON_HELMET));
                        skeleton.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new net.minecraft.item.ItemStack(net.minecraft.item.Items.BOW));
                        skeleton.setPersistent();
                        skeleton.setTarget(player); // STAGED: set on the player.
                    }
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    if (end[0] == null) {
                        tick[0]++;
                        seen[0] |= player.isAlive() && PlayerRuntime.shooterSeen(player);
                        BlockPos goal = context.getAbsolutePos(new BlockPos(6, 4 + (hot >= 6 ? 0 : rise), 3));
                        String state = f.runtime.nativeTaskForTest(f.id)[1];
                        if (player.isAlive() && (state == null || Set.of("COMPLETED", "BLOCKED", "CANCELLED", "").contains(state)) && tick[0] % 10 == 0)
                            f.runtime.nativeTaskForFixtures(f.source, f.id, "native_goto", Map.of("x", String.valueOf(goal.getX()), "y", String.valueOf(goal.getY()), "z", String.valueOf(goal.getZ()),
                                    "range", "0.5", "partial", "true"));
                        boolean off = player.isAlive() && player.isOnGround() && !player.getWorld().getBlockState(PlayerRuntime.supportOf(player)).isOf(Blocks.MAGMA_BLOCK) && tick[0] > 2;
                        String said = null;
                        if (!player.isAlive()) said = "failed: died";
                        else if (off && hot < 6) said = hot > 1 || tick[0] <= BESIDE && lines.isEmpty() ? "passed: off it" : "failed: late, or by F-25c6n15's";
                        else if (tick[0] >= WATCH) said = hot >= 6 ? "passed: alive" : "failed: still on it";
                        if (said != null) {
                            if (name.equals("Hotfire") && !seen[0]) said = "STAGING ERROR: the skeleton never seen";
                            end[0] = String.format(Locale.ROOT, "%s, %d ticks, health %.1f, %.2f along; %d line(s): %s", said, tick[0], player.getHealth(),
                                    player.getX() - context.getAbsolutePos(new BlockPos(1, 4, 3)).getX() - 0.5, lines.size(), lines.isEmpty() ? "" : lines.getFirst());
                            KindredMod.LOGGER.info("Hot floor ({}): {}", name, end[0]);
                        }
                    }
                    context.assertTrue(end[0] != null, "Watching: " + tick[0]);
                })
                .createAndAdd(() -> {
                    context.assertTrue(end[0].startsWith("passed"), GameTestMessages.cap(name + ": " + end[0]));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
