package dev.kindred.fabric;

import dev.kindred.core.Actor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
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
 * In plain terms: a GameTest: an AI player on an island ringed by a wide moat of lava, with no blocks to bridge it and
 * nothing it can dig, is asked again and again for a way to a place across the moat. There is none, and it must not
 * spend the server's time planning the same hopeless way over and over: once a plan gains it nothing, it waits longer
 * each time before it plans that way again.
 *
 * Technical: futile partial plans on the server thread. In e40c8 606 Sol planned a way toward its portal, 96 blocks
 * below it, 1,238 times at 20 ms or more, each stopped partial at {@link PortalRunCampaign#ROUTE_NODES} with no step
 * gained: 31.5 s of the server thread in 25 minutes. STAGED: an overworld island of bedrock 51 by 51 (more standing room
 * than one plan may look at), a lava moat 12 wide round it, bedrock beyond with the target 42 east; the player with no
 * blocks and no tool; the way asked for with {@code nativeRouteTo} every 5 ticks it is idle, as a goal re-asks, for a
 * minute. Measures every ask's time on the server thread; an ask of 3 ms or more planned. Passes with 30 plans or fewer in the minute (main ae37a679's successor c9559a07: 225 of 225 asks planned, about 3 s).
 */
public final class NativeFutilePlanGameTests implements FabricGameTest {
    /** Ticks it is asked for: one minute. */
    private static final int ASKED = 1200;

    @GameTest(templateName = FixtureGround.FIELD, batchId = "futilePlanMoat", tickLimit = 2400)
    public void onAnIslandRingedByLavaItDoesNotPlanTheSameHopelessWayAgainAndAgain(TestContext context) {
        run(context, "Islander", false);
    }

