package dev.kindred.core.route;

import java.util.HashMap;
import java.util.Map;

/**
 * In plain terms: water stands in a cell the player wants to build its portal frame in. It waits for it to drain, then fills the cell in and digs it out.
 * Water that is back each time comes from beside the cell, where no filling helps: after the third time the place is given up.
 *
 * Technical: F-22c128's wait and fill, F-22c221's bound. Kept by cell for as long as the site is the same, so that two wet cells of one frame that take
 * turns do not start each other's count over; another site begins with none. A cell seen dry for {@value #WAIT} ticks together has drained: its next water
 * is new, the last cast's say, and is waited on like any. Pure: cells and sites are numbers, the caller gives the tick.
 */
public final class FrameWater {
    /** Ticks a cell's water is waited on before it is filled in; as long again after a fill that did not hold, and the site goes. */
    public static final long WAIT = 200;
    /** A gap in the looks at a cell this long starts its wait over; time away from it counts for no more than this. */
    public static final long GAP = 60;
    /** Fills of one cell that did not keep its water out before its site is given up. */
    public static final int FILLS = 3;

    /** What to do about a wet cell: wait, fill it in for the first time or again, or give its site up. */
    public enum Step { WAIT, FIRST_FILL, FILL, GIVE_UP }

    private static final class Cell {
        long from, last, dryFrom = NEVER, on;
        boolean told, filled;
        int back;
    }

    private static final long NEVER = Long.MIN_VALUE;
    private final Map<Long, Cell> cells = new HashMap<>();
    private long site = NEVER;

    /** {@code cell} of {@code site} is looked at and has water in it. */
    public Step wet(long site, long cell, long tick) {
        if (this.site != site) {
            this.site = site;
            cells.clear();
        }
        Cell c = cells.get(cell);
        if (c == null || c.dryFrom != NEVER && tick - c.dryFrom > WAIT) {
            c = new Cell();
            c.from = c.last = tick;
            cells.put(cell, c);
        }
        c.dryFrom = NEVER;
        if (!c.told && tick - c.last > GAP) c.from = tick;
        if (c.filled) {
            c.filled = false;
            c.back++;
        } else if (c.back > 0) {
            c.on += Math.min(tick - c.last, GAP);
        }
        c.last = tick;
        if (c.back >= FILLS || c.on > WAIT) return Step.GIVE_UP;
        if (c.told) return Step.FILL;
        if (tick - c.from < WAIT) return Step.WAIT;
        c.told = true;
        return Step.FIRST_FILL;
    }

    /** {@code cell} of {@code site} is looked at and is dry and open. */
    public void dry(long site, long cell, long tick) {
        Cell c = this.site == site ? cells.get(cell) : null;
        if (c != null && c.dryFrom == NEVER) c.dryFrom = tick;
    }

    /** A block has been put in {@code cell} for its water. */
    public void filled(long cell) {
        Cell c = cells.get(cell);
        if (c != null) c.filled = true;
    }

    /** How often {@code cell}'s water has been back after a fill. */
    public int back(long cell) {
        Cell c = cells.get(cell);
        return c == null ? 0 : c.back;
    }
}
