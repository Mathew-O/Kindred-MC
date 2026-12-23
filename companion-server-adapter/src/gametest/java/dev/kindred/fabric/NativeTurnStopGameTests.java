package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

import static dev.kindred.fabric.NativeNetherCoverageGameTests.CLOCK_SPELLS;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.CLOCK_TICKS;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.CLOCK_WATCH;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.HOME_OFF;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.HOME_OPEN;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.HOME_WATCH;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.OPEN_HIGH;
import static dev.kindred.fabric.NativeNetherCoverageGameTests.progress;

/**
 * LATE (F-25c6v): a fortress-search walk chosen before the player turns back for its portal, and begun only after, does
 * not run on out; and on its next trip its search walks are its own again.
 *
 * STAGED: HOME's ground, cell and clock ({@link NativeNetherCoverageGameTests}): open netherrack round its portal, a bedrock
 * cell it is shut in until it turns, then opened; its goal, kit, crossing and place; mobs taken away each second. Its timing
 * too: after its {@code CLOCK_SPELLS - 1}th spell the watchdog's clock is held; on the tick the next search walk is
 * dispatched, before it begins, the plan is had to count the last spell and is asked again, which takes the turn.
 */
public final class NativeTurnStopGameTests implements FabricGameTest {
    /** The clock held: no spell in the test's time. */
    private static final long HELD = 1_000_000;

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "netherTurnStopLate", tickLimit = CLOCK_WATCH + 2 * HOME_WATCH + 2400)
    public void aSearchWalkChosenBeforeItTurnsBackAndBegunAfterDoesNotRunOnOut(TestContext context) {
        String name = "Laterer";
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true, CLOCK_WATCH + 2 * HOME_WATCH + 2300);
        BlockPos[] cell = new BlockPos[1];
        long[] set = {-1}, opened = {-1}, crossedOut = {-1}, backIn = {-1};
        boolean[] held = {false}, letGo = {false}, inNether = {true};
        List<Long> sent = new ArrayList<>();
        var decided = new NativeNetherCoverageGameTests.Decided();
        var turns = NativeNetherCoverageGameTests.Turns.watch(context, name, "clock");
        var walks = NativeNetherCoverageGameTests.SearchWalkEnds.watch(context, name);
        var mayGo = NativeNetherCoverageGameTests.Said.watch(context, "mayGo-" + name, name + " may go back through");
        var ended = NativeNetherCoverageGameTests.Said.watch(context, "endedWalk-" + name, name + " ends a search walk given before its turn back");
        // The runtime's test-only start hook: a task dispatched, before it runs. The turn is taken here, on that very tick.
        f.runtime.taskStartedForTest = (id, label) -> {
            if (set[0] < 0 || !id.equals(f.id) || !NativeNetherCoverageGameTests.searchWalk(label)) return;
            sent.add(context.getTick());
            if (!held[0] || letGo[0]) return;
            letGo[0] = true;
            var campaign = f.runtime.campaignForTest(f.id);
            var body = f.runtime.nativeBodyForTest(f.id);
            var policy = new dev.kindred.core.EditPolicy.ServerPolicy(true, true);
            long tick = context.getWorld().getServer().getTicks();
            campaign.stuckTicksForTest(1);
            campaign.decide(body, policy, tick); // Counts its last spell.
            campaign.stuckTicksForTest(CLOCK_TICKS);
            campaign.elsewhere(); // A new decision due, this same tick.
            campaign.decide(body, policy, tick); // Turns back.
        };
        FixtureGround.whenDone(context, () -> f.runtime.taskStartedForTest = null);
        NativeNetherCoverageGameTests.crossed(context, f, name, stand -> {
            var nether = context.getWorld().getServer().getWorld(World.NETHER);
            NativeNetherCoverageGameTests.openGround(context, nether, stand, HOME_OPEN);
            cell[0] = stand.add(HOME_OFF, 0, 0);
            NativeNetherCoverageGameTests.cell(nether, cell[0], true);
        }, stand -> {
            var player = f.player();
            var nether = player.getServerWorld();
            NativeNetherCoverageGameTests.placed(player, cell[0]);
            f.runtime.campaignForTest(f.id).stuckTicksForTest(CLOCK_TICKS);
            set[0] = context.getTick();
            Box scene = new Box(stand).expand(HOME_OPEN + 4, OPEN_HIGH + 4, HOME_OPEN + 4);
            context.runAtEveryTick(() -> {
                var pl = f.player();
                if (pl == null) return;
                if (!held[0] && f.runtime.campaignForTest(f.id).stuckLevel() == CLOCK_SPELLS - 1) {
                    held[0] = true;
                    f.runtime.campaignForTest(f.id).stuckTicksForTest(HELD);
                }
                if (opened[0] < 0 && turns.first() != null) {
                    NativeNetherCoverageGameTests.cell(nether, cell[0], false);
                    opened[0] = context.getTick();
                }
                boolean here = pl.getServerWorld().getRegistryKey() == World.NETHER;
                if (here != inNether[0]) {
                    inNether[0] = here;
                    if (!here && crossedOut[0] < 0) crossedOut[0] = context.getTick();
                    if (here && backIn[0] < 0) backIn[0] = context.getTick();
                }
                if (context.getTick() % 20 == 0) NativeNetherCoverageGameTests.discardMobs(nether, scene);
            });
        }, () -> {
            if (decided.again()) return;
            var player = f.player();
            context.assertTrue(player != null && player.isAlive(), name + " died");
            Integer turned = turns.first(), free = mayGo.first();
            long now = context.getTick();
            long out = crossedOut[0];
            int late = turned == null ? 0 : walks.since(turned) - (out < 0 ? 0 : walks.since(out));
            int second = backIn[0] < 0 ? 0 : walks.since(backIn[0]);
            boolean over = turned == null ? now - set[0] >= CLOCK_WATCH
                    : late > 0 || (free == null ? now - turned >= HOME_WATCH : now - free >= HOME_WATCH);
            if (second == 0 && !over) throw new GameTestException("Watching: " + progress(f));
            long before = turned == null ? -1 : sent.stream().filter(t -> t <= turned).mapToLong(t -> turned - t).min().orElse(-1);
            long after = turned == null ? 0 : sent.stream().filter(t -> t > turned && (out < 0 || t < out)).count();
            int endedThen = ended.count(), endedSecond = backIn[0] < 0 ? 0 : ended.since(backIn[0]);
            KindredMod.LOGGER.info("Turn stop (LATE): turned back {}, last search walk dispatched {} before it, {} between it and home; {} ran to their end then,"
                            + " {} ended by the rule; crossed home {} after, let back {} after, back in {}, second trip: {} search walk(s) to their end, {} ended by the rule; {}",
                    turned == null ? "never" : turned - set[0], before, after, late, endedThen - endedSecond,
                    turned == null || out < 0 ? "never" : out - turned, turned == null || free == null ? "never" : free - turned,
                    turned == null || backIn[0] < 0 ? "never" : backIn[0] - turned, second, endedSecond, progress(f));
            decided.once(() -> {
                context.assertTrue(turned != null, GameTestMessages.cap("LATE: no turn back for its clock in " + CLOCK_WATCH + " ticks; " + progress(f)));
                context.assertTrue(before == 0, "LATE: not staged, no search walk dispatched on the tick it turned back (the last " + before + " before)");
                context.assertTrue(late == 0, "LATE: " + late + " search walk(s) ran to their end after the turn, before it was home");
                context.assertTrue(out >= turned && out - turned <= HOME_WATCH, GameTestMessages.cap("LATE: not across its portal in " + HOME_WATCH + " ticks of the turn; " + progress(f)));
                context.assertTrue(second > 0, GameTestMessages.cap("LATE: no search walk run to its end on its second trip, " + HOME_WATCH + " ticks from being let back; " + progress(f)));
                context.assertTrue(endedSecond == 0, "LATE: " + endedSecond + " search walk(s) of its second trip ended by the turn's rule");
            });
            f.runtime.stop();
        });
    }
}
