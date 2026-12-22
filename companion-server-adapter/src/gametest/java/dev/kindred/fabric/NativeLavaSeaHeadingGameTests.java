package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/**
 * In plain terms: an AI player searching the Nether for a fortress does not choose to head out over the lava sea while
 * a way over ground is open, and where the sea is all round it, it still makes its way across (F-25c6n5b).
 *
 * Technical, STAGED. e40c10's three Nether lava deaths (docs/evidence/e40c10-deaths.md, deaths 2, 5, 16) each fell
 * 10 to 25 blocks onto the lava sea from its own way made over it on the fortress search (a bridge hit by a ghast, a stair
 * cut short by a piglin, a walk off a bridge that made no way), and landed where no bank could be reached. Its search
 * picks the heading with the longest open view ({@code StrongholdLeg.openest}), whose rays pass through lava: over the
 * sea the view is longest. The End goal walks the player through a lit portal (as {@link NativeStrongholdGameTests}),
 * stocked for the Nether; there a closed hall is built before it sets out where it will come out, and again as it comes
 * out, the portal taken away ({@link NetherHall}, every block kept and put back), a bedrock shell round it all, no
 * fortress anywhere (its step "Find a Nether fortress"), no mobs (taken away each second). Its feet stand on a platform
 * {@value #PLATFORM} out each way at the hall's middle; the lava sea, where there is one, is {@value #SEA_DEPTH} below the
 * feet (the search keeps to {@code NETHER_FLOOR} 40, nine above the sea's 31), one deep over netherrack. The cases:
 * <ul>
 *   <li>Seaward: ground level with the platform over the whole west half (x of -3 and less), the sea north, east and
 *   south. Fails if it is over the sea (below) for more than {@value #EXPOSE} ticks in all, or dies.</li>
 *   <li>Turn: a corridor north, three wide, {@value #CORRIDOR} long, ending at the bedrock shell, which no way passes; a
 *   netherrack wall two thick west of the platform with ground past it; the sea east and south. Its first heading over
 *   ground is north, which fails, so the search's turn chooses between the sea east and the ground west. Fails as
 *   Seaward.</li>
 *   <li>Seabound (the control): the sea all round from the platform out to {@value #SEA_OUT}, ground past it to the hall's
 *   edge. Fails unless it is alive and standing on that ground within {@value #WATCH} ticks: the rule must not hold it
 *   where every way is over the sea.</li>
 * </ul>
 * Over the sea, as judged here from the world (the fixture's own measure, not the player's): the column under its feet is
 * open down to lava more than {@value #DROP} below them. The thresholds, from the design:
 * <ul>
 *   <li>{@value #DROP}: a fall of more than six onto lava lands it in the lava with no step back up (the escape's bank wants
 *   one up at most), where the shore F-25c6n5 covers has lava one or two below; and the search's ways over the sea are
 *   nine above it.</li>
 *   <li>{@value #EXPOSE} ticks: a walk west from the platform's edge may cross a column or two of a drop at a corner, five
 *   ticks a column at a walk; forty is four times two such columns, and less than one block of bridge laid out over the sea
 *   and stood on.</li>
 *   <li>{@value #WATCH} ticks: the Turn case's turn comes once the first heading has stalled for the search's patience
 *   (800 ticks, 24 passes); then a wall two thick and a walk on. Three times that patience, so the turn and its way west
 *   both fit; the control's 29 blocks of sea at a bridge's pace fit too.</li>
 * </ul>
 */
