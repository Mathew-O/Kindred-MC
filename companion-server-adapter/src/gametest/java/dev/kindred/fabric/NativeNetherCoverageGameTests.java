package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * The fortress search's coverage (F-25c6v): which way it sets out and keeps on, by its own sight only.
 *
 * FAR, STAGED: the arena is built to expose the real deficiency e40c10's 606 showed, that its headings flip and never
 * cover the fourth way; it is not typical terrain. Asked of both sides: the fortress seen within {@value #FAR_WATCH} ticks,
 * and no arm it has walked to its end entered again (more than {@value #REENTRY} in, from the middle) while an arm it has
 * not walked remains: the flip itself, whatever its pace. From the entry, four arms of open ground, {@value #ARM_WIDE} wide and
 * {@value #ARM_HIGH} high inside, {@value #ARM_LONG} long, netherrack under foot at y {@value #FEET_Y} (above the lava
 * sea's floor, 40, so no climb), bedrock walls and roof so no way is dug out sideways. Nether bricks, {@value #BRICK} by
 * {@value #BRICK} by {@value #BRICK}, stand at the end of one arm, {@value #FORTRESS_OUT} out: the arm 90 degrees clockwise
 * from the player's own tie side ({@code openest}'s side for a player, by its UUID), so its first heading is never that
 * arm and the stall turn (never the heading it had, nor its opposite) cannot reach it from another arm's end. Nothing is
 * written into its knowledge: the bricks must be seen. Also STAGED: its End goal and kit, the crossing (a lit portal and a
 * hall to come out in), its place, and the mobs (taken away each second).
 */
public final class NativeNetherCoverageGameTests implements FabricGameTest {
    /** FAR's watch, from being set at the arena's middle: three arms out and back at a walk, and their pauses. */
    static final int FAR_WATCH = 12000;
    static final int ARM_WIDE = 9, ARM_HIGH = 6, ARM_LONG = 230, FEET_Y = 45, FORTRESS_OUT = 200, BRICK = 5;
    /** An arm is walked to its end once it has stood this near its end wall. */
    static final int ARM_END = 12;
    /** Walking more than this far into an arm it has walked to the end, from the middle, is re-entering it. */
    static final int REENTRY = 16;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherCoverageFar", tickLimit = FAR_WATCH + 2400)
    public void aFortressDownTheArmItsTurnsNeverTakeIsSeenWithinTheWatch(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, FAR_WATCH + 2300);
        BlockPos[] stand = new BlockPos[1], middle = new BlockPos[1], bricks = new BlockPos[1];
        Direction[] arm = new Direction[1], own = new Direction[1];
        long[] set = {-1};
        boolean[] logged = {false};
        List<Direction> armsVisited = new ArrayList<>();
        double[] farthest = {0};
        // Its runs into the arms: arm, tick in (since set), farthest along, tick out (-1 while in it).
        List<long[]> runs = new ArrayList<>();
        java.util.Set<Direction> walkedOut = java.util.EnumSet.noneOf(Direction.class);
        String[] reentered = {null};
        String name = "Faraway";
        var sightings = Sightings.watch(context, name);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    BlockPos lit = NativeStrongholdGameTests.litPortal(context);
                    var preNether = context.getWorld().getServer().getWorld(World.NETHER);
                    stand[0] = NativeFortressWalkGameTests.standFor(lit);
                    forced(context, preNether, stand[0], 8);
                    NetherHall.build(context, preNether, stand[0], 4, 4, 1, Blocks.NETHERRACK.getDefaultState(), null, false);
                    NativeFortressWalkGameTests.portal(context, preNether, stand[0]);
                    context.getWorld().setTimeOfDay(1000);
                    var player = f.player();
                    BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                })
                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld().getRegistryKey() == World.NETHER,
                        "Through to the Nether: " + progress(f)))
                .createAndAdd(() -> {
                    var player = f.player();
                    var nether = player.getServerWorld();
                    // Its own tie side, as openest has it; the fortress's arm 90 degrees clockwise from it.
                    own[0] = Direction.fromHorizontal(Math.floorMod((int) player.getUuid().getMostSignificantBits(), 4));
                    arm[0] = own[0].rotateYClockwise();
                    // The arena well east of the hall, clear of the crossing's portal.
                    middle[0] = new BlockPos(stand[0].getX() + ARM_LONG + 64, FEET_Y, stand[0].getZ());
                    bricks[0] = arena(context, nether, middle[0], arm[0]);
                    player.extinguish();
                    player.setVelocity(0, 0, 0);
                    player.fallDistance = 0;
                    player.refreshPositionAndAngles(middle[0].getX() + 0.5, middle[0].getY(), middle[0].getZ() + 0.5, player.getYaw(), 0);
                    set[0] = context.getTick();
                    int r = ARM_LONG + 8;
                    Box scene = new Box(middle[0].getX() - r, FEET_Y - 4, middle[0].getZ() - r, middle[0].getX() + r, FEET_Y + ARM_HIGH + 4, middle[0].getZ() + r);
                    context.runAtEveryTick(() -> {
                        var pl = f.player();
                        if (pl == null) return;
                        // Which arm it stands in, and how far out: the arms visited in order.
                        int dx = pl.getBlockX() - middle[0].getX(), dz = pl.getBlockZ() - middle[0].getZ();
                        long now = context.getTick() - set[0];
                        if (Math.max(Math.abs(dx), Math.abs(dz)) > ARM_WIDE) {
                            Direction in = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                            if (armsVisited.isEmpty() || armsVisited.getLast() != in) armsVisited.add(in);
                            int along = Math.abs(in.getAxis() == Direction.Axis.X ? dx : dz);
                            long[] run = runs.isEmpty() ? null : runs.getLast();
                            if (run == null || run[3] >= 0 || run[0] != in.getHorizontal()) {
                                // A new run from the middle into this arm: was the arm walked out, with an unwalked arm left?
                                run = new long[] {in.getHorizontal(), now, along, -1, walkedOut.contains(in) && walkedOut.size() < 4 ? 1 : 0};
                                runs.add(run);
                            }
                            run[2] = Math.max(run[2], along);
                            if (run[4] == 1 && along > REENTRY && reentered[0] == null) {
                                reentered[0] = in + " re-entered " + along + " in at tick " + now + ", walked out " + walkedOut;
                            }
                            if (along >= ARM_LONG - ARM_END) walkedOut.add(in);
                        } else if (!runs.isEmpty() && runs.getLast()[3] < 0) {
                            runs.getLast()[3] = now;
                        }
                        farthest[0] = Math.max(farthest[0], Math.hypot(dx, dz));
                        if (context.getTick() % 20 != 0) return;
                        for (var mob : nether.getEntitiesByClass(MobEntity.class, scene, m -> true)) mob.discard();
                    });
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.assertTrue(player != null && player.isAlive(), name + " died");
                    long watched = context.getTick() - set[0];
                    Integer seenAt = sightings.firstAt(bricks[0], BRICK + 2);
                    if (seenAt == null && watched < FAR_WATCH) throw new GameTestException("Watching: " + progress(f));
                    String path = runsText(runs);
                    if (!logged[0]) {
                        KindredMod.LOGGER.info("Nether coverage (FAR): own side {}, fortress arm {}, seen {} ticks after it was set; runs {}; re-entry {}; farthest {} out; {} ticks watched; {}",
                                own[0], arm[0], seenAt == null ? "never" : seenAt - set[0], path, reentered[0] == null ? "none" : reentered[0],
                                Math.round(farthest[0]), watched, progress(f));
                        logged[0] = true;
                    }
                    context.assertTrue(seenAt != null, GameTestMessages.cap("FAR: the fortress down the " + arm[0] + " arm not seen in " + FAR_WATCH
                            + " ticks; own side " + own[0] + ", runs " + path + ", farthest " + Math.round(farthest[0]) + "; " + progress(f)));
                    context.assertTrue(reentered[0] == null, GameTestMessages.cap("FAR: an arm walked to its end entered again while an arm it had not walked remained: "
                            + reentered[0] + "; runs " + path));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * The plus arena round {@code middle} (its feet), the bricks at the end of {@code arm}; returns the bricks' near corner.
     * Kept ground, put back as the case ends.
     */
    private static BlockPos arena(TestContext context, ServerWorld nether, BlockPos middle, Direction arm) {
        int half = ARM_WIDE / 2, floor = FEET_Y - 1, roof = FEET_Y + ARM_HIGH;
        int reach = ARM_LONG + 1;
        for (Direction d : Direction.Type.HORIZONTAL) {
            Direction side = d.rotateYClockwise();
            BlockPos a = middle.offset(side, -(half + 1)).withY(floor), b = middle.offset(d, reach).offset(side, half + 1).withY(roof);
            BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), floor, Math.min(a.getZ(), b.getZ()));
            BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), roof, Math.max(a.getZ(), b.getZ()));
            forcedBox(context, nether, min, max);
            FixtureGround.keep(context, nether, min, max);
            for (BlockPos c : BlockPos.iterate(min, max)) {
                int along = (c.getX() - middle.getX()) * d.getOffsetX() + (c.getZ() - middle.getZ()) * d.getOffsetZ();
                int across = (c.getX() - middle.getX()) * side.getOffsetX() + (c.getZ() - middle.getZ()) * side.getOffsetZ();
                boolean inside = Math.abs(across) <= half && along < reach && c.getY() > floor && c.getY() < roof;
                // The arms meet in the middle: a cell inside any arm is never another arm's wall.
                if (!inside && insideAny(middle, c, half, reach, floor, roof)) continue;
                BlockState state = inside ? Blocks.AIR.getDefaultState() : c.getY() == floor && Math.abs(across) <= half && along < reach
                        ? Blocks.NETHERRACK.getDefaultState() : Blocks.BEDROCK.getDefaultState();
                nether.setBlockState(c, state, net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }
        // The fortress's bricks at the end of its arm, across its width's middle.
        Direction side = arm.rotateYClockwise();
        BlockPos corner = middle.offset(arm, FORTRESS_OUT).offset(side, -(BRICK / 2));
        for (int a = 0; a < BRICK; a++)
            for (int s = 0; s < BRICK; s++)
                for (int y = 0; y < BRICK && FEET_Y + y < roof; y++)
                    nether.setBlockState(corner.offset(arm, a).offset(side, s).withY(FEET_Y + y), Blocks.NETHER_BRICKS.getDefaultState(),
                            net.minecraft.block.Block.FORCE_STATE | net.minecraft.block.Block.NOTIFY_LISTENERS);
        return corner;
    }

    private static boolean insideAny(BlockPos middle, BlockPos c, int half, int reach, int floor, int roof) {
        if (c.getY() <= floor || c.getY() >= roof) return false;
        for (Direction d : Direction.Type.HORIZONTAL) {
            Direction side = d.rotateYClockwise();
            int along = (c.getX() - middle.getX()) * d.getOffsetX() + (c.getZ() - middle.getZ()) * d.getOffsetZ();
            int across = (c.getX() - middle.getX()) * side.getOffsetX() + (c.getZ() - middle.getZ()) * side.getOffsetZ();
            if (along >= -half && along < reach && Math.abs(across) <= half) return true;
        }
        return false;
    }

    /** Its runs as "ARM in@tick out@tick (farthest)". */
    private static String runsText(List<long[]> runs) {
        var b = new StringBuilder("[");
        for (long[] r : runs) {
            if (b.length() > 1) b.append(", ");
            b.append(Direction.fromHorizontal((int) r[0])).append(' ').append(r[1]).append('-').append(r[3] < 0 ? "now" : String.valueOf(r[3]))
                    .append(" (").append(r[2]).append(r[4] == 1 ? ", re-entry" : "").append(')');
        }
        return b.append(']').toString();
    }

    private static String progress(NativePaidSkillsGameTests.Fixture f) {
        return f.runtime.panelBots(Actor.console()).stream().filter(b -> b.id().equals(f.id)).findFirst().map(PlayerRuntime.PanelBot::goalProgress).orElse("");
    }

    /** The chunks under {@code min} to {@code max}, held loaded until the case ends. */
    private static void forcedBox(TestContext context, ServerWorld nether, BlockPos min, BlockPos max) {
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++)
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) nether.setChunkForced(cx, cz, true);
        FixtureGround.whenDone(context, () -> {
            for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++)
                for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) nether.setChunkForced(cx, cz, false);
        });
    }

    /** {@code name}'s "sees a fortress at X, Y, Z" lines, each with the case's tick when logged. */
    static final class Sightings {
        private final List<long[]> seen = new java.util.concurrent.CopyOnWriteArrayList<>();

        static Sightings watch(TestContext context, String name) {
            var watched = new Sightings();
            var pattern = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(name) + " sees a fortress at (-?\\d+), (-?\\d+), (-?\\d+)");
            var appender = new org.apache.logging.log4j.core.appender.AbstractAppender("fortressSightings-" + name, null, null, true,
                    org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
                @Override public void append(org.apache.logging.log4j.core.LogEvent event) {
                    var m = pattern.matcher(event.getMessage().getFormattedMessage());
                    if (m.find()) watched.seen.add(new long[] {context.getTick(), Long.parseLong(m.group(1)), Long.parseLong(m.group(2)), Long.parseLong(m.group(3))});
                }
            };
            var logContext = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
            var root = logContext.getConfiguration().getRootLogger();
            appender.start();
            root.addAppender(appender, null, null);
            logContext.updateLoggers();
            FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
            return watched;
        }

        /** The tick of the first sighting within {@code within} of {@code at}, or null. */
        Integer firstAt(BlockPos at, int within) {
            for (long[] s : seen) {
                if (Math.abs(s[1] - at.getX()) <= within && Math.abs(s[2] - at.getY()) <= within && Math.abs(s[3] - at.getZ()) <= within) return (int) s[0];
            }
            return null;
        }
    }

    /** The chunks round {@code p}, {@code r} out, held loaded until the case ends. */
    private static void forced(TestContext context, ServerWorld nether, BlockPos p, int r) {
        for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
            for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, true);
        FixtureGround.whenDone(context, () -> {
            for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++)
                for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) nether.setChunkForced(cx, cz, false);
        });
    }
}
