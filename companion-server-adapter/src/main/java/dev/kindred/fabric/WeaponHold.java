package dev.kindred.fabric;

/**
 * In plain terms: how long the End trip's Prepare waits for a weapon it cannot make before it gives it up (F-25c6j6): on the
 * evidence of its own makings chain, never on a timer alone. With nothing in its chain to do from what it sees and holds
 * (the chain empty) for {@link #idleTicks}, or with steps that bring it no makings for {@link #stallTicks}, it moves
 * elsewhere for them, up to {@link #MOVES} times, each new place given {@link #lookTicks}; with nothing there either, it
 * goes through unarmed. A look the chain still offers (logs with none in sight: it explores) keeps it from giving up idle.
 *
 * Technical: the gates' own clocks ({@link FollowUps#IDLE_TICKS}, {@link FollowUps#STALL_TICKS}), as the spare pickaxe's
 * (F-25c6j5); the idle clock runs only while the chain is empty, the stall clock restarts on any makings gain. No
 * Minecraft types, for its JUnit.
 */
final class WeaponHold {
    /** Moves elsewhere for makings before it goes through unarmed. */
    static final int MOVES = 2;

    enum Verdict { NONE, MOVE, THROUGH }

    private final long idleTicks, stallTicks, lookTicks;
    private long since = -1, idleSince = -1;
    private int best = Integer.MIN_VALUE;
    private int moves;
    private boolean over;

    WeaponHold(long idleTicks, long stallTicks, long lookTicks) {
        this.idleTicks = idleTicks;
        this.stallTicks = stallTicks;
        this.lookTicks = lookTicks;
    }

    /**
     * A pass that came to the weapon's step: {@code armed}, it holds one; {@code chainEmpty}, the makings chain had no task;
     * {@code makings}, what it holds toward one (wood and stone, in units). The verdict, and {@link #why()} for a move or
     * the give-up.
     */
    Verdict pass(long now, boolean armed, boolean chainEmpty, int makings) {
        if (over) return Verdict.NONE;
        if (armed) {
            reset();
            return Verdict.NONE;
        }
        if (since < 0 || makings > best) {
            since = now;
            best = makings;
        }
        if (!chainEmpty) idleSince = -1;
        else if (idleSince < 0) idleSince = now;
        long window = moves == 0 ? stallTicks : lookTicks;
        boolean idle = idleSince >= 0 && now - idleSince > idleTicks;
        boolean stalled = now - since > window;
        if (!idle && !stalled) return Verdict.NONE;
        why = idle ? "nothing toward a weapon to be had here" : "its weapon's makings have stalled";
        if (moves < MOVES) {
            moves++;
            since = now;
            idleSince = -1;
            return Verdict.MOVE;
        }
        over = true;
        return Verdict.THROUGH;
    }

    private String why = "";

    /** Why the last move or the give-up came. */
    String why() {
        return why;
    }

    /** Moves made so far. */
    int moves() {
        return moves;
    }

    /** Given up: through unarmed. */
    boolean over() {
        return over;
    }

    /** A new trip, or a weapon in hand: from the start. */
    void reset() {
        since = -1;
        idleSince = -1;
        best = Integer.MIN_VALUE;
        moves = 0;
        over = false;
        why = "";
    }
}
