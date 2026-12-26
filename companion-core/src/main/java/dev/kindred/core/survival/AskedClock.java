package dev.kindred.core.survival;

/**
 * In plain terms: how long a player has really been trying to do something, leaving out the time it was busy with something
 * else, such as a fight or a meal.
 *
 * Technical: F-25c6k13. Ticks between one asking and the next count only when they are at most {@value #GAP} apart; a longer
 * gap is time away and adds nothing.
 */
public final class AskedClock {
    /** A step under way is asked for again within this many ticks. */
    public static final long GAP = 40;

    private long last = -1, total;

    /** Asked for at {@code now}: the ticks it has been asked for in all. */
    public long asked(long now) {
        if (last >= 0 && now >= last && now - last <= GAP) total += now - last;
        last = now;
        return total;
    }

    public void reset() {
        last = -1;
        total = 0;
    }
}
