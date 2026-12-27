package dev.kindred.core.record;

import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * In plain terms: what the server has asked the World Record to write and not yet seen written, in the order asked. The
 * rules count it as done; as each write ends its events go on to the exact facts, always in that order.
 *
 * Technical: F-22c212. A write's end is told by a callback, and callbacks don't come in the order asked: one registered
 * after its write had ended ran on the spot, ahead of an earlier write's still queued for the server thread, and took
 * the first events off the queue for its own (20 of 2,500 pairs on a busy machine; a faction just founded was gone from
 * the facts as its home was set). A batch refused at once, for a kind not registered, did the same with no race at all.
 * So a callback doesn't say whose it is: {@link #settle} works from the front while the front's own write has ended, and
 * one that ended waits for those asked before it. Owner-thread only.
 */
public final class UnwrittenEvents {
    private record Asked(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write) { }

    private final ArrayDeque<Asked> asked = new ArrayDeque<>();

    /** {@code drafts} asked to be written, by {@code write}: its events with their ids, or a failure and none of them. */
    public void asked(List<WorldEvent> drafts, CompletableFuture<List<WorldEvent>> write) {
        asked.addLast(new Asked(List.copyOf(drafts), write));
    }

    /** Some write has ended: every one that has, from the front, taken off; its written events given to {@code written} in order. */
    public void settle(Consumer<WorldEvent> written) {
        while (!asked.isEmpty() && asked.peekFirst().write().isDone()) {
            var front = asked.pollFirst();
            if (!front.write().isCompletedExceptionally()) front.write().join().forEach(written);
        }
    }

    /** {@code facts} with everything still asked for folded in, in order. */
    public Ledgers over(Ledgers facts) {
        for (var one : asked) for (var draft : one.drafts()) facts = facts.apply(draft);
        return facts;
    }
}
