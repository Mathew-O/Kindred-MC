package dev.kindred.core.survival;

/**
 * F-25c6q6: a craft at a table walks there only with the makings. It walked to its table with none (one stone of the three
 * a pickaxe asks), the plan flipped back on arrival, and it went up and down its stair for the rest of the run (F-25c6q5's
 * fixture). In reach, the craft's own check still says what is missing; out of reach, without the makings, the craft has no
 * task and the plan moves on.
 */
public final class TableWalk {
    private TableWalk() { }

    /** Whether to walk to the table for a craft: only with what it holds making it, or its logs as planks making it. */
    public static boolean walk(boolean makings) {
        return makings;
    }
}
