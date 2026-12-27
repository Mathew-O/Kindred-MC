package dev.kindred.core.survival;

/**
 * In plain terms: tells when a player on its way up digs the first block of that climb with its bare hand, so that it is said once.
 *
 * Technical: F-25c4hg, for the log only. A climb goes on while its steps ("Climb ...") are given with no more than {@value #GAP} ticks between
 * two of them, whatever they are for; a death ends it. A block dug out from under water is none of it: a pillar would not spare it.
 */
public final class HandClimb {
    /** Ticks without a step of a climb after which the next is another climb. */
    public static final int GAP = 1200;
    private static final String CLIMB = "Climb ", BY_HAND = " by hand", CLEAR = ": clear ", UNDER_WATER = "out from under the water";

    private long last = Long.MIN_VALUE / 2;
    private boolean said;

    /** The step given at {@code tick}, null for none: whether it is its climb's first block by hand. */
    public boolean first(String label, long tick) {
        if (label == null || !label.startsWith(CLIMB)) return false;
        if (tick - last > GAP) said = false;
        last = tick;
        if (said || !label.endsWith(BY_HAND) || !label.contains(CLEAR) || label.contains(UNDER_WATER)) return false;
        said = true;
        return true;
    }

    public void died() { last = Long.MIN_VALUE / 2; }

    /** What the climb is for, as its label begins. */
    public static String purpose(String label) {
        int colon = label.indexOf(':');
        return colon < 0 ? label : label.substring(0, colon);
    }
}
