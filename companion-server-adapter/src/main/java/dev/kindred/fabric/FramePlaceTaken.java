package dev.kindred.fabric;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: a block of its portal frame that a player could not set because it stood in the place itself, or a mob or a friend did. A person steps
 * aside, or waits for the other to move, and sets it then; it does not give the place up.
 *
 * Technical: F-25c4hq. {@link NativePlaceAction}'s refusals with a living body's box in the cell, for the cast's own blocks: its own body, stepped off from
 * at once; another's, tried again after {@value #WAIT} ticks. At most {@value #TRIES} tries a cell, the tenth refusal set aside as any other is. A cell's
 * count starts again once its block is set or it was set aside, every cell's with another site.
 */
final class FramePlaceTaken {
    static final int TRIES = 10;
    static final long WAIT = 20;

    enum Verdict {
        /** Refused for something else, or the last of its tries: handled as before. */
        OTHER,
        /** Its own body in it: off it, then again. */
        STEP_OFF,
        /** Another's body in it: again after {@link #WAIT} ticks. */
        WAIT
    }

    private final Map<Long, Integer> refusals = new HashMap<>();
    private final Set<Long> said = new HashSet<>();
    private long site;

    /** A refusal of the block at {@code cell} of the frame at {@code site}. */
    Verdict refused(long site, long cell, String why) {
        if (this.site != site) {
            this.site = site;
            refusals.clear();
        }
        if (why == null || !why.startsWith(NativePlaceAction.NO_EFFECT + NativePlaceAction.IN_THE_WAY) || why.contains("neither")) return Verdict.OTHER;
        if (refusals.merge(cell, 1, Integer::sum) >= TRIES) {
            refusals.remove(cell);
            return Verdict.OTHER;
        }
        return why.endsWith(NativePlaceAction.OWN_BODY) ? Verdict.STEP_OFF : Verdict.WAIT;
    }

    /** Whether the frame at {@code site} has its line still to come. */
    boolean say(long site) { return said.add(site); }

    /** The block at {@code cell} is set. */
    void completed(long cell) { refusals.remove(cell); }
}
