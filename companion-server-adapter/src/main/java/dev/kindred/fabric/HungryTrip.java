package dev.kindred.fabric;

/**
 * In plain terms: when a player in the Nether with nothing to eat, and too hungry to heal, turns for home before it is hurt, and when it lets
 * that be for a while because it gets no nearer.
 *
 * Technical: F-25c4ea1, with no Minecraft types. Of e40c14's 40 visits to the Nether, 16 went in with this sign, and none brought anything home; of those already badly hurt 148 or more from their portal, none of
 * 7 got through it. No limit on how far: no healthy walk was on record. {@value #STALLED} ticks (about three legs of the walk) without getting a block nearer
 * than it has been, and it goes back to its work for {@value #REST}. One trip's clock is not the next's ({@link #forget}): left running, it gave up the way home
 * some 70 ticks after the player came in, standing at its portal, and two of e40c17's six hungry deaths there came of it.
 */
final class HungryTrip {
    static final int STALLED = 1800, REST = 2400;
    /** Let in hungry after a whole day held (F-25c4ea1), it goes home only badly hurt, or at this food or less. */
    static final int LET_IN_FOOD = 6;

    private double best = Double.MAX_VALUE;
    private long bestAt = -1, restUntil = Long.MIN_VALUE;

    /**
     * Whether it goes home for food now. {@code sign}: in the Nether, nothing to eat, its food under what heals it; {@code off}: how far its portal is, or below 0 with none known.
     */
    boolean home(long now, boolean sign, boolean letIn, int food, double off) {
        if (!sign || off < 0 || letIn && food > LET_IN_FOOD) {
            best = Double.MAX_VALUE;
            bestAt = -1;
            return false;
        }
        if (now < restUntil) return false;
        if (bestAt < 0 || off <= best - 1) {
            best = off;
            bestAt = now;
        } else if (now - bestAt >= STALLED) {
            restUntil = now + REST;
            best = Double.MAX_VALUE;
            bestAt = -1;
            return false;
        }
        return true;
    }

    /** Home, or dead: the next time in is another trip, with nothing of this one's clock, nor of a rest from it. */
    void forget() {
        best = Double.MAX_VALUE;
        bestAt = -1;
        restUntil = Long.MIN_VALUE;
    }

    /** Whether it lets the way home be for now, having got no nearer. */
    boolean resting(long now) { return now < restUntil; }
}
