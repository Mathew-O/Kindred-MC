package dev.kindred.scheduler;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a player with only a few milliseconds of its day's play time left stops cleanly, as one with none does,
 * rather than booking that sliver, losing it before the booking is saved, getting it back, and booking it again for good.
 *
 * Technical: F-22c101a. In e40c11 seed 202 the server activity limit's daily allowance (2 h charged) ran out for all three
 * players within a minute. Kindred and Echo were left a few ms ("its slice 2 ms"). {@link BudgetState#reserve} booked it;
 * its write was acknowledged 7–633 ms later, after it had run out ("Reservation expired before acknowledgement"); it was
 * settled unused, refunded, and booked again: 31,415 drops in 20 minutes, each a reserve and a settle written. Sol, left
 * exactly 0, was blocked cleanly ("No allowance or eligible accounting interval") with no write. Here: a sliver under
 * the minimum bookable slice (1 s) blocks as Sol was blocked, with no write, for the allowance, for the deadline, and for a
 * renewal.
 */
class AllowanceSliverTest {
    /** The acknowledgement's latency here: 20 ms, within the 7–633 ms of the e40c11 console. */
    private static final long ACK_MILLIS = 20;
    private static final String NO_ALLOWANCE = "No allowance or eligible accounting interval";

    @Test
    void twoMillisecondsOfAllowanceLeftBlocksCleanlyWithNoWrite() {
        var h = new Harness(Duration.ofMillis(2));
        for (int attempt = 1; attempt <= 10; attempt++) {
            var request = h.session.request(h.time.wall.plusSeconds(10));
            h.time.advance(ACK_MILLIS);
            if (h.writer.pending()) { h.writer.ack(); h.pump(); }
            if (h.writer.pending()) { h.writer.ack(); h.pump(); }
            assertTrue(request.isDone(), "attempt " + attempt + ": answered");
            assertFalse(request.join(), "attempt " + attempt + ": no work on a 2 ms sliver");
            assertEquals(NO_ALLOWANCE, h.session.blocker(), "attempt " + attempt + ": blocked as with none left, not booked and expired");
        }
        assertEquals(0, h.writer.calls.size(), "No write for a sliver: on e40c11 202 each attempt wrote a reserve and a settle");
        assertEquals(0, h.session.snapshot().chargedMillis());
        assertTrue(h.session.snapshot().outstanding().isEmpty());
    }

    @Test
    void twoMillisecondsBeforeTheDeadlineBlocksCleanlyWithNoWrite() {
        var h = new Harness(Duration.ofHours(2));
        var request = h.session.request(h.time.wall.plusMillis(2));
        h.time.advance(ACK_MILLIS);
        if (h.writer.pending()) { h.writer.ack(); h.pump(); }
        if (h.writer.pending()) { h.writer.ack(); h.pump(); }
        assertTrue(request.isDone());
        assertFalse(request.join());
        assertEquals(NO_ALLOWANCE, h.session.blocker());
        assertEquals(0, h.writer.calls.size());
    }

    @Test
    void aRenewalThatWouldLeaveASliverIsNotWritten() {
        // 5.6 s of allowance: the first slice books 5 s; renewed after 4.9 s, 0.7 s would be left, under the minimum.
        var h = new Harness(Duration.ofMillis(5600));
        var request = h.session.request(h.time.wall.plusSeconds(60));
        h.writer.ack(); h.pump();
        assertTrue(request.isDone());
        assertTrue(request.join());
        h.time.advance(4900);
        var renewed = h.session.renew(h.time.wall.plusSeconds(60));
        // Not joined until done: on main the renewal is written and waits on its acknowledgement.
        assertTrue(renewed.isDone(), "Nothing to renew into: 0.7 s left is a sliver, so no renewal waits on a write");
        assertFalse(renewed.join(), "Nothing to renew into: 0.7 s left is a sliver");
        assertEquals(1, h.writer.calls.size(), "No renewal written for a sliver");
    }

    @Test
    void aFullMinimumLeftIsStillBooked() {
        var h = new Harness(Duration.ofSeconds(1)); // BudgetState.MIN_BOOKABLE, named here as its value so this test compiles on main
        var request = h.session.request(h.time.wall.plusSeconds(10));
        h.time.advance(ACK_MILLIS);
        h.writer.ack(); h.pump();
        assertTrue(request.isDone());
        assertTrue(request.join(), "The minimum itself is booked: the limit gives its last full second");
    }

    private static final class Harness {
        final Time time = new Time();
        final ArrayDeque<Runnable> queue = new ArrayDeque<>();
        final FakeWriter writer = new FakeWriter();
        final PaidActivitySession session;

        Harness(Duration cap) {
            var initial = BudgetState.empty(UUID.randomUUID(), AccountingPeriod.containing(time.wall, ZoneOffset.UTC));
            session = new PaidActivitySession(initial, cap, writer, queue::add, time, () -> time.nano);
        }

        void pump() { while (!queue.isEmpty()) queue.remove().run(); }
    }

    private record Call(BudgetState next, long expected, CompletableFuture<BudgetState> result) { }

    private static final class FakeWriter implements PaidActivitySession.Writer {
        final List<Call> calls = new ArrayList<>();
        int ackIndex;

        @Override public CompletableFuture<BudgetState> save(BudgetState next, long expected) {
            var result = new CompletableFuture<BudgetState>();
            calls.add(new Call(next, expected, result));
            return result;
        }

        boolean pending() { return ackIndex < calls.size(); }

        void ack() { Call call = calls.get(ackIndex++); call.result.complete(call.next); }
    }

    private static final class Time extends Clock {
        Instant wall = Instant.parse("2026-10-15T12:00:00Z");
        long nano;

        void advance(long millis) { wall = wall.plusMillis(millis); nano += millis * 1_000_000; }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }

        @Override public Clock withZone(ZoneId zone) { return this; }

        @Override public Instant instant() { return wall; }
    }
}
