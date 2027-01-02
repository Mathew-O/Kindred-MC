package dev.kindred.core.route;

/**
 * In plain terms: how far along a way it knows a player has come, and when that gets it nowhere.
 *
 * Technical: pure (F-25c6k50). Counts the cells left along the way, not how far off the portal is: a stair that turns leads away from it for a while. The clock runs only while the way is asked
 * for, so a fight or a night on it is no stall. Before it is on the way, the blocks to its first cell count in the same manner.
 */
public final class KnownWayWalk {
    /** Asked for so long with no cell gained, it is given up. */
    public static final int STALL = 1_200;
    /** Two asks further apart than this were not one after the other. */
    private static final int GAP = 40;
    /** Walks refused at one place before the next is tried otherwise: a leg, a short leg, a cell further on. */
    public static final int LEG = 14, SHORT = 2, ROUND = 6, TRIES = 3;

    private int least = Integer.MAX_VALUE, tries;
    private long asked = Long.MIN_VALUE / 2, idle;

    public void reset() {
        least = Integer.MAX_VALUE;
        tries = 0;
        asked = Long.MIN_VALUE / 2;
        idle = 0;
    }

    /** Asked for at {@code tick} with {@code left} to go: whether it still gets somewhere. */
    public boolean goesOn(int left, long tick) {
        long since = tick - asked;
        asked = tick;
        if (left < least) {
            least = left;
            tries = 0;
            idle = 0;
            return true;
        }
        if (since > 0 && since <= GAP) idle += since;
        return idle < STALL;
    }

    /** Whether it was asked for just before {@code tick} (F-25c6k53): while it is not, nothing here runs. */
    public boolean asked(long tick) { return tick - asked <= GAP; }

    /** A walk on it found no way: whether the way is cut there. */
    public boolean cut() { return ++tries >= TRIES; }

    /** How many cells on the next walk goes. */
    public int leg() { return tries == 0 ? LEG : tries == 1 ? SHORT : ROUND; }

    public int tries() { return tries; }
}
