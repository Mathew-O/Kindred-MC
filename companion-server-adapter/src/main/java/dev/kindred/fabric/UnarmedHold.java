package dev.kindred.fabric;

import java.util.HashSet;
import java.util.Set;

/**
 * In plain terms: held to fight because backing off gained nothing, a player with no weapon and nothing yet on it still
 * tries its ways out once each (a step away, cover, a hold, its passage) before it fights with whatever it holds. Armed,
 * or with a mob already on it, the hold is as it was.
 *
 * Technical: F-25c4ee (a). A1's gainless hold ({@code PortalRunCampaign.backOffGainlessUntil}) skips `defend`'s low-health
 * block and the hole-up; in e40c12 #8 an unarmed player whose back-off had just failed then fought a spider 5.5 off with
 * gravel. {@link #applies} says when the unarmed rule stands in; {@link #first} gives each step (by its label) at most once
 * per hold, so the ways are spent and the fight comes, as the hold means, rather than a loop of the same way.
 */
final class UnarmedHold {
    private long hold = Long.MIN_VALUE;
    private final Set<String> given = new HashSet<>();

    /** Held to fight, with no sword or axe on the hotbar and no mob on foot in reach: never armed, never with one in reach. */
    static boolean applies(boolean held, boolean armed, boolean mobInReach) {
        return held && !armed && !mobInReach;
    }

    /**
     * Whether the step {@code label} is new to the hold running at {@code now} until {@code holdUntil}; once given, it is not
     * again in that hold. A hold extended while it runs (A1 at each turn a mob is in reach after a back-off; a refused
     * back-off, F-25c4dh12) is the same hold: only one begun after the last ran out gives its ways again.
     */
    boolean first(long now, long holdUntil, String label) {
        if (now >= hold) given.clear();
        hold = now >= hold ? holdUntil : Math.max(hold, holdUntil);
        return given.add(label);
    }
}
