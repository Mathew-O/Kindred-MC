package dev.kindred.fabric;

import java.util.HashMap;
import java.util.Map;

/**
 * The fortress search's memory of its turns (F-25c6v): which ways it gave up near here, and whether it has yet moved
 * along the way it last turned to. Without it a turn to a way that looked open and could not be walked was undone in the
 * same pass and taken again in the next, 3,459 times at one cell, each turn starting its stall clock and its made-way
 * passes over so neither could end it. No world access.
 */
final class SearchTurns {
    /** How far from where it gave a way up it must stand before that way may be turned to again: the lava-sea memory's. */
    static final double FORGET = 24;
    /** How far along a new way it must have moved before the turn starts the stall clock and the made-way passes over. */
    static final double MOVED = 4;

    private final Map<Integer, int[]> gaveUp = new HashMap<>();
    private boolean pending;

    /** A new crossing: nothing given up, no turn pending. */
    void clear() {
        gaveUp.clear();
        pending = false;
    }

    /** No way on along {@code way} (a direction's index) from the block {@code (x, z)}. */
    void giveUp(int way, int x, int z) { gaveUp.put(way, new int[] {x, z}); }

    /** Whether {@code way} was given up within {@link #FORGET} blocks of {@code (x, z)}; forgotten once farther. */
    boolean barred(int way, int x, int z) {
        int[] at = gaveUp.get(way);
        if (at == null) return false;
        if (Math.hypot(x - at[0], z - at[1]) <= FORGET) return true;
        gaveUp.remove(way);
        return false;
    }

    /** It turned to another way: its clocks run on until it has moved along it. */
    void turned() { pending = true; }

    /** Its clocks were started over for a reason of their own (the stall clock ran out, a new search). */
    void settled() { pending = false; }

    boolean pending() { return pending; }

    /** New ground {@code gained} along its way: whether its clocks start over now. A pending turn's do at {@link #MOVED}. */
    boolean headway(double gained) { return !pending || gained >= MOVED; }
}
