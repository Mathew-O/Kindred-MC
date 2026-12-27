package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionRecord;
import net.minecraft.server.MinecraftServer;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In plain terms: how long a falling player's water step, or a slow block of its cover, waits for its record to be saved, said once a fall, so that a fall that kills while it waits
 * can be told from a slow disk and from a full queue. It changes nothing.
 *
 * Technical: F-22c225, log only, on the test server only. A clutch may pour once two writes, one after the other, are done: the action's intent, then
 * its dispatch. Every piece of a store's work is timed ({@code SqliteStoreTimesMixin}), and for a clutch the line says: from asked to both written, in
 * milliseconds and in ticks; for each write how much of its store's work stood before it, how long it waited and how long it ran; the longest single
 * piece of any store's work that ended meanwhile; and the time the Java collector took.
 */
public final class ClutchTimes {
    private record Piece(long ended, long ran) { }

    /** What became of one write: work before it in its store, and when it was asked, begun and done. */
    private static final class Write {
        int ahead;
        volatile long asked, began, done;
        String said() { return ahead + " before it, waited " + ms(began - asked) + ", ran " + ms(done - began); }
    }

    private static final Map<Object, AtomicInteger> QUEUED = java.util.Collections.synchronizedMap(new WeakHashMap<>());
    private static final ArrayDeque<Piece> LAST = new ArrayDeque<>();
    /** Set while a clutch's own write is being handed to its store, on the asking thread. */
    private static final ThreadLocal<Write> OWN = new ThreadLocal<>();

    /** From this many ticks on, a placed block's two writes are told of as well: cover asked for at tick 10 stood at 29, not 22 (Offmiddle, #1154). */
    private static final int SLOW = 3;

    private ClutchTimes() { }

    /** A piece of {@code store}'s work as it is queued: the same work, timed. */
    public static Runnable timed(Object store, Runnable work) {
        var queued = QUEUED.computeIfAbsent(store, s -> new AtomicInteger());
        var own = OWN.get();
        int ahead = queued.getAndIncrement();
        if (own != null) {
            own.ahead = ahead;
            own.asked = System.nanoTime();
        }
        return () -> {
            long began = System.nanoTime();
            if (own != null) own.began = began;
            try {
                work.run();
            } finally {
                long ended = System.nanoTime();
                if (own != null) own.done = ended;
                queued.decrementAndGet();
                synchronized (LAST) {
                    LAST.addLast(new Piece(ended, ended - began));
                    while (LAST.size() > 4096) LAST.removeFirst();
                }
            }
        };
    }

    /** {@code writer}, the two writes told of before a clutch may pour, and before a block may go down where they took {@value #SLOW} ticks or more. */
    public static ActionAdmission.Writer told(MinecraftServer server, ActionAdmission.Writer writer) {
        return new ActionAdmission.Writer() {
            private ActionRecord intent;
            private Write first;
            private long asked, gc;
            private int tick;

            @Override public CompletableFuture<ActionRecord> prepare(ActionRecord record) {
                if (!"native_clutch".equals(record.kind()) && !"native_place".equals(record.kind())) return writer.prepare(record);
                intent = record;
                asked = System.nanoTime();
                gc = collected();
                tick = server.getTicks();
                first = new Write();
                return own(first, () -> writer.prepare(record));
            }

            @Override public CompletableFuture<ActionRecord> transition(ActionRecord next, long revision) {
                if (intent == null || next.state() != ActionRecord.State.DISPATCHED || !next.actionId().equals(intent.actionId())) return writer.transition(next, revision);
                var one = first;
                long from = asked, collectedThen = gc;
                int began = tick, between = server.getTicks();
                var second = new Write();
                boolean clutch = "native_clutch".equals(next.kind());
                intent = null;
                return own(second, () -> writer.transition(next, revision)).whenComplete((saved, failure) -> {
                    long now = System.nanoTime(), longest = second.began == 0 ? 0 : now - second.began;
                    second.done = now; // Told from inside its own piece, which is not over yet.
                    synchronized (LAST) {
                        for (var piece : LAST) if (piece.ended() >= from) longest = Math.max(longest, piece.ran());
                    }
                    // A block is placed thousands of times a run: only where its cover would come late by it.
                    if (!clutch && server.getTicks() - began < SLOW) return;
                    KindredMod.LOGGER.info("Written before a {} (F-22c225): asked at tick {}, {} ms and {} tick(s) on both written; the first {}; asked again {} tick(s) on; the second {}; "
                            + "the longest single piece {}; collector {} ms", clutch ? "clutch" : "block", began, ms(now - from), server.getTicks() - began, one.said(), between - began, second.said(), ms(longest), collected() - collectedThen);
                });
            }
        };
    }

    private static <T> T own(Write write, java.util.function.Supplier<T> ask) {
        OWN.set(write);
        try {
            return ask.get();
        } finally {
            OWN.remove();
        }
    }

    private static long collected() {
        long sum = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) sum += Math.max(0, bean.getCollectionTime());
        return sum;
    }

    private static String ms(long nanos) { return String.format(java.util.Locale.ROOT, "%.1f", nanos / 1e6); }
}
