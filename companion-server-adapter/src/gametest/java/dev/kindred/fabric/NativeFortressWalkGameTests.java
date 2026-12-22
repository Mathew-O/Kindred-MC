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

    /** The brick wall's x from the stand: past the blaze stage's own 24, within the 32 of its sight (F-25c6n4). */
    static final int WALL = 30;

    /**
     * In plain terms: in the Nether, an AI player that has seen a fortress across a trench of lava, the brick it saw set in
     * a wall where nothing can stand, does not keep switching between walking there and making a way there.
     *
     * Technical: F-25c6n. e40c7 303 Kindred's walk to the fortress it saw was asked at the brick itself ("goal standable
     * false, on nether_bricks", 474 lines) and alternated with making a way, `toFortress` resetting `fortressWalkFrom` on
     * every call so the stall was never counted. STAGED: the player crosses into the Nether through a lit portal on its
     * own End goal (stocked for it, as {@link NativeStrongholdGameTests#stockedForTheNether} stocks it: 64 cobblestone for
     * a bridge); there, in cleared air, it is set (the setting STAGED) on netherrack (x -6..3, z -6..6) at its end of a
     * trench of lava six wide (x 4..9, too wide to jump, so only a made way crosses it) with netherrack beyond it (x 10..38), and a wall of nether bricks three high at x {@value #WALL} (past
     * the 24 blocks within which the blaze stage walks to bricks itself, within the 32 it sees; F-25c6n4: at x 34, past
     * its sight, 4 runs in 20 never saw it and explored out into raw Nether, testing nothing)
     * (z -2..2), whose nearest brick has brick above it. Day, no mobs. Watches 1000 ticks: fails if its steps turn between
     * "Walk to the fortress" and "Make a way to the fortress" more than {@link #MAX_TURNS} times, or (F-25c6n4) if it never
     * asked either nor logged an F-25c6n line, the fortress walk not tested. The stand is sealed in bedrock (F-25c6n4):
     * explores out of it cut into raw Nether and its lava (two branches' deaths), which is not what this test is about.
     * The stand is built before it sets out (F-25c6n4a), where it comes out, a lit portal in it, set in sight's sections
     * ({@link #standFor}): its first tick in the Nether is in the stand and the wall is read early in its first sweep,
     * whatever the placement; the portal is taken away as it comes out, and it fails if it came out elsewhere.
     * Logs the turns, the stall line (F-25c6n) if any, and how far it got.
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
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    // F-25c6n4a: the stand built before it sets out, where it will come out, with a lit portal in it to
                    // come out by, so its first tick in the Nether is in the sealed stand, not on raw Nether; and set in
                    // the sections as its sight sweeps them, so the wall is read early in the first sweep whatever the
                    // placement (see standFor).
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = standFor(lit);
                    // The stand and its bedrock shell kept and put back as the case ends, passed or failed (F-25c6n4, the
                    // larger box over F-25c6n2's): left standing in the Nether, its trench and brick wall were a fortress to
                    // the next test to come out by them (as F-25c6m5 puts back the blaze-reach hall).
                    FixtureGround.keep(context, nether, p[0].add(-9, -4, -11), p[0].add(41, 9, 11));
                    stand(nether, p[0], true);
                    portal(context, nether, p[0]);
                    BlockPos built = p[0];
                    FixtureGround.whenDone(context, () -> stand(nether, built, false));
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
                    // Came out in the stand: the portal it came out by taken away, the stand as staged, it at its end.
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the stand: at " + player.getBlockPos() + ", the stand at " + p[0]);
                    stand(nether, p[0], true);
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
                    long asked = steps.stream().filter(l -> l.contains("- Walk to the fortress") || l.contains("- Make a way to the fortress")).count();
                    KindredMod.LOGGER.info("Fortress walk ({}): {} turns between walk and made way; {} F-25c6n line(s); got to x {}; steps {}", name, turns, stall,
                            String.format("%.1f", farthest[0]), steps.size());
                    // F-25c6n4: a run that never went for the fortress tested nothing; it fails as not tested, not passes.
                    context.assertTrue(asked > 0 || stall > 0, GameTestMessages.cap(name + " never walked to the fortress or made a way to it: not tested; got to x "
                            + String.format("%.1f", farthest[0]) + "; " + steps));
                    context.assertTrue(turns <= MAX_TURNS, GameTestMessages.cap(name + " turned between walking to the fortress and making a way " + turns
                            + " times (F-25c6n lines " + stall + "): " + steps));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * Where the stand goes for a portal lit at {@code lit} (F-25c6n4a): within 8 of the Nether's own scale of it, so the
     * portal built there is the one it comes out by, at x a multiple of 16, z 8 into its section and y 84 (4 into its
     * section). Its sight sweeps the 16-block sections round where it stands nearest first, those holding anything it
     * remembers read in full, six thousand blocks a tick, so a section two out came after whatever raw Nether lay nearer:
     * at x 30 in a section two out, after up to some twenty, it had bridged within 24 before reading it, varying with the
     * placement (CI, 2 runs in 3 of #607's; locally 1 in 6 with the stand at its arrival). So set, the floor, the trench
     * and the wall (x 16..31 of it, z and y in its own) lie in the section it stands in and the one east of it.
     */
    static BlockPos standFor(BlockPos lit) {
        return new BlockPos((int) Math.round(lit.getX() / 8.0 / 16.0) * 16, 84, Math.floorDiv(Math.floorDiv(lit.getZ(), 8), 16) * 16 + 8);
    }

    /**
     * How far across, each way from the stand, another test's portal is taken away before it sets out (F-25c6n4a1): the
     * game looks for a portal to come out by within 16 across of the Nether's own scale of the one it walks into, at any
     * height, and the stand is within 8 of that.
     */
    static final int PORTAL_SEARCH = 24;

    /**
     * A lit portal along Z with its interior at {@code p} and the cell south of it, in obsidian on the stand's floor: its
     * frame in the plane of {@code p}, nothing between its eyes there and the wall east. Any other portal the crossing could
     * come out by is taken away first, kept and put back as the case ends (F-25c6n4a1). One pre-staged crossing per batch:
     * two in one batch with stands within 24 of each other (their lit portals some 192 apart or less) would take away each
     * other's live portal. Every caller today has a batch of its own (F-25c6n5a's evidence lists them).
     */
    static void portal(TestContext context, ServerWorld world, BlockPos p) {
        FixtureGround.otherPortalsCleared(context, world, p, PORTAL_SEARCH);
        for (int z = -1; z <= 2; z++) {
            world.setBlockState(p.add(0, -1, z), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(p.add(0, 3, z), Blocks.OBSIDIAN.getDefaultState());
        }
        for (int dy = 0; dy <= 2; dy++) {
            world.setBlockState(p.add(0, dy, -1), Blocks.OBSIDIAN.getDefaultState());
            world.setBlockState(p.add(0, dy, 2), Blocks.OBSIDIAN.getDefaultState());
        }
        var lit = Blocks.NETHER_PORTAL.getDefaultState().with(net.minecraft.block.NetherPortalBlock.AXIS, net.minecraft.util.math.Direction.Axis.Z);
        for (int z = 0; z <= 1; z++) for (int dy = 0; dy <= 2; dy++)
            world.setBlockState(p.add(0, dy, z), lit, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
    }

    /**
     * The stand round {@code p}, the player's feet (STAGED, in the Nether): air cleared over x -8..40, z -10..10, from 3
     * below to 8 above, netherrack 2 below throughout; the floor netherrack at x -6..3 and x 10..38 (z -6..6), lava in the
     * floor's place at x 4..9; nether bricks at x {@value #WALL}, z -2..2, from the floor's level up three; all of it sealed
     * in bedrock one round it (x -9..41, z -11..11, 4 below to 9 above; F-25c6n4). With {@code build} false
     * the chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, boolean build) {
        for (int cx = (p.getX() - 9) >> 4; cx <= (p.getX() + 41) >> 4; cx++)
            for (int cz = (p.getZ() - 11) >> 4; cz <= (p.getZ() + 11) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(-9, -4, -11), p.add(41, 9, 11))) {
            int dx = at.getX() - p.getX(), dy = at.getY() - p.getY(), dz = at.getZ() - p.getZ();
            boolean span = Math.abs(dz) <= 6;
            var state = Blocks.AIR.getDefaultState();
            if (dx == -9 || dx == 41 || Math.abs(dz) == 11 || dy == -4 || dy == 9) state = Blocks.BEDROCK.getDefaultState();
            else if (dy == -2 || dy == -3) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -1 && span && (dx >= -6 && dx <= 3 || dx >= 10 && dx <= 38)) state = Blocks.NETHERRACK.getDefaultState();
            else if (dy == -1 && span && dx >= 4 && dx <= 9) state = Blocks.LAVA.getDefaultState();
            else if (dx == WALL && Math.abs(dz) <= 2 && dy >= 0 && dy <= 2) state = Blocks.NETHER_BRICKS.getDefaultState();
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
