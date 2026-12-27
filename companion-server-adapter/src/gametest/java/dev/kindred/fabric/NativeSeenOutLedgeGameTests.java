package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: on a ledge over a lava sea, with open air and unseen ground beyond it that cannot be walked to, the
 * fortress search does not keep turning to the sea and back; it takes the one way off the ledge.
 *
 * Technical: F-25c6v, LEDGE. In a class run on 1968e6c3 a player took 3,459 seen-out turns at one cell in 100 seconds:
 * the turn went to a way that looked open and could not be walked, the same pass fell back to the old heading, and the
 * next turned again.
 *
 * STAGED: its End goal and kit, its crossing, its place, no block in its kit to bridge with, and the mobs (taken away each
 * second). A bedrock hall, so nothing in it can be dug: the ledge {@value #WIDE} wide at the west shore of a lava sea
 * {@value #SEA_LONG} long and {@value #SEA_WIDE} wide; the way off, a passage {@value #WIDE} wide and {@value #WAY_LONG}
 * long, north. Asked, within {@value #WATCH} ticks: {@value #GAIN} blocks net from where it was set, and no more than
 * {@value #TURNS} seen-out turns within any {@value #SPOT} blocks. Scored once. Reads nothing of the change: main runs it.
 */
public final class NativeSeenOutLedgeGameTests implements FabricGameTest {
    static final int WATCH = 2400, GAIN = 48, TURNS = 2, SPOT = 4;
    static final int WIDE = 9, WAY_LONG = 60, SEA_LONG = 200, SEA_WIDE = 41, HIGH = 6, FEET_Y = 45;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "seenOutLedge", tickLimit = WATCH + 2400)
    public void onALedgeOverALavaSeaItTakesTheWayOffAndDoesNotTurnThereAndBack(TestContext context) {
        String name = "Ledger";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, WATCH + 2300);
        BlockPos[] start = new BlockPos[1];
        long[] set = {-1};
        double[] best = {0};
        boolean[] logged = {false};
        var decided = new NativeNetherCoverageGameTests.Decided();
        List<BlockPos> turns = new CopyOnWriteArrayList<>();
        watchTurns(context, name, turns);
        NativeNetherCoverageGameTests.crossed(context, f, name, null, stand -> {
            var player = f.player();
            ServerWorld nether = player.getServerWorld();
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (inventory.getStack(slot).getItem() instanceof BlockItem) inventory.setStack(slot, ItemStack.EMPTY);
            }
            start[0] = new BlockPos(stand.getX() + 64, FEET_Y, stand.getZ());
            Box scene = hall(context, nether, start[0]);
            NativeNetherCoverageGameTests.placed(player, start[0]);
            turns.clear();
            set[0] = context.getTick();
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl != null && pl.getServerWorld().getRegistryKey() == World.NETHER) {
                    best[0] = Math.max(best[0], Math.hypot(pl.getX() - start[0].getX() - 0.5, pl.getZ() - start[0].getZ() - 0.5));
                }
                if (context.getTick() % 20 == 0) for (var mob : nether.getEntitiesByClass(MobEntity.class, scene, m -> true)) mob.discard();
            });
        }, () -> {
            if (decided.again()) return;
            var player = f.player();
            context.assertTrue(player != null && player.isAlive(), name + " died");
            long watched = context.getTick() - set[0];
            if (best[0] < GAIN && watched < WATCH) throw new GameTestException("Watching: " + NativeNetherCoverageGameTests.progress(f));
            int most = 0;
            for (BlockPos at : turns) most = Math.max(most, (int) turns.stream().filter(other -> other.isWithinDistance(at, SPOT)).count());
            int worst = most;
            if (!logged[0]) {
                logged[0] = true;
                KindredMod.LOGGER.info("Seen-out ledge: net {} blocks in {} ticks; {} seen-out turn(s), at most {} within {} blocks; {}",
                        Math.round(best[0]), watched, turns.size(), worst, SPOT, NativeNetherCoverageGameTests.progress(f));
            }
            decided.once(() -> {
                context.assertTrue(best[0] >= GAIN, GameTestMessages.cap("LEDGE: " + Math.round(best[0]) + " blocks net in " + WATCH + " ticks, " + GAIN
                        + " wanted; " + turns.size() + " seen-out turns, at most " + worst + " in one spot"));
                context.assertTrue(worst <= TURNS, "LEDGE: " + worst + " seen-out turns within " + SPOT + " blocks, at most " + TURNS + " wanted; net " + Math.round(best[0]));
            });
            f.runtime.stop();
        });
    }

    /** The hall round {@code feet}, the ledge's middle; returns its box. */
    private static Box hall(TestContext context, ServerWorld nether, BlockPos feet) {
        int half = WIDE / 2, sea = SEA_WIDE / 2;
        BlockPos min = feet.add(-half - 1, -2, -half - WAY_LONG - 1), max = feet.add(half + SEA_LONG + 1, HIGH, sea + 1);
        NativeNetherCoverageGameTests.forcedBox(context, nether, min, max);
        FixtureGround.keep(context, nether, min, max);
        for (BlockPos c : BlockPos.iterate(min, max)) {
            int dx = c.getX() - feet.getX(), dy = c.getY() - feet.getY(), dz = c.getZ() - feet.getZ();
            boolean ledge = Math.abs(dx) <= half && Math.abs(dz) <= half;
            boolean way = Math.abs(dx) <= half && dz < -half && dz >= -half - WAY_LONG;
            boolean over = dx > half && dx <= half + SEA_LONG && Math.abs(dz) <= sea;
            boolean air = dy >= 0 && dy < HIGH;
            BlockState state = air && (ledge || way || over) ? Blocks.AIR.getDefaultState()
                    : dy == -1 && over ? Blocks.LAVA.getDefaultState() : Blocks.BEDROCK.getDefaultState();
            nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        return Box.enclosing(min, max);
    }

    /** {@code name}'s seen-out turns from now until the case ends, each by where it stood. */
    private static void watchTurns(TestContext context, String name, List<BlockPos> turns) {
        var line = java.util.regex.Pattern.compile("^" + name + " its way \\w+ seen out from (-?\\d+), (-?\\d+), (-?\\d+):");
        var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("seenOut-" + name, null, null, true,
                org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                var m = line.matcher(event.getMessage().getFormattedMessage());
                if (m.find()) turns.add(new BlockPos(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))));
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
    }
}
