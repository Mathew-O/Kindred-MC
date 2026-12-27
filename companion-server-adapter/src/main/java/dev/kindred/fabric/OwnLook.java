package dev.kindred.fabric;

/**
 * In plain terms: at a crossing held for food a player's own look for animals goes first and has it alone; once that look has nothing more to give, the
 * hold's look has it, and the two never take turns.
 *
 * Technical: F-25c4ea3. The state of the food floor's look at one hold of {@code StrongholdLeg}, with no Minecraft types. It is over for the hold once it has
 * given no step for {@value #NONE} ticks, or has ended {@value #TIMES} times: ended because it was not to be had for a while, below ground say, it may begin again
 * once, and no more, or the hold's climb out and its walk back in could go on by turns (the lead's guard).
 */
final class OwnLook {
    static final int NONE = 40, TIMES = 2;

    private long since = -1, noneSince = -1;
    private int begun;
    private boolean over;

    /** Over for this hold: the hold's look has it. */
    boolean over() { return over; }

    boolean on() { return since >= 0; }

    long ticks(long now) { return since < 0 ? 0 : now - since; }

    int begun() { return begun; }

    /** It gives a step at {@code now}. True as it begins. */
    boolean step(long now) {
        noneSince = -1;
        if (on() || over) return false;
        since = now;
        begun++;
        return true;
    }

    /** To be had, and it gives nothing at {@code now}: whether to wait for it yet. Not for longer than {@value #NONE} ticks on end, and then it is over. */
    boolean waits(long now) {
        if (noneSince < 0) noneSince = now;
        if (now - noneSince < NONE) return true;
        over = true;
        return false;
    }

    /** It has ended: given up, spent or not to be had now. */
    void ends() {
        if (begun >= TIMES) over = true;
        since = noneSince = -1;
    }

    /** The hold over, or a new life. */
    void reset() {
        since = noneSince = -1;
        begun = 0;
        over = false;
    }
}
