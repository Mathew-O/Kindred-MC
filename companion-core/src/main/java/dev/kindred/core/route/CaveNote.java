package dev.kindred.core.route;

import java.util.Objects;
import java.util.Optional;

/**
 * In plain terms: where a player gave up its dig down to a portal over an open cave, and since when. If it is still not there a good while
 * later, it digs from farther off.
 *
 * Technical: F-25c6k24c. Of seven players of thirty games that met four drops, four got through by the walk, the made way or a second dig from
 * beside it, within 750 to 15,379 ticks; a farther start at once would have taken them away from there. The note keeps its first tick however
 * often the dig is given up again, and goes once the player is through or its portal is another.
 */
public final class CaveNote {
    /** Ticks after the giving-up in which everything else has its turn. */
    public static final int LATER = 4_800;

    private Object portal;
    private Cell at;
    private long since;

    /** The dig to {@code portal} given up at {@code feet} over an open cave. Given up there before, it is the same giving-up still. */
    public void gaveUp(Object portal, Cell feet, long now) {
        if (!Objects.requireNonNull(portal, "portal").equals(this.portal)) since = now;
        this.portal = portal;
        at = Objects.requireNonNull(feet, "feet");
    }

    /** Where it last gave up its dig to {@code portal}, once that is {@link #LATER} ago; else empty. Bound for another portal, the note is gone. */
    public Optional<Cell> due(Object portal, long now) {
        if (!Objects.requireNonNull(portal, "portal").equals(this.portal)) forget();
        return at != null && now - since >= LATER ? Optional.of(at) : Optional.empty();
    }

    /** How long ago it first gave it up. */
    public long ago(long now) { return now - since; }

    /** Through, or on its way from farther off: nothing left to wait for. */
    public void forget() {
        portal = null;
        at = null;
    }
}
