package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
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

/** The walk to a fortress it saw (F-25c6n). */
public final class NativeFortressWalkGameTests implements FabricGameTest {

    /** Walk and made way given by turns more often than this, with no stall declared, is the alternation. */
    private static final int MAX_TURNS = 6;

    /**
     * In plain terms: in the Nether, an AI player that has seen a fortress across a trench of lava, the brick it saw set in
     * a wall where nothing can stand, does not keep switching between walking there and making a way there.
     *
     * Technical: F-25c6n. e40c7 303 Kindred's walk to the fortress it saw was asked at the brick itself ("goal standable
     * false, on nether_bricks", 474 lines) and alternated with making a way, `toFortress` resetting `fortressWalkFrom` on
     * every call so the stall was never counted. STAGED: the player crosses into the Nether through a lit portal on its
     * own End goal (stocked for it, as {@link NativeStrongholdGameTests#stockedForTheNether} stocks it: 64 cobblestone for
     * a bridge); there, in cleared air, it is set (the setting STAGED) on netherrack (x -6..3, z -6..6) at its end of a
     * trench of lava six wide (x 4..9, too wide to jump, so only a made way crosses it) with netherrack beyond it (x 10..38), and a wall of nether bricks three high at x 34 (past
     * the 24 blocks within which the blaze stage walks to bricks itself)
     * (z -2..2), whose nearest brick has brick above it. Day, no mobs. Watches 1000 ticks: fails if its steps turn between
     * "Walk to the fortress" and "Make a way to the fortress" more than {@link #MAX_TURNS} times. Logs the turns, the
     * stall line (F-25c6n) if any, and how far it got.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressWalkSeenBrick", tickLimit = 4400)
    public void aFortressSeenAcrossLavaIsWalkedToOrMadeAWayToNotBothByTurns(TestContext context) {
        String name = "Fortwalk";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> steps = watch(context, "fortressWalk", name);
        BlockPos[] p = new BlockPos[1];
        int[] ticks = {0};
        double[] farthest = {-99};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    NativeStrongholdGameTests.litPortal(context);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    BlockPos here = player.getBlockPos();
                    p[0] = new BlockPos(here.getX() + 30, 90, here.getZ());
                    // Kept and put back as the case ends, passed or failed (as F-25c6m5 does the blaze-reach hall): its trench
                    // and brick wall left standing in the Nether were a fortress to the next test to come out by them.
                    FixtureGround.keep(context, nether, p[0].add(-8, -3, -10), p[0].add(40, 8, 10));
                    stand(nether, p[0], true);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> stand(nether, built, false));
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                    player.fallDistance = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || p[0] == null || pl.getServerWorld().getRegistryKey() != World.NETHER) return;
                        ticks[0]++;
                        if (pl.isAlive()) farthest[0] = Math.max(farthest[0], pl.getX() - p[0].getX());
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(ticks[0] >= 1000, "Watched " + ticks[0] + " of 1000 ticks");
                    int turns = 0;
                    String last = null;
                    for (String l : steps) {
                        String kind = l.contains("- Walk to the fortress") ? "walk" : l.contains("- Make a way to the fortress") ? "make" : null;
                        if (kind == null) continue;
                        if (last != null && !kind.equals(last)) turns++;
                        last = kind;
                    }
                    long stall = steps.stream().filter(l -> l.contains("(F-25c6n)")).count();
                    KindredMod.LOGGER.info("Fortress walk ({}): {} turns between walk and made way; {} F-25c6n line(s); got to x {}; steps {}", name, turns, stall,
                            String.format("%.1f", farthest[0]), steps.size());
                    context.assertTrue(turns <= MAX_TURNS, GameTestMessages.cap(name + " turned between walking to the fortress and making a way " + turns
                            + " times (F-25c6n lines " + stall + "): " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The stand round {@code p}, the player's feet (STAGED, in the Nether): air cleared over x -8..40, z -10..10, from 3
     * below to 8 above, netherrack 2 below throughout; the floor netherrack at x -6..3 and x 10..38 (z -6..6), lava in the
     * floor's place at x 4..9; nether bricks at x 34, z -2..2, from the floor's level up three. With {@code build} false
     * the chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, boolean build) {
        for (int cx = (p.getX() - 8) >> 4; cx <= (p.getX() + 40) >> 4; cx++)
            for (int cz = (p.getZ() - 10) >> 4; cz <= (p.getZ() + 10) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(-8, -3, -10), p.add(40, 8, 10))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            boolean span = Math.abs(dz) <= 6;
            var state = Blocks.AIR.getDefaultState();
            if (dy == -2 || dy == -3) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -1 && span && (dx >= -6 && dx <= 3 || dx >= 10 && dx <= 38)) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -1 && span && dx >= 4 && dx <= 9) state = Blocks.LAVA.getDefaultState();
            else if (dx == 34 && Math.abs(dz) <= 2 && dy >= 0 && dy <= 2) state = Blocks.NETHER_BRICKS.getDefaultState();
            world.setBlockState(at, state);
        }
    }

    /** The player's goal steps, step outcomes and F-25c6n lines, as logged. */
    private static List<String> watch(TestContext context, String label, String name) {
        List<String> steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " goal at ") || line.startsWith(name + " fortress ") || line.startsWith(name + " died at ")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return steps;
    }
}
