package dev.kindred.fabric;

/**
 * In plain terms: after a death a player with trees close by takes the wood for its shield before it goes down for the iron, but not
 * for ever: {@link #BOUND_TICKS}, or two walks refused, then the iron as before, and no second try in that life (F-25c4gy).
 *
 * Technical: begun only with {@link #DAY_LEFT} ticks or more to the day's end, so that the wood never costs it the night outside. A
 * new death starts it afresh. No Minecraft types, for its JUnit.
 */
final class ShieldWood {
    static final long BOUND_TICKS = 1_200, DAY_LEFT = 1_500;
    /** With no log it could go to, how long till it is asked again. */
    static final long AGAIN = 200;
    static final int REFUSALS = 2;

    /** What a pass came to: nothing to do for it, wood first and begun just now, wood first, its wood just in, or given up just now. */
    enum Verdict { NONE, BEGINS, FIRST, DONE, WITHOUT }

    private int deathsSeen = -1;
    private boolean over;
    private long since = -1;
    private int refused;
    /** Whether a walk or a cut of its own has ended well since it began. */
    private boolean worked;

    /**
     * A pass at the shield's makings: {@code deaths} its count so far; {@code wanted}, wood to fetch first; {@code day}, it is
     * day; {@code dayLeft}, ticks to the day's end.
     */
    Verdict pass(long now, int deaths, boolean wanted, boolean day, long dayLeft) {
        life(deaths);
        if (over) return Verdict.NONE;
        if (since < 0) {
            if (!wanted || !day || dayLeft < DAY_LEFT) return Verdict.NONE;
            since = now;
            return Verdict.BEGINS;
        }
        if (now - since >= BOUND_TICKS || refused >= REFUSALS || !day) {
            over = true;
            return Verdict.WITHOUT;
        }
        if (wanted) return Verdict.FIRST;
        over = true;
        return Verdict.DONE;
    }

    /** A new death since the last pass: afresh, whatever it was after when it died. */
    void life(int deaths) {
        if (deaths != deathsSeen) {
            deathsSeen = deaths;
            over = false;
            since = -1;
            refused = 0;
            worked = false;
        }
    }

    /** Whether it is after that wood now. */
    boolean active() { return since >= 0 && !over; }

    /** Whether this life may still have a try, or has one under way. */
    boolean open() { return !over; }

    /** A step of its own ended well. */
    void worked() { if (active()) worked = true; }

    /**
     * No log left that it could go to: over, and true; but begun while another walk was under way and carried off by that before a step of
     * its own had run or been refused, it was no try, and may be begun again.
     */
    boolean end() {
        over = worked || refused > 0;
        if (!over) since = -1;
        return over;
    }

    /** A walk of it was refused. */
    void refused() { if (active()) refused++; }

    long spent(long now) { return since < 0 ? 0 : now - since; }

    int refusals() { return refused; }
}
