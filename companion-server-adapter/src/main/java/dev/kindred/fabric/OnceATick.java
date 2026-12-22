package dev.kindred.fabric;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * In plain terms: the plan's answer for this tick, kept, so that asking again in the same tick gets the same answer
 * instead of planning again (F-25c6j8). The runtime evaluates a player's candidates more than once in a tick (the
 * attention scheduler's slices, the refresh before its native tick) and inspection evaluates them too; each evaluation
 * called the campaign's stateful {@code next}, so state counted per call was lost or counted twice: on F-25c6j5's
 * 77681695 a one-shot hand-off was spent on a dropped call, and the dig down to a portal could be given up on one
 * refusal asked twice.
 *
 * Technical: the answer is kept per (tick, revision). The revision moves with each event that makes a new decision due
 * in the same tick (a task started, finished in any way, refused, interrupted; a task of its own in the plan's place;
 * a changed goal): after one, the next ask plans afresh. No Minecraft types, for its JUnit.
 */
final class OnceATick<T> {
    private long tick = Long.MIN_VALUE;
    private long revision;
    private long keptRevision = -1;
    private T kept;
    private boolean any;

    /** The answer for {@code tick}: the one kept if this tick's and no event since, else {@code plan}'s, kept. */
    T decide(long tick, Supplier<T> plan) {
        if (any && tick == this.tick && keptRevision == revision) return kept;
        kept = plan.get();
        any = true;
        this.tick = tick;
        keptRevision = revision;
        return kept;
    }

    /** Whether {@link #decide} at {@code tick} would give the kept answer rather than plan. */
    boolean kept(long tick) {
        return any && tick == this.tick && keptRevision == revision;
    }

    /** The last answer, whatever its tick, without planning: for inspection, which never plans. */
    Optional<T> last() {
        return any ? Optional.ofNullable(kept) : Optional.empty();
    }

    /** An event that makes a new decision due: the next ask plans afresh, even in this tick. */
    void bump() {
        revision++;
    }

    long revision() {
        return revision;
    }
}
