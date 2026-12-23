package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: a player beside a Nether fortress a few blocks over it climbs up onto it by steps of its own, and does not
 * give the climb up in the middle of its own step (F-25c6n16).
 *
 * Technical: F-25c6n16, STAGED. Of 53 climbs onto a fortress in two batches one got up, and 38 of the 52 given up were given up
 * while the player's own step still ran, most within 20 ticks, since no way is planned in mid-jump and that was taken for no way there. Here the
 * player crosses into the Nether on its own End goal, stocked for it, and comes out in a sealed stand built before it sets out.
 * East of it a bridge of nether bricks: a deck five wide from x {@value #WEST} to {@value #EAST}, a parapet one high. The ground
 * under and beside it lies {@value #DOWN} below the deck. Once its goal says "Blaze rods" the player is set down on that ground,
 * {@value #ASIDE} aside of the deck's middle. No spawner, no mobs, day.
 *
 * Criteria, committed before any run:
 * <ul>
 *   <li>(a) Climber: 64 cobblestone. Pass: within {@value #UP} ticks of being set down it stands on the fortress's bricks. The walk
 *   is some ten blocks, the climb {@value #DOWN} steps, 200 ticks in all; three times that. Main is expected to fail at least 7 of
 *   10, the branch passes at least 19 of 20.</li>
 *   <li>(b) Shutout, a guard: the ground in bedrock and no block to build with, so no way up there is. Pass: its first way up is
 *   given up no later than {@value #LATER} ticks after main's slowest of ten, counted from its beginning, and it then goes on to
 *   something else: another brick, or a look for blazes. Main at least 9 of 10, the branch at least 19 of 20.</li>
 * </ul>
 */
public final class NativeFortressClimbGameTests implements FabricGameTest {
    static final int DOWN = 5, ASIDE = 8, UP = 600, LATER = 45, WEST = 6, EAST = 40;
    /** Main's slowest of ten in (b), from the way's beginning to its end: the same tick in each. */
    static final int MAIN_GIVES_UP = 0;
    private static final int MIN_X = -9, MAX_X = 42, MIN_Y = -DOWN - 4, MAX_Y = 9, SIDE = 14, SET_X = 20;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressClimb", tickLimit = 4400)
    public void besideTheFortressItClimbsUpOntoIt(TestContext context) { run(context, "Climber", false); }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "fortressClimbShutout", tickLimit = 4400)
    public void withNoWayUpItGivesUpAsSoonAsBefore(TestContext context) { run(context, "Shutout", true); }

    private static void run(TestContext context, String name, boolean shut) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos[] p = new BlockPos[1];
        int[] ticks = {-1}, up = {-1}, began = {-1}, gaveUp = {-1}, ways = {0}, ends = {0}, on = {-1};
        boolean[] died = {false}, said = {false};
        String[] last = {""}, told = {""};
        StringBuilder steps = new StringBuilder();
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("fortressClimb" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (ticks[0] < 0 || !line.startsWith(name) || !line.contains("(F-25c6n8)") && !line.contains("(F-25c6n16)")) return;
                if (line.contains("makes its way up onto")) { ways[0]++; if (began[0] < 0) began[0] = ticks[0]; }
                if (line.contains("gives up its way up onto")) { ends[0]++; if (gaveUp[0] < 0) gaveUp[0] = ticks[0]; }
                if (lines.size() < 14) lines.add("@" + ticks[0] + " " + line);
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
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var nether = context.getWorld().getServer().getWorld(World.NETHER);
                    p[0] = NativeFortressWalkGameTests.standFor(lit);
                    BlockPos built = p[0];
                    FixtureGround.keep(context, nether, built.add(MIN_X, MIN_Y, -SIDE), built.add(MAX_X, MAX_Y, SIDE));
                    stand(nether, built, true, shut);
                    NativeFortressWalkGameTests.portal(context, nether, built);
                    FixtureGround.whenDone(context, () -> stand(nether, built, false, shut));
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
                    context.assertTrue(player.getBlockPos().isWithinDistance(p[0], 4), "Came out in the stand: at " + player.getBlockPos() + ", the stand at " + p[0]);
                    stand(player.getServerWorld(), p[0], true, shut);
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, -90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.panelBots(Actor.console()).getFirst().goalProgress().contains("Blaze rods"),
                        "It knows the fortress: " + f.runtime.panelBots(Actor.console()).getFirst().goalProgress()))
                .createAndAdd(() -> {
                    var player = f.player();
                    // STAGED: on the ground beside the bridge, with cobblestone to build with, or with nothing that builds.
                    for (int slot = 0; slot < 36; slot++) {
                        var held = player.getInventory().getStack(slot);
                        if (held.getItem() instanceof net.minecraft.item.BlockItem && (shut || held.isOf(Items.COBBLESTONE))) player.getInventory().setStack(slot, ItemStack.EMPTY);
                    }
                    if (!shut) player.getInventory().insertStack(new ItemStack(Items.COBBLESTONE, 64));
                    BlockPos set = p[0].add(SET_X, -DOWN, ASIDE);
                    player.refreshPositionAndAngles(set.getX() + 0.5, set.getY(), set.getZ() + 0.5, 180, 0);
                    player.fallDistance = 0;
                    ticks[0] = 0;
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null || said[0]) return;
                        if (ticks[0]++ % 20 == 0) pl.getServerWorld().getEntitiesByClass(MobEntity.class, new Box(p[0]).expand(60, 40, 40), e -> true).forEach(MobEntity::discard);
                        if (!pl.isAlive()) died[0] = true;
                        String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                        BlockPos at = pl.getBlockPos().subtract(p[0]);
                        if (!progress.equals(last[0])) {
                            last[0] = progress;
                            if (gaveUp[0] >= 0 && on[0] < 0 && !progress.contains("Make a way onto the fortress")) on[0] = ticks[0];
                            if (steps.length() < 5000) steps.append(ticks[0]).append(" @").append(at.toShortString()).append(": ").append(progress).append("; ");
                        }
                        if (up[0] < 0 && pl.isOnGround() && pl.getServerWorld().getBlockState(pl.getBlockPos().down()).isOf(Blocks.NETHER_BRICKS)) up[0] = ticks[0];
                    });
                })
                .createAndAdd(() -> {
                    context.assertTrue(died[0] || ticks[0] >= UP || !shut && up[0] >= 0, "Watched " + ticks[0] + " ticks");
                    if (!said[0]) {
                        said[0] = true;
                        told[0] = "on the bricks at " + up[0] + "; ways up begun " + ways[0] + ", given up " + ends[0] + "; the first from " + began[0] + " to " + gaveUp[0]
                                + ", then on at " + on[0];
                        KindredMod.LOGGER.info("Fortress climb ({}): {}", name, told[0]);
                        KindredMod.LOGGER.info("Fortress climb ({}) lines: {}", name, lines);
                        KindredMod.LOGGER.info("Fortress climb ({}) steps: {}", name, steps);
                    }
                    String all = GameTestMessages.cap(name + " " + told[0] + "; " + steps);
                    context.assertTrue(!died[0], all);
                    if (shut) {
                        context.assertTrue(began[0] >= 0 && gaveUp[0] >= 0 && gaveUp[0] - began[0] <= MAIN_GIVES_UP + LATER, "Given up in time: " + all);
                        context.assertTrue(on[0] >= 0 && up[0] < 0, "On to something else: " + all);
                    } else context.assertTrue(up[0] >= 0 && up[0] <= UP, "Up on the fortress: " + all);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /**
     * The stand round {@code p}, the player's feet as it comes out (STAGED, in the Nether), sealed in bedrock: netherrack at the
     * feet's floor west of the bridge, the ground {@value #DOWN} lower from x 3 on, over the whole width; the deck at the floor's
     * level, z -2..2, its parapet at z -3 and 3. With {@code shut} the low ground is bedrock. With {@code build} false the chunks are let go.
     */
    private static void stand(ServerWorld world, BlockPos p, boolean build, boolean shut) {
        for (int cx = (p.getX() + MIN_X) >> 4; cx <= (p.getX() + MAX_X) >> 4; cx++)
            for (int cz = (p.getZ() - SIDE) >> 4; cz <= (p.getZ() + SIDE) >> 4; cz++) world.setChunkForced(cx, cz, build);
        if (!build) return;
        for (BlockPos at : BlockPos.iterate(p.add(MIN_X, MIN_Y, -SIDE), p.add(MAX_X, MAX_Y, SIDE))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            BlockState state = Blocks.AIR.getDefaultState();
            if (x == MIN_X || x == MAX_X || Math.abs(z) == SIDE || y == MIN_Y || y == MAX_Y) state = Blocks.BEDROCK.getDefaultState();
            else if (y == -1 && x >= WEST && x <= EAST && Math.abs(z) <= 2 || (y == -1 || y == 0) && x >= WEST && x <= EAST && Math.abs(z) == 3) state = Blocks.NETHER_BRICKS.getDefaultState();
            else if (y < -DOWN) state = (shut ? Blocks.BEDROCK : Blocks.NETHERRACK).getDefaultState();
            else if (y <= -1 && x < 3) state = (shut ? Blocks.BEDROCK : Blocks.NETHERRACK).getDefaultState();
            if (world.getBlockState(at) != state) world.setBlockState(at, state);
        }
    }
}