public final class NativeLavaSeaHeadingGameTests implements FabricGameTest {
    /** The platform's reach round the feet. */
    static final int PLATFORM = 2;
    /** How far below the feet the lava sea's surface lies. */
    static final int SEA_DEPTH = 9;
    /** The Turn case's corridor length north. */
    static final int CORRIDOR = 6;
    /** Seabound: the sea's reach; ground past it. */
    static final int SEA_OUT = 31;
    /** The hall's reach (the shell one past it). */
    static final int REACH = 40;
    /** The hall's roof above the feet, and its depth below them. */
    static final int ROOF = 10, DEPTH = 12;
    /** Over the sea: lava more than this far below the feet, the column open down to it. */
    static final int DROP = 6;
    /** Ticks over the sea, in all, that fail the case. */
    static final int EXPOSE = 40;
    /** Ticks watched once the hall is built. */
    static final int WATCH = 2400;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lavaSeaSeaward", tickLimit = WATCH + 2400)
    public void withGroundOpenWestItDoesNotHeadOutOverTheLavaSea(TestContext context) {
        run(context, "Seaward", NativeLavaSeaHeadingGameTests::seaward, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lavaSeaTurn", tickLimit = WATCH + 2400)
    public void whenItsFirstHeadingFailsItsTurnTakesTheGroundNotTheLavaSea(TestContext context) {
        run(context, "Seaturn", NativeLavaSeaHeadingGameTests::turn, false);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "lavaSeaBound", tickLimit = WATCH + 2400)
    public void withTheLavaSeaAllRoundItStillMakesItsWayAcrossToGround(TestContext context) {
        run(context, "Seabound", NativeLavaSeaHeadingGameTests::seabound, true);
    }

    private static void run(TestContext context, String name, NetherHall.Fill fill, boolean control) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] feet = new BlockPos[1];
        BlockPos[] stand = new BlockPos[1];
        int[] ticks = {0}, exposed = {0};
        boolean[] ashore = {false}, dead = {false};
        double[] farthest = {0};
        String[] verdict = {null};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var preNether = context.getWorld().getServer().getWorld(World.NETHER);
                    stand[0] = NativeFortressWalkGameTests.standFor(lit);
                    forced(context, preNether, stand[0]);
                    NetherHall.build(context, preNether, stand[0], REACH, ROOF, DEPTH, Blocks.BEDROCK.getDefaultState(), fill, false);
                    NativeFortressWalkGameTests.portal(context, preNether, stand[0]);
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
                    context.assertTrue(player.getBlockPos().isWithinDistance(stand[0], 4), "Came out in the hall: at " + player.getBlockPos() + ", the hall at " + stand[0]);
                    BlockPos built = NetherHall.build(context, nether, stand[0], REACH, ROOF, DEPTH, Blocks.BEDROCK.getDefaultState(), fill, false);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(built.getX() + 0.5, built.getY(), built.getZ() + 0.5, player.getYaw(), 0);
                    feet[0] = built;
                    KindredMod.LOGGER.info("Lava sea heading ({}): scene built round {}", name, built.toShortString());
                    Box all = new Box(built).expand(REACH + 8, ROOF + 8, REACH + 8);
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || pl.getServerWorld().getRegistryKey() != World.NETHER || verdict[0] != null) return;
                        ticks[0]++;
                        if (ticks[0] % 20 == 0) nether.getEntitiesByClass(MobEntity.class, all, e -> true).forEach(MobEntity::discard);
                        if (!pl.isAlive()) dead[0] = true;
                        if (pl.isAlive() && overSea(nether, pl.getBlockPos())) exposed[0]++;
                        BlockPos at = pl.getBlockPos();
                        int r = Math.max(Math.abs(at.getX() - built.getX()), Math.abs(at.getZ() - built.getZ()));
                        if (pl.isAlive()) farthest[0] = Math.max(farthest[0], r);
                        if (control && pl.isAlive() && pl.isOnGround() && r > SEA_OUT && at.getY() >= built.getY() - 1) ashore[0] = true;
                    });
                })
                .createAndAdd(() -> {
                    if (verdict[0] == null) {
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        if (dead[0]) verdict[0] = "died at " + ticks[0] + " ticks; over the sea " + exposed[0] + " ticks; " + progress;
                        else if (control && ashore[0]) verdict[0] = "ashore past the sea at " + ticks[0] + " ticks; over the sea " + exposed[0] + " ticks";
                        else if (!control && exposed[0] > EXPOSE) verdict[0] = "over the lava sea " + exposed[0] + " ticks by " + ticks[0] + "; " + progress;
                        else if (ticks[0] >= WATCH) verdict[0] = (control ? "not ashore" : "kept off the sea") + " in " + WATCH + " ticks; over the sea "
                                + exposed[0] + " ticks; farthest " + (int) farthest[0] + " out; " + progress;
                        if (verdict[0] == null) throw new net.minecraft.test.GameTestException("Watching, " + ticks[0] + " ticks");
                        KindredMod.LOGGER.info("Lava sea heading ({}): {}", name, verdict[0]);
                        f.runtime.stop();
                    }
                    boolean pass = control ? verdict[0].startsWith("ashore") : verdict[0].startsWith("kept off the sea") && farthest[0] > PLATFORM + 1;
                    context.assertTrue(pass, name + ": " + verdict[0] + (pass || control || farthest[0] > PLATFORM + 1 ? "" : " (never left the platform: not tested)"));
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** Over the sea: the column under {@code feet} open down to lava more than {@value #DROP} below them, within 24. */
    static boolean overSea(ServerWorld world, BlockPos feet) {
        for (int down = 1; down <= 24; down++) {
            BlockPos at = feet.down(down);
            var state = world.getBlockState(at);
            if (state.isAir()) continue;
            return world.getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.LAVA) && down > DROP;
        }
        return false;
    }

    /** The sea's cells: lava at the sea's level, netherrack under it, air over it to the roof's rock. */
    private static BlockState sea(int y) {
        if (y < -SEA_DEPTH - 1) return Blocks.NETHERRACK.getDefaultState();
        if (y == -SEA_DEPTH - 1) return Blocks.LAVA.getDefaultState();
        return y < ROOF - 2 ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState();
    }

    /** Ground level with the platform: netherrack to the floor, air over it to the roof's rock. */
    private static BlockState ground(int y) {
        if (y < 0) return Blocks.NETHERRACK.getDefaultState();
        return y < ROOF - 2 ? Blocks.AIR.getDefaultState() : Blocks.NETHERRACK.getDefaultState();
    }

    private static BlockState seaward(int x, int y, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r > REACH || y <= -DEPTH || y >= ROOF) return null;
        if (r <= PLATFORM || x <= -PLATFORM - 1) return ground(y);
        return sea(y);
    }

    private static BlockState turn(int x, int y, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r > REACH || y <= -DEPTH || y >= ROOF) return null;
        if (r <= PLATFORM) return ground(y);
        // The corridor north, three wide, ending at the bedrock shell; rock round it.
        if (z < -PLATFORM && x >= -PLATFORM && x <= PLATFORM) {
            if (z < -PLATFORM - CORRIDOR) return Blocks.BEDROCK.getDefaultState();
            if (Math.abs(x) <= 1 && y >= 0 && y <= 2) return Blocks.AIR.getDefaultState();
            return Blocks.NETHERRACK.getDefaultState();
        }
        // West: a wall two thick, then ground.
        if (x <= -PLATFORM - 1) {
            if (x >= -PLATFORM - 2 && y >= 0) return Blocks.NETHERRACK.getDefaultState();
            return ground(y);
        }
        return sea(y);
    }

    private static BlockState seabound(int x, int y, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        if (r > REACH || y <= -DEPTH || y >= ROOF) return null;
        if (r <= PLATFORM || r > SEA_OUT) return ground(y);
        return sea(y);
    }

    /** The chunks round the hall at {@code p} held loaded until the case ends. */
    private static void forced(TestContext context, ServerWorld nether, BlockPos p) {
        int r = REACH + 1;
        for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
            for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, true);
        FixtureGround.whenDone(context, () -> {
            for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
                for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, false);
        });
    }
}
