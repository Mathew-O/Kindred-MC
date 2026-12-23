package dev.kindred.core.route;

/**
 * In plain terms: how long a walk to a far place has gone on without getting any nearer to it, not counting what the player
 * did besides.
 *
 * Technical: F-25c6k5. Asked on each pass of the walk. Only the time between two passes close together counts: a night dug in,
 * a fight, a meal or an errand puts them further apart than {@link #PASS}, and is left out. A block being broken pauses it and
 * does not reset it: one of deepslate by hand can take longer than the whole of {@link #AFTER}, and is getting somewhere, but
 * a player that only ever nibbles is still found out. Nearer is against the nearest it has been, so to and fro resets nothing.
 */
public final class WalkClock {
    /** Ticks of walking without coming nearer, after which the walk's aim has failed. */
    public static final int AFTER = 600;
    /** Passes further apart than this had something else between them. */
    static final int PASS = 100;
    /** Nearer counts from this many blocks. */
    static final double NEARER = 2;

    private double nearest = Double.MAX_VALUE;
    private long last = Long.MIN_VALUE / 2, spent;

    /** A pass of the walk at tick {@code now}, {@code off} from its goal, a block being {@code breaking} or not. */
    public void pass(long now, double off, boolean breaking) {
        long since = now - last;
        last = now;
        if (off < nearest - NEARER) {
            nearest = off;
            spent = 0;
        } else if (!breaking && since <= PASS) {
            spent += since;
        }
    }

    public boolean failed() { return spent >= AFTER; }

    public long spent() { return spent; }

    public double nearest() { return nearest; }

    public void reset() {
        nearest = Double.MAX_VALUE;
        last = Long.MIN_VALUE / 2;
        spent = 0;
    }
}
