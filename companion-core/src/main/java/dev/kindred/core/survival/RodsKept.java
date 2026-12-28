package dev.kindred.core.survival;

import java.util.HashMap;
import java.util.Map;

/**
 * In plain terms: a player home from the Nether with a blaze rod puts it in a chest by its portal before it goes back in, and
 * takes it out once it has all that its eyes need. This keeps how long it may spend on that, and which of its chests it has
 * given up on for a while.
 *
 * Technical: F-25c6i10. All three of e40c19's players that brought a rod home died in the Nether with it later. A stay is one
 * time at home between two trips: {@value #WAIT} ticks from the first step asked of it, whatever takes the turn meanwhile. A
 * chest that refuses it {@value #REFUSALS} times running, by a walk or by its lid, counts as gone for {@value #ASIDE} ticks:
 * a plan resting on rods behind a wall would otherwise stand still for good. A chest is named by its cell.
 */
public final class RodsKept {
    /** The most one stay at home may give to putting things away, its wood included. */
    public static final int WAIT = 1_200;
    /** Refusals running after which a chest counts as gone, and for how long. */
    public static final int REFUSALS = 3, ASIDE = 12_000;
    /** The planks a chest takes, and with a crafting table to make first. */
    public static final int CHEST_PLANKS = 8, WITH_TABLE = 12;
    /** Logs taken over and above at a stop for wood: with a table, a chest's worth. */
    public static final int LOGS = 3;

    /** The planks' worth its tools and errands still take before the chest is made: sticks, a table, a pickaxe's handle. */
    public static final int FOR_TOOLS = 12;

    private static final long NONE = Long.MIN_VALUE;

    private long since = NONE;
    private boolean over;
    private final Map<Long, Integer> refusals = new HashMap<>();
    private final Map<Long, Long> aside = new HashMap<>();

    /** Whether this stay may still give a step to it at {@code now}; the first ask begins its clock. */
    public boolean open(long now) {
        if (over) return false;
        if (since == NONE) since = now;
        return now - since < WAIT;
    }

    /** This stay is done with it: put away, or not to be done. False if it was over already. */
    public boolean end() {
        if (over) return false;
        over = true;
        return true;
    }

    /** Over there, or in another life: the next stay has a clock of its own. */
    public void away() {
        since = NONE;
        over = false;
    }

    /** The ticks since this stay's first ask; 0 before it. */
    public long spent(long now) { return since == NONE ? 0 : now - since; }

    /** It could not get to the chest at {@code cell}, or into it. True when that sets it aside. */
    public boolean refused(long cell, long now) {
        if (refusals.merge(cell, 1, Integer::sum) < REFUSALS) return false;
        giveUp(cell, now);
        return true;
    }

    /** The chest at {@code cell} counts as gone from now on, for a while. */
    public void giveUp(long cell, long now) {
        refusals.remove(cell);
        aside.put(cell, now + ASIDE);
    }

    /** It got into the chest at {@code cell}: what refused it before is over. */
    public void reached(long cell) {
        refusals.remove(cell);
        aside.remove(cell);
    }

    /** Whether the chest at {@code cell} counts as gone at {@code now}. */
    public boolean aside(long cell, long now) {
        Long until = aside.get(cell);
        if (until == null) return false;
        if (now < until) return true;
        aside.remove(cell);
        return false;
    }

    /**
     * Whether a chest in the middle of eight cells would cut the way through them: {@code open}, clockwise from the north, says
     * which of the eight can be walked. It does when two sides one can walk to are joined only by the middle.
     */
    public static boolean cuts(boolean[] open) {
        if (open.length != 8) throw new IllegalArgumentException("Eight cells round it");
        int closed = -1;
        for (int i = 0; i < 8 && closed < 0; i++) if (!open[i]) closed = i;
        if (closed < 0) return false;
        int groups = 0;
        boolean side = false;
        for (int i = 1; i <= 8; i++) {
            int at = (closed + i) % 8;
            if (open[at]) side |= at % 2 == 0;
            else {
                if (side) groups++;
                side = false;
            }
        }
        return groups > 1;
    }
}
