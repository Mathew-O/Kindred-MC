package dev.kindred.fabric;

/**
 * In plain terms: a fight broken off because a flame is at the player's feet is taken up again, but not without end.
 *
 * Technical: F-25c6i20. Counts the fights cut short for a fire at its feet and nothing worse. {@value #MOST} in one spell are no verdict on the fight; from the next on
 * they count as any failure, which sets the fight aside after three. {@value #OVER} ticks without a cut end a spell.
 */
final class FlameCuts {
    static final int MOST = 20, OVER = 100;

    private long last = Long.MIN_VALUE / 2;
    private int cuts;

    /** A cut at {@code tick}: whether the fight is let off for it. */
    boolean letOff(long tick) {
        if (tick - last > OVER) cuts = 0;
        last = tick;
        return ++cuts <= MOST;
    }

    /** The cuts of this spell so far. */
    int cuts() {
        return cuts;
    }
}
