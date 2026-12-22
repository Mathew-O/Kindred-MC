package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.ActivityLimit;
import dev.kindred.persistence.SqliteCompanionStore;
import dev.kindred.scheduler.AccountingPeriod;
import dev.kindred.scheduler.BudgetState;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

/**
 * In plain terms: a GameTest: it runs inside a real Minecraft test world and checks that play time is counted
 * to the right day, waits outside the allowed hours, and stops on time.
 *
 * Technical: F-11e: native requests charged to the period F-11d chooses; a zone edit and a clock behind the
 * last period. F-11f: activity hours; a request outside them waits, and a running skill stops at their end.
 * F-11g: a walk or wait carried over its period's end; a recorded action stopped there.
 */
public final class NativeAccountingGameTests implements FabricGameTest {
    private static final String KIRITIMATI = "Pacific/Kiritimati";

    private record Kept(ActivityLimit limit, AccountingPeriod latest, BudgetState budget) { }
    private record Behind(Optional<BudgetState> today, Optional<AccountingPeriod> latest) { }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 420)
    public void aZoneEditKeepsTheCurrentPeriodAndItsSpentTime(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        long[] charged = new long[1];
        CompletableFuture<?>[] read = new CompletableFuture<?>[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Ledger"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "Wait requested");
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && activity.work().startsWith("Completed native_wait"), "First wait charged and settled: " + activity.work());
                    charged[0] = activity.chargedMillis();
                    context.assertTrue(charged[0] > 0, "Time was charged to today's period");
                    context.assertTrue(f.runtime.setLimitTimezone(f.source.withLevel(0), f.id, KIRITIMATI) == 0, "Only an operator edits the zone");
                    context.assertTrue(f.runtime.setLimitTimezone(f.source, f.id, "Mars/Olympus_Mons") == 0, "An unknown zone is refused");
                    context.assertTrue(f.runtime.setLimitTimezone(f.source, f.id, KIRITIMATI) == 1, "A native player's zone may be edited");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "Wait requested after the edit"))
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && activity.work().startsWith("Completed native_wait"), "Second wait settled: " + activity.work());
                    // Charged on top of the first: the edit kept today's period rather than opening a fresh one.
                    context.assertTrue(activity.chargedMillis() > charged[0], "Spent time kept across the zone edit: " + activity.chargedMillis() + " after " + charged[0]);
                    charged[0] = activity.chargedMillis();
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Writer closed"))
                .createAndAdd(() -> read[0] = withStore(f, store -> store.limit(f.id).thenCompose(limit ->
                        store.latestPeriod(f.id).thenCompose(latest -> store.findBudget(f.id, latest.orElseThrow().startInclusive())
                                .thenApply(budget -> new Kept(limit, latest.orElseThrow(), budget.orElseThrow()))))))
                .createAndAdd(() -> {
                    context.assertTrue(read[0].isDone() && !read[0].isCompletedExceptionally(), "Saved state read back");
                    Kept saved = (Kept) read[0].join();
                    context.assertTrue(saved.limit().timezone().equals(KIRITIMATI), "The new zone is saved");
                    context.assertTrue(saved.latest().zone().getId().equals("UTC"), "Today's period is still the one kept in UTC: " + saved.latest());
                    context.assertTrue(saved.budget().chargedMillis() == charged[0], "Both waits charged to it");
                })
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 420)
    public void aClockBehindTheLastPeriodWaitsWithoutAFault(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        AccountingPeriod tomorrow = AccountingPeriod.on(LocalDate.now(ZoneOffset.UTC).plusDays(1), ZoneOffset.UTC);
        AccountingPeriod today = AccountingPeriod.on(LocalDate.now(ZoneOffset.UTC), ZoneOffset.UTC);
        CompletableFuture<?>[] io = new CompletableFuture<?>[2];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Behind"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> f.runtime.stop())
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Writer closed"))
                // A period already kept for tomorrow: the state a wall clock stepping back over midnight leaves.
                .createAndAdd(() -> io[0] = withStore(f, store -> store.openBudget(f.id, tomorrow)))
                .createAndAdd(() -> context.assertTrue(io[0].isDone() && !io[0].isCompletedExceptionally(), "Later period saved"))
                .createAndAdd(() -> { f.runtime = new PlayerRuntime(context.getWorld().getServer(), f.directory); f.runtime.start(); })
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Reopened metadata ready"))
                .createAndAdd(() -> f.runtime.nativeLifecycle(f.source, "connect", f.id))
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeStatuses(Actor.console()).getFirst().connected(), "Native body connected"))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "Wait requested");
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.work().startsWith("No activity allowance until") && activity.work().contains("clock is behind"),
                            "No period is charged, and the player is told when one opens: " + activity.work());
                    context.assertTrue(!f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(), "Not halted for reconciliation");
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 0, "Refused at once until then, without asking the store again");
                    context.assertTrue(f.runtime.setLimitTimezone(f.source, f.id, "Asia/Tokyo") == 1, "Zone edit accepted");
                })
                // The edit clears the wait; the store is asked again and the clock is still behind.
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "Asked again after the edit"))
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.work().startsWith("No activity allowance until") && !f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(),
                            "Still no period, still no fault: " + activity.work());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Final cleanup"))
                .createAndAdd(() -> io[1] = withStore(f, store -> store.findBudget(f.id, today.startInclusive()).thenCompose(written ->
                        store.latestPeriod(f.id).thenApply(latest -> new Behind(written, latest)))))
                .createAndAdd(() -> {
                    context.assertTrue(io[1].isDone() && !io[1].isCompletedExceptionally(), "Saved state read back");
                    Behind saved = (Behind) io[1].join();
                    context.assertTrue(saved.today().isEmpty(), "No earlier period was opened behind the later one");
                    context.assertTrue(saved.latest().equals(Optional.of(tomorrow)), "The later period is still the latest");
                })
                .completeIfSuccessful();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 420)
    public void aRequestOutsideItsHoursWaitsUntilTheyOpen(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        // Hours that open two hours from now (UTC, the fixture's zone): now is outside them, even across midnight.
        LocalTime later = LocalTime.now(ZoneOffset.UTC).plusHours(2).withNano(0);
        var hours = new ActivityLimit.Window(later, later.plusHours(1));
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Hours"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    context.assertTrue(f.runtime.setLimitWindow(f.source.withLevel(0), f.id, Optional.of(hours)) == 0, "Only an operator sets hours");
                    context.assertTrue(f.runtime.setLimitWindow(f.source, f.id, "25.00", "26") == 0, "Hours that are no time of day are refused");
                    context.assertTrue(f.runtime.setLimitWindow(f.source, f.id, "9", "9.00") == 0, "Hours that begin as they end are refused");
                    context.assertTrue(f.runtime.setLimitWindow(f.source, f.id, Optional.of(hours)) == 1, "Hours set");
                })
                .createAndAdd(() -> {
                    var limit = f.runtime.activityLimitForTest(f.id);
                    context.assertTrue(limit != null && limit.window().equals(Optional.of(hours)), "Hours saved");
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "Wait requested");
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.work().startsWith("Outside its activity hours") && activity.work().contains("they open"),
                            "Outside its hours the player is told when they open: " + activity.work());
                    context.assertTrue(!f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(), "Not halted");
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 0, "Refused at once until then");
                    context.assertTrue(f.runtime.setLimitWindow(f.source, f.id, null, null) == 1, "Hours cleared");
                })
                .createAndAdd(() -> {
                    var limit = f.runtime.activityLimitForTest(f.id);
                    context.assertTrue(limit != null && limit.window().isEmpty(), "All day saved");
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "Wait requested all day");
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && activity.work().startsWith("Completed native_wait"), "All day, the wait runs: " + activity.work());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A break longer than the hours left: it stops at their end rather than running on, its block left whole. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "realTimeHours", tickLimit = 800)
    public void aRunningSkillStopsWhenItsHoursEnd(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos obsidian = context.getAbsolutePos(new BlockPos(5, 2, 3));
        long[] started = new long[1];
        long[] lastTick = new long[1];
        double[] ran = new double[1];
        boolean[] breaking = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Closing"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setBlockState(obsidian, Blocks.OBSIDIAN.getDefaultState());
                    f.player().getInventory().setStack(15, new ItemStack(Items.DIAMOND_PICKAXE));
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    // Hours that began a minute ago and end four seconds from now; the break takes 9.4 seconds.
                    LocalTime now = LocalTime.now(ZoneOffset.UTC);
                    var closing = new ActivityLimit.Window(now.minusMinutes(1), now.plusSeconds(4));
                    context.assertTrue(f.runtime.setLimitWindow(f.source, f.id, Optional.of(closing)) == 1, "Hours set");
                })
                .createAndAdd(() -> {
                    var limit = f.runtime.activityLimitForTest(f.id);
                    context.assertTrue(limit != null && limit.window().isPresent(), "Hours saved");
                    started[0] = lastTick[0] = System.nanoTime();
                    context.assertTrue(f.runtime.nativeBreak(f.source, f.id, obsidian) == 1, "Obsidian break requested");
                })
                .createAndAdd(() -> {
                    // No faster than a live server: each tick takes at least 50 ms of wall-clock time. Parked again after
                    // an early return: every server.execute from the IO thread unparks the server thread.
                    long until = lastTick[0] + 50_000_000L;
                    for (long left; (left = until - System.nanoTime()) > 0; ) java.util.concurrent.locks.LockSupport.parkNanos(left);
                    lastTick[0] = System.nanoTime();
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    if (activity.work().startsWith("Running native_break")) breaking[0] = true;
                    context.assertTrue(breaking[0] && activity.phase().equals("IDLE") && !activity.work().startsWith("Running"), "Broke, then settled: " + activity);
                    ran[0] = (System.nanoTime() - started[0]) / 1e9;
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(!activity.work().startsWith("Completed"), "The break did not run on past the hours: " + activity.work());
                    context.assertTrue(ran[0] < 8, "It stopped well before a full break: " + ran[0] + " s");
                    context.assertTrue(activity.chargedMillis() <= 5_000, "No more charged than the hours left: " + activity.chargedMillis() + " ms");
                    context.assertTrue(context.getWorld().getBlockState(obsidian).isOf(Blocks.OBSIDIAN), "The obsidian is left whole");
                    context.assertTrue(!f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(), "Not halted");
                    // Asked again once the hours are over: dispatched and refused, or refused at once if already refused.
                    f.runtime.nativeBreak(f.source, f.id, obsidian);
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    // Asked while the stopped break's slice was still being settled to the store, the request is turned
                    // away until it is ("activity settlement must finish first"), as all new work is; asked again then,
                    // it meets the hours. Asked once only, on CI's slower disk the settlement was still being written
                    // the tick after the player went idle, in CI on PR #25 and in 6 of 6 copies on a 25 ms store (F-22c17).
                    if (activity.work().contains("activity settlement must finish first")) f.runtime.nativeBreak(f.source, f.id, obsidian);
                    context.assertTrue(activity.work().startsWith("Outside its activity hours"), "Refused outside its hours: " + activity.work());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    /** A wait running when its period ends holds still for the next period's slice and carries on (F-11g). */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "realTimePeriod", tickLimit = 800)
    public void aWaitRunningAtItsPeriodsEndCarriesOnIntoTheNext(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        ZoneOffset[] zone = new ZoneOffset[1];
        long[] lastTick = new long[1];
        boolean[] carried = {false};
        CompletableFuture<?>[] read = new CompletableFuture<?>[1];
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Midnight"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    zone[0] = midnightIn(PERIOD_END_SECONDS);
                    context.assertTrue(f.runtime.setLimitTimezone(f.source, f.id, zone[0].getId()) == 1, "Zone set");
                })
                .createAndAdd(() -> {
                    var limit = f.runtime.activityLimitForTest(f.id);
                    context.assertTrue(limit != null && limit.timezone().equals(zone[0].getId()), "Zone saved");
                    lastTick[0] = System.nanoTime();
                    context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 4) == 1, "A four-second wait over its period's end");
                })
                .createAndAdd(() -> {
                    pace(lastTick);
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    if (activity.work().contains("carried into a new accounting period")) carried[0] = true;
                    context.assertTrue(activity.phase().equals("IDLE") && !activity.work().startsWith("Running"), "Settled: " + activity.work());
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.work().startsWith("Completed native_wait") && activity.work().contains("elapsedTicks=80"),
                            "The same wait ran to its end: " + activity.work());
                    context.assertTrue(carried[0], "It was carried into the next period, not started again");
                    context.assertTrue(!f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(), "Not halted");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Writer closed"))
                .createAndAdd(() -> read[0] = withStore(f, store -> store.latestPeriod(f.id).thenCompose(latest -> {
                    AccountingPeriod next = latest.orElseThrow();
                    AccountingPeriod first = AccountingPeriod.on(next.localDate().minusDays(1), next.zone());
                    return store.findBudget(f.id, first.startInclusive()).thenCompose(before -> store.findBudget(f.id, next.startInclusive())
                            .thenApply(after -> new Split(first, next, before.orElseThrow(), after.orElseThrow())));
                })))
                .createAndAdd(() -> {
                    context.assertTrue(read[0].isDone() && !read[0].isCompletedExceptionally(), "Saved state read back");
                    Split split = (Split) read[0].join();
                    context.assertTrue(split.first().endExclusive().equals(split.next().startInclusive()), "The two periods meet");
                    context.assertTrue(split.before().chargedMillis() > 0 && split.after().chargedMillis() > 0,
                            "Each period charged its own part: " + split.before().chargedMillis() + " and " + split.after().chargedMillis() + " ms");
                    context.assertTrue(split.before().outstanding().isEmpty() && split.after().outstanding().isEmpty(), "Nothing left reserved");
                    context.assertTrue(split.before().chargedMillis() + split.after().chargedMillis() <= 5_000, "No more than the wait was charged");
                })
                .completeIfSuccessful();
    }

    /**
     * A walk running at its period's end on a slow store carries on into the next all the same (F-22c2). Each budget
     * write is held 400 ms, as on a loaded disk. A renewed slice counts from the renewal's request, so its write's
     * latency comes off its end: the slice renewed up to midnight lapses about 0.4 s before it, booked to midnight all
     * the same. Only a lapse at or after the end was held, so on a slow write the walk stopped short there ("Prepaid
     * activity deadline reached"); the wait above failed so on CI (a slice sized in whole milliseconds, its lapse seen
     * by the monotonic clock, the period's end by the wall clock). Held, the next period is asked for once midnight
     * has passed. Staged: a stone way 72 blocks long and three wide on the test's field, the player at its west end;
     * a walk of 68 blocks at a live server's pace, about 16 seconds, its first slice five, midnight 8 seconds away.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "realTimePeriod", tickLimit = 800)
    public void aWalkRunningAtItsPeriodsEndOnASlowStoreCarriesOnIntoTheNext(TestContext context) {
        walkOverPeriodEnd(context, "SlowMidnight", java.time.Duration.ZERO);
    }

    /**
     * The same walk with its server's ticks running long (F-22c103): a tick begun with less of the paid slice left than
     * RENEW_GAIN_MIN takes that long, so the slice could lapse between the tick's check and the move's. The walk is not
     * begun on so little of its slice; it holds for the next period's, and runs on to the way's far end.
     */
    @GameTest(templateName = FixtureGround.FIELD, skyAccess = true, batchId = "realTimePeriod", tickLimit = 800)
    public void aWalkWhoseTicksRunLongAtItsPeriodsEndCarriesOnIntoTheNext(TestContext context) {
        walkOverPeriodEnd(context, "LongTickMidnight", PlayerRuntime.RENEW_GAIN_MIN);
    }

    private static void walkOverPeriodEnd(TestContext context, String name, java.time.Duration tickHold) {
        var f = new NativePaidSkillsGameTests.Fixture(context);
        ZoneOffset[] zone = new ZoneOffset[1];
        long[] lastTick = new long[1];
        boolean[] carried = {false};
        BlockPos start = context.getAbsolutePos(new BlockPos(6, 2, 40));
        BlockPos end = start.east(68);
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Runtime ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    FixtureGround.keep(context, start.add(-2, -1, -1), end.add(2, 3, 1));
                    for (BlockPos c : BlockPos.iterate(start.add(-2, -1, -1), end.add(2, 3, 1))) {
                        world.setBlockState(c, (c.getY() < start.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
                    }
                    // Fixture staging: the body set at the way's west end.
                    f.player().refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, -90, 0);
                })
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround() && f.player().getBlockPos().equals(start), "At the way's end: " + f.player().getBlockPos()))
                .createAndAdd(() -> {
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    zone[0] = midnightIn(8);
                    context.assertTrue(f.runtime.setLimitTimezone(f.source, f.id, zone[0].getId()) == 1, "Zone set");
                })
                .createAndAdd(() -> {
                    var limit = f.runtime.activityLimitForTest(f.id);
                    context.assertTrue(limit != null && limit.timezone().equals(zone[0].getId()), "Zone saved");
                    f.runtime.delayBudgetWritesForTest(java.time.Duration.ofMillis(400));
                    f.runtime.holdSkillTicksForTest(tickHold);
                    lastTick[0] = System.nanoTime();
                    context.assertTrue(f.runtime.nativeGotoCentred(f.source, f.id, end) == 1, "A walk of 68 blocks over its period's end: "
                            + f.runtime.nativeActivityStatus(Actor.console(), f.id).work());
                })
                .createAndAdd(() -> {
                    pace(lastTick);
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    if (activity.work().contains("carried into a new accounting period")) carried[0] = true;
                    context.assertTrue(activity.phase().equals("IDLE") && !activity.work().startsWith("Running"), "Settled: " + activity.work());
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.work().startsWith("Completed native_goto"), "The same walk ran to its end: " + activity.work()
                            + "; at " + f.player().getBlockPos().subtract(start).toShortString() + " from the way's west end");
                    context.assertTrue(f.player().getBlockPos().equals(end), "At the way's far end: " + f.player().getBlockPos().subtract(start).toShortString());
                    context.assertTrue(carried[0], "It was carried into the next period, not started again");
                    context.assertTrue(!f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(), "Not halted");
                    f.runtime.delayBudgetWritesForTest(java.time.Duration.ZERO);
                    f.runtime.holdSkillTicksForTest(java.time.Duration.ZERO);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Writer closed"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** A recorded action is not held over its period's end: the break stops there, and the next period opens for the next request. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "realTimePeriod", tickLimit = 800)
    public void aBreakRunningAtItsPeriodsEndStopsThere(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        BlockPos obsidian = context.getAbsolutePos(new BlockPos(5, 2, 3));
        ZoneOffset[] zone = new ZoneOffset[1];
        long[] lastTick = new long[1];
        boolean[] breaking = {false};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, "Recorded"))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setBlockState(obsidian, Blocks.OBSIDIAN.getDefaultState());
                    f.player().getInventory().setStack(15, new ItemStack(Items.DIAMOND_PICKAXE));
                    f.runtime.nativeLifecycle(f.source, "resume", f.id);
                    zone[0] = midnightIn(PERIOD_END_SECONDS);
                    context.assertTrue(f.runtime.setLimitTimezone(f.source, f.id, zone[0].getId()) == 1, "Zone set");
                })
                .createAndAdd(() -> {
                    var limit = f.runtime.activityLimitForTest(f.id);
                    context.assertTrue(limit != null && limit.timezone().equals(zone[0].getId()), "Zone saved");
                    lastTick[0] = System.nanoTime();
                    context.assertTrue(f.runtime.nativeBreak(f.source, f.id, obsidian) == 1, "A 9.4-second break over its period's end");
                })
                .createAndAdd(() -> {
                    pace(lastTick);
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    if (activity.work().startsWith("Running native_break")) breaking[0] = true;
                    context.assertTrue(breaking[0] && activity.phase().equals("IDLE") && !activity.work().startsWith("Running"), "Broke, then settled: " + activity.work());
                })
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(!activity.work().startsWith("Completed") && !activity.work().contains("carried"), "Stopped at the period's end: " + activity.work());
                    context.assertTrue(context.getWorld().getBlockState(obsidian).isOf(Blocks.OBSIDIAN), "The obsidian is left whole");
                    context.assertTrue(!f.runtime.nativeStatuses(Actor.console()).getFirst().stopped(), "Not halted");
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.nativeSkill(f.source, f.id, "native_wait", 1) == 1, "A new request"))
                .createAndAdd(() -> {
                    var activity = f.runtime.nativeActivityStatus(Actor.console(), f.id);
                    context.assertTrue(activity.phase().equals("IDLE") && activity.work().startsWith("Completed native_wait"), "Charged to the next period: " + activity.work());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }

    private record Split(AccountingPeriod first, AccountingPeriod next, BudgetState before, BudgetState after) { }

    /**
     * How far off a staged period's end is put, in whole seconds, derived from the rule it must clear (F-22c101a): less than
     * {@link dev.kindred.scheduler.BudgetState#MIN_BOOKABLE} affordable books nothing, so the window must leave at least that
     * when the work is requested. {@code midnightIn} rounds down to a whole second (up to 1 s lost), and the request comes a
     * tick or a few after it is set: 41–177 ms measured over five local runs of this batch, allowed 1 s. With the window
     * at 2 s, under 1 s could remain at the request, the break was never booked, and train 53 went red (job 157525110084).
     * The four-second wait and the 9.4-second break still run over the period's end.
     */
    static final int PERIOD_END_SECONDS = (int) (dev.kindred.scheduler.BudgetState.MIN_BOOKABLE.toSeconds() + 1 + 1);

    /** A fixed zone whose local midnight is the given whole seconds from now: a period kept in it ends then. */
    private static ZoneOffset midnightIn(int seconds) {
        long at = System.currentTimeMillis() / 1000 + seconds;
        int ofDay = (int) Math.floorMod(at, 86_400L);
        return ZoneOffset.ofTotalSeconds(ofDay <= 18 * 3600 ? -ofDay : 86_400 - ofDay);
    }

    /** No faster than a live server: at least 50 ms a tick, parked again after an early return (each server.execute unparks). */
    private static void pace(long[] lastTick) {
        long until = lastTick[0] + 50_000_000L;
        for (long left; (left = until - System.nanoTime()) > 0; ) java.util.concurrent.locks.LockSupport.parkNanos(left);
        lastTick[0] = System.nanoTime();
    }

    /** Opens the fixture's store while its runtime is stopped, applies one piece of work, and closes it again. */
    private static <T> CompletableFuture<T> withStore(NativePaidSkillsGameTests.Fixture f, Function<SqliteCompanionStore, CompletableFuture<T>> work) {
        return SqliteCompanionStore.open(f.directory.resolve("companions.sqlite"), 128).thenCompose(store ->
                work.apply(store).handle((value, error) -> store.closeAsync().thenApply(ignored -> {
                    if (error != null) throw new CompletionException(error);
                    return value;
                })).thenCompose(future -> future));
    }
}
