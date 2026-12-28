package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;

import java.util.Objects;

/**
 * In plain terms: how long a player with nothing to dig with has waited behind its own closed wall for mobs it doesn't see. After a minute it
 * has waited long enough there, and doesn't begin to wait anew one block further on.
 *
 * Technical: F-25c4hx. Asked once a look. The ticks are counted for a place, {@value #PLACE} blocks round where the wait began, over all the
 * times it shuts itself in there; a mob it sees begins them again. Not safe for more than one thread.
 */
public final class ShutIn {
    /** So long it waits unseeing, in ticks. */
    public static final int LIMIT = 1_200;
    /** So near is the same place. */
    public static final int PLACE = 16;
    /** Looks further apart than this are two waits, and what lies between is not counted. */
    static final int GAP = 100;

    private Cell place;
    private long waited, last = Long.MIN_VALUE / 2;

    /** At {@code feet}, {@code waiting} behind a closed wall and seeing nothing of what is after it, or not: whether it has waited long enough here. */
    public boolean over(long tick, Cell feet, boolean waiting) {
        Objects.requireNonNull(feet, "feet");
        if (place != null && place.squaredDistance(feet) > PLACE * PLACE) place = null;
        if (place == null) {
            if (!waiting) return false;
            place = feet;
            waited = 0;
            last = Long.MIN_VALUE / 2;
        }
        if (waiting) {
            if (tick > last && tick - last <= GAP) waited += tick - last;
            last = tick;
        }
        return waited >= LIMIT;
    }

    /** Whether it has waited long enough here and is on its way out: until it is {@value #PLACE} blocks from where the wait began, or sees one of them. */
    public boolean leaving(Cell feet) { return place != null && waited >= LIMIT && place.squaredDistance(feet) <= PLACE * PLACE; }

    /** Whether {@code cell} is of the place it waits, or waited, at. */
    public boolean samePlace(Cell cell) { return place != null && place.squaredDistance(cell) <= PLACE * PLACE; }

    /** One of them seen: what it waits for is there, and the wait begins again. */
    public void seen() { waited = 0; }

    public long waited() { return waited; }
}
