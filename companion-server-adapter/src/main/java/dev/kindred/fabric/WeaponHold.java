package dev.kindred.fabric;

/**
 * In plain terms: how long the End trip's Prepare waits for a weapon it does not have (F-25c6j6): {@link #BOUND_TICKS} from
 * the moment its gate stands open with none, counted straight through, then it goes on without. A stall, progress, or a
 * weapon made and lost again never restarts the clock; only a death or the crossing does. Inside the bound, with nothing
 * toward one to do here, it moves elsewhere for the makings, up to {@link #MOVES} times.
 *
 * Technical: before, the sword term had no bound at all. The bound is e40c12's p90 from that moment to a weapon in hand
 * (24,783 game ticks, Kaplan-Meier over 13 episodes of which 2 ended in a death first and 1 at the log's end), 24,000 by the
 * lead's rule. No Minecraft types, for its JUnit.
 */
final class WeaponHold {
    static final long BOUND_TICKS = 24_000;
    /** Moves elsewhere for makings, inside the bound. */
    static final int MOVES = 2;

    /** What a pass at the gate came to: nothing new, its clock started, or its weapon given up. */
    enum Verdict { NONE, START, THROUGH }

    private final long idleTicks;
    private int deathsSeen, moves;
    private long since = -1, idleSince = -1;
    private boolean over;

    WeaponHold(long idleTicks) {
        this.idleTicks = idleTicks;
    }

    /** A pass at the Nether trip's gate: {@code deaths} its own count so far, {@code armed} a stone or better sword or axe held. */
    Verdict pass(long now, int deaths, boolean armed) {
        if (deaths > deathsSeen) {
            deathsSeen = deaths;
            reset();
        }
        if (over || armed && since < 0) return Verdict.NONE;
        if (since < 0) {
            since = now;
            return Verdict.START;
        }
        if (armed || now - since < BOUND_TICKS) return Verdict.NONE;
        over = true;
        return Verdict.THROUGH;
    }

    /**
     * A pass that came to the weapon's step: {@code nothingToDo}, its makings chain gave no task. True when it should move
     * elsewhere for them now: idle here for the gate's idle clock, with a move left.
     */
    boolean move(long now, boolean nothingToDo) {
        if (over || since < 0 || moves >= MOVES || !nothingToDo) {
            idleSince = -1;
            return false;
        }
        if (idleSince < 0) idleSince = now;
        if (now - idleSince <= idleTicks) return false;
        idleSince = -1;
        moves++;
        return true;
    }

    /** Its weapon given up for this trip. */
    boolean over() {
        return over;
    }

    int moves() {
        return moves;
    }

    /** The trip begun, or a new life: no clock runs. */
    void reset() {
        since = -1;
        idleSince = -1;
        moves = 0;
        over = false;
    }
}