    /**
     * As the last, with the lava beside where it stands flowing: two cells of the moat within two of the island's edge
     * changed between still and flowing lava every half second (STAGED, as a lavafall's or a spreading flow's levels
     * change). A fluid's level is no change to the way, so the cooldown still doubles each time.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "futilePlanFlowingMoat", tickLimit = 2400)
    public void withLavaFlowingBesideItTheCooldownStillLengthens(TestContext context) {
        run(context, "Flowside", true);
    }

    /**
     * A climb to a cave pocket whose way is hopeless, but whose plans each offer a walk of a cell (as 606 Sol's did), is
     * kept through its cooldowns, not let go as a climb that ran long: the passes that wait out a cooling way are not
     * climb steps. STAGED: the island's edge, a block in from its corner, the pocket across the moat; the climb set going
     * by its test hook, and its next step asked for every 5 ticks for a minute and not carried out.
     */
    @GameTest(templateName = FixtureGround.FIELD, batchId = "futilePlanPocket", tickLimit = 2400)
    public void aPocketClimbWaitingOutAHopelessWayIsKept(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Pocketer";
        List<String> cooled = watch(context, "futileCool" + name, name + " route toward ");
        BlockPos[] o = new BlockPos[1];
        int[] ticks = {0}, asks = {0};
        boolean[] reported = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    o[0] = f.player().getBlockPos().add(0, 20, 0).toImmutable();
                    island(context, o[0]);
                    var player = f.player();
                    // At the east edge a block off its middle row: the nearest cell to the pocket is the one beside it.
                    player.refreshPositionAndAngles(o[0].getX() + 25.5, o[0].getY(), o[0].getZ() - 0.5, -90, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.getInventory().clear();
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "On the island's edge"))
                .createAndAdd(() -> {
                    f.runtime.campaignForTest(f.id).observe(f.player());
                    f.runtime.campaignForTest(f.id).climbToForTest(target(o[0]), o[0].getY());
                    context.runAtEveryTick(() -> {
                        if (ticks[0] >= ASKED || f.player() == null) return;
                        if (++ticks[0] % 5 != 0) return;
                        f.runtime.campaignForTest(f.id).pocketForTest(f.runtime.nativeBodyForTest(f.id), "a test");
                        asks[0]++;
                    });
                })
                .createAndAdd(() -> context.assertTrue(ticks[0] >= ASKED, "Asked for a minute: " + ticks[0]))
                .createAndAdd(() -> {
                    var climbing = f.runtime.campaignForTest(f.id).climbingToForTest();
                    if (!reported[0]) KindredMod.LOGGER.info("Futile plans ({}): {} pocket passes, {} cooldowns, climbing to {}", name, asks[0],
                            cooled.size(), climbing == null ? "nothing (let go)" : climbing.subtract(o[0]).toShortString());
                    reported[0] = true;
                    context.assertTrue(asks[0] > 40, "More passes than a climb's steps: " + asks[0]);
                    context.assertTrue(cooled.size() >= 2, "Its way judged hopeless twice and more: " + cooled);
                    context.assertTrue(target(o[0]).equals(climbing), "The climb kept through its cooldowns: " + climbing);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    private static void run(TestContext context, String name, boolean flowing) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> slow = watch(context, "futilePlan" + name, name + " planned a way toward ");
        List<String> cooled = watch(context, "futileCool" + name, name + " route toward ");
        BlockPos[] o = new BlockPos[1];
        int[] ticks = {0}, asks = {0}, planned = {0}, idleFor = {0};
        long[] nanos = {0};
        boolean[] reported = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    o[0] = f.player().getBlockPos().add(0, 20, 0).toImmutable();
                    island(context, o[0]);
                    var player = f.player();
                    player.refreshPositionAndAngles(o[0].getX() + 0.5, o[0].getY(), o[0].getZ() + 0.5, -90, 0);
                    player.setVelocity(net.minecraft.util.math.Vec3d.ZERO);
                    player.getInventory().clear();
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "On the island"))
                .createAndAdd(() -> context.runAtEveryTick(() -> {
                    if (ticks[0] >= ASKED || f.player() == null) return;
                    ticks[0]++;
                    if (flowing && ticks[0] % 10 == 0) {
                        // STAGED: the moat's first two cells by the island's east edge, still and flowing by turns.
                        var lava = ticks[0] % 20 == 0 ? Blocks.LAVA.getDefaultState()
                                : Blocks.LAVA.getDefaultState().with(net.minecraft.block.FluidBlock.LEVEL, 2);
                        for (int x = 26; x <= 27; x++) context.getWorld().setBlockState(o[0].add(x, -1, 0), lava, net.minecraft.block.Block.NOTIFY_LISTENERS);
                    }
                    boolean idle = !f.runtime.nativeActivityStatus(Actor.console(), f.id).phase().equals("ACTIVE");
                    idleFor[0] = idle ? idleFor[0] + 1 : 0;
                    if (idleFor[0] == 0 || idleFor[0] % 5 != 1) return;
                    long started = System.nanoTime();
                    f.runtime.nativeRouteTo(f.source, f.id, target(o[0]));
                    long took = System.nanoTime() - started;
                    nanos[0] += took;
                    asks[0]++;
                    // An ask that planned: a capped plan takes 10 ms or more; one turned away by a cooldown, microseconds.
                    if (took >= 3_000_000) planned[0]++;
                }))
                .createAndAdd(() -> context.assertTrue(ticks[0] >= ASKED, "Asked for a minute: " + ticks[0]))
                .createAndAdd(() -> {
                    long ms = nanos[0] / 1_000_000;
                    if (!reported[0]) KindredMod.LOGGER.info("Futile plans ({}): {} asks in {} ticks, {} of them planned (3 ms or more), {} ms on the server thread, {} plans of 20 ms or more, feet {}",
                            name, asks[0], ticks[0], planned[0], ms, slow.size(), f.player().getBlockPos().subtract(o[0]).toShortString());
                    reported[0] = true;
                    context.assertTrue(asks[0] >= 100, "Asked again and again: " + asks[0]);
                    // A cooldown doubling from a second to a minute plans about six times in the minute after the first ones; an ask
                    // can take 3 ms without planning (a collection, the walk dispatched), so the bound has room. Main plans 225.
                    context.assertTrue(planned[0] <= 30, "Planned the hopeless way at most 30 times in the minute: " + planned[0]
                            + " asks planned, " + slow.size() + " of 20 ms or more, " + ms + " ms in " + asks[0] + " asks");
                    context.assertTrue(f.player().getY() >= o[0].getY() - 0.5 && f.player().isAlive(), "Still on the island");
                    // The cooldown doubled at least to 16 s: four hopeless plans in a row and more, never set back by the flow.
                    context.assertTrue(cooled.stream().anyMatch(l -> l.contains(" 5 in a row")), "The cooldown lengthened to a fifth in a row: " + cooled);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Across the moat, 42 east of the island's middle. */
    private static BlockPos target(BlockPos o) {
        return o.add(42, 0, 0);
    }

    /**
     * Round {@code o}, the player's feet (STAGED): bedrock at y -1 out to 25 each way (the island), lava from 26 to 37 (the
     * moat, bedrock under it at y -2), bedrock again from 38 to 45; open air from y 0 to 3.
     */
    private static void island(TestContext context, BlockPos o) {
        var world = context.getWorld();
        FixtureGround.keep(context, o.add(-45, -2, -45), o.add(45, 3, 45));
        for (BlockPos at : BlockPos.iterate(o.add(-45, -2, -45), o.add(45, 3, 45))) {
            int dx = at.getX() - o.getX(), dy = at.getY() - o.getY(), dz = at.getZ() - o.getZ();
            int ring = Math.max(Math.abs(dx), Math.abs(dz));
            var state = Blocks.AIR.getDefaultState();
            if (dy == -2) state = Blocks.BEDROCK.getDefaultState();
            else if (dy == -1) state = ring >= 26 && ring <= 37 ? Blocks.LAVA.getDefaultState() : Blocks.BEDROCK.getDefaultState();
            world.setBlockState(at, state, net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    /** The player's lines that start with {@code prefix}, as logged: its slow plans, or its cooldowns. */
    private static List<String> watch(TestContext context, String label, String prefix) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender(label, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(prefix)) lines.add(line);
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
