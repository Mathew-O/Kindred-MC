package dev.kindred.fabric;

import java.util.HashMap;
import java.util.Map;

/**
 * In plain terms: a block or bed an AI player went to set down, refused only because its own inventory changed while the
 * placement was being recorded (a drop picked up meanwhile), with nothing placed, is tried again a couple of times before
 * it is passed over, as a player whose hand was jogged just tries again.
 *
 * Technical: F-25c4eg. The two refusals here are raised before anything is taken or placed: {@link NativePlaceAction}'s
 * whole-inventory snapshot no longer matching when its admission came back ready, and {@link NativeBedAction}'s. Their
 * texts are these constants, used both where they are raised and where they are matched, so the two cannot drift apart.
 * A close whose outcome is uncertain carries another text and is never matched. Per cell, at most {@value #RETRIES}
 * such refusals in {@value #WINDOW} ticks are retried; the next is set aside as any other refusal is, so a cell refused
 * this way every time cannot be retried without end. A completed placement at the cell clears its count.
 */
final class StaleRetry {
    /** {@link NativePlaceAction}'s refusal with nothing placed. */
    static final String PLACE = "Placement preconditions, claim, or policy no longer valid";
    /** {@link NativeBedAction}'s refusal with nothing placed. */
    static final String BED = "Owned inventory changed before the bed was set down";
    static final int RETRIES = 2;
    static final long WINDOW = 200;

    enum Verdict {
        /** Not a stale refusal: the caller handles it as before. */
        OTHER,
        /** A stale refusal within the bound: tried again, not set aside. */
        RETRY,
        /** A stale refusal past the bound: set aside, as any other refusal. */
        SET_ASIDE
    }

    private record Spell(long since, int count) {}

    private final Map<Long, Spell> spells = new HashMap<>();

    /** Whether a refusal's reason is one of the two raised before anything was taken or placed. */
    static boolean stale(String why) {
        return why != null && (why.startsWith(PLACE) || why.startsWith(BED));
    }

    /** A refusal of a placement at {@code cell} at {@code tick}: whether it is tried again. */
    Verdict refused(long cell, String why, long tick) {
        if (!stale(why)) return Verdict.OTHER;
        var spell = spells.get(cell);
        if (spell == null || tick - spell.since() >= WINDOW) spell = new Spell(tick, 0);
        spell = new Spell(spell.since(), spell.count() + 1);
        if (spell.count() > RETRIES) {
            spells.remove(cell);
            return Verdict.SET_ASIDE;
        }
        spells.put(cell, spell);
        return Verdict.RETRY;
    }

    /** A placement at {@code cell} completed: its count starts again. */
    void completed(long cell) {
        spells.remove(cell);
    }
}
