package dev.kindred.core.route;

/**
 * Whether a look taken in the air is to be passed over (F-25c6k18). A planner that answers nothing in mid-jump has not said
 * there is no way: what is under way stands until the player lands. Bounded, since a player on a ladder or in a boat is
 * "in the air" to that planner too, and may be for minutes: after {@link #LANDS_WITHIN} its nothing is taken as it is.
 */
public final class AirHold {
    /** Ticks a jump or a short fall may take: about two seconds. */
    public static final int LANDS_WITHIN = 40;

    private long since = -1;

    /** A look at {@code tick}, in the air or not: true while it is, and has been for no more than {@link #LANDS_WITHIN}. */
    public boolean holds(long tick, boolean inTheAir) {
        if (!inTheAir) {
            since = -1;
            return false;
        }
        // Not looked at for a while: a new jump, not one that long.
        if (since < 0 || tick < last || tick - last > LANDS_WITHIN) since = tick;
        last = tick;
        return tick - since <= LANDS_WITHIN;
    }

    private long last = -1;
}
