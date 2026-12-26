package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
 * A climb whose walk to its nearest wall is refused goes to another, or does something else (F-25c6k23).
 *
 * <p>STAGED: a room four high in rock, the player in its open middle with a stone pickaxe, eight health, food at five and nothing
 * to eat, by day, so it climbs for food. Its nearest wall is two east, the cell before it floored with magma: open, and no ground a
 * walk will end on.
 */
public final class NativeRefusedWallGameTests implements FabricGameTest {
    /** The time looked at, and how many refusals of one walk to a wall it may take. */
    private static final int WINDOW = 600, REFUSED_MOST = 10;

    /**
     * In plain terms: hungry in a cave room, a player goes up for food. The nearest wall is one it can't walk up to, so it goes to
     * the other and digs its way up there, rather than ask for the first over and over.
     *
     * Technical: F-25c6k23, from e40c13: 606 Kindred was refused one wall 1,067 times and 8675309 Kindred 558, in 6.4 minutes.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "refusedWall", tickLimit = 1_200)
    public void refusedItsNearestWallItClimbsFromTheNext(TestContext context) {
        play(context, "Otherwall", true, 3);
    }

    /**
     * In plain terms: the same room with no other wall near. It says so and does something else.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "refusedWallOnly", tickLimit = 1_200)
    public void withNoOtherWallNearItDoesSomethingElse(TestContext context) {
        play(context, "Nowall", true, 4);
    }

    /**
     * In plain terms: the guard. The nearest wall can be walked up to: it climbs from there as it always has.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "refusedWallNone", tickLimit = 1_200)
    public void withItsNearestWallInReachItClimbsAsBefore(TestContext context) {
        play(context, "Nearwall", false, 3);
    }

    private static void play(TestContext context, String name, boolean magma, int west) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        long[] at = {-1};
        int[] climbed = {-1};
        BlockPos[] p = new BlockPos[1];
        long[] laid = new long[1];
        List<String> refused = watch(context, name);
        context.runAtEveryTick(() -> {
            if (at[0] >= 0 && climbed[0] < 0 && f.player() != null && f.player().isOnGround() && f.player().getBlockY() >= p[0].getY() + 2) climbed[0] = (int) (context.getTick() - at[0]);
        });
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    ground(context, p[0], magma, west);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.getInventory().clear();
                    player.getInventory().setStack(0, new ItemStack(Items.STONE_PICKAXE));
                    player.setHealth(8);
                    player.getHungerManager().setFoodLevel(5);
                    player.getHungerManager().setSaturationLevel(0);
                    laid[0] = context.getTick();
                })
                .createAndAdd(() -> FixtureGround.roofed(context, f.player().getBlockPos().up(), laid[0]))
                .createAndAdd(() -> {
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    at[0] = context.getTick();
                })
                .createAndAdd(() -> {
                    long since = context.getTick() - at[0];
                    context.assertTrue(since > WINDOW, "The time looked at");
                    long walls = refused.stream().filter(l -> l.contains(": to the wall]")).count();
                    KindredMod.LOGGER.info("Refused wall {}: {} walk(s) to a wall refused in {} ticks; two up after {}; {}", name, walls, since, climbed[0],
                            f.runtime.panelBots(Actor.console()).getFirst().goalProgress());
                    if (walls > REFUSED_MOST) throw new net.minecraft.test.GameTestException(walls + " walks to a wall refused in " + since + " ticks");
                    if (west <= 3 && climbed[0] < 0) throw new net.minecraft.test.GameTestException("Not two up in " + since + " ticks");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Rock, and the room in it: from {@code west} cells west to one east, nine north to south, four high; {@code magma} under the cell before its east wall. */
    private static void ground(TestContext context, BlockPos p, boolean magma, int west) {
        var world = context.getWorld();
        FixtureGround.keep(context, p.add(-5, -2, -5), p.add(5, 9, 5));
        for (BlockPos at : BlockPos.iterate(p.add(-5, -2, -5), p.add(5, 9, 5))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            boolean room = x >= -west && x <= 1 && Math.abs(z) <= 4 && y >= 0 && y <= 3;
            world.setBlockState(at, (room ? Blocks.AIR : Blocks.STONE).getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        if (magma) world.setBlockState(p.add(1, -1, 0), Blocks.MAGMA_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    /** This player's refused walks, from now to the test's end. */
    private static List<String> watch(TestContext context, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("refused-wall-" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.contains(name + " native_goto BLOCKED")) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
