package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;

/**
 * Whose turn it is for a player with its feet in a block and its head under water (F-25c4fv): the way up first, since such a body can swim out
 * of the block; the dig of that block once if the swim got it nowhere; then the swim again. Pure.
 */
public final class FeetHeld {
    /** Ticks of the swim in one cell after which it gets nowhere, and at most how long the dig then has: gravel under water takes some 90. */
    public static final int SWIM_TICKS = 20, DIG_TICKS = 150;
    /** Its feet free this long, the spell is over and the next has a dig of its own. */
    public static final int OVER_TICKS = 40;

    private Cell cell;
    private long since, digUntil, heldAt = Long.MIN_VALUE / 2;
    private boolean dug;

    /** Its feet are held in {@code at} now; asked each tick or each time a step is wanted. */
    public void held(long tick, Cell at) {
        if (tick - heldAt > OVER_TICKS) {
            cell = null;
            dug = false;
            digUntil = 0;
        }
        heldAt = tick;
        if (at.equals(cell)) return;
        cell = at;
        since = tick;
    }

    /**
     * Whether the dig has the turn and can be had ({@code can}: the block may be broken, with what it holds, from where it is now). Begun now
     * if the swim has got it nowhere and it has not dug in this spell; never for a dig it can't be given, which would only cost it the swim.
     */
    public boolean digs(long tick, boolean can) {
        if (!can || cell == null || tick - heldAt > OVER_TICKS) return false;
        if (!dug && tick - since >= SWIM_TICKS) {
            dug = true;
            digUntil = tick + DIG_TICKS;
        }
        return turn(tick);
    }

    /** Whether the dig's turn, once begun, still runs. */
    public boolean turn(long tick) {
        return cell != null && tick - heldAt <= OVER_TICKS && tick < digUntil;
    }

    /** Whether this spell has said its line, once. */
    private long saidAt = Long.MIN_VALUE / 2;
    public boolean say(long tick) {
        boolean first = tick - saidAt > OVER_TICKS;
        saidAt = tick;
        return first;
    }
}
