package dev.kindred.core.route;

import java.util.List;

/**
 * In plain terms: on its way out from its portal, still under ground, a player may turn back down the way it has come so far. Once that way was found cut, it doesn't
 * think of it again a few steps higher.
 *
 * Technical: pure (F-25c6k50). The way out begins at the cell it could step into its portal from. Looked for no more than once per {@value #AGAIN} blocks moved: the walk so far grows by a cell a
 * step, so the same cut stairs would be another way at each pass, taken, refused and dropped again, with no dig ever begun.
 */
public final class WayOut {
    static final int AGAIN = 8;
    /** Let go for good: till it has stood by its portal again. */
    public static final long FOR_GOOD = Long.MAX_VALUE;

    private Cell foot, looked;
    private long notBefore = Long.MIN_VALUE;

    /** By its portal, at {@code foot}: what it walks from here on is its way out. */
    public void begins(Cell foot) {
        this.foot = foot;
        looked = null;
        notBefore = Long.MIN_VALUE;
    }

    /** Out under the sky, dead or in another world. */
    public void ends() { foot = null; }

    public boolean on() { return foot != null; }

    /** What of {@code wayIn}, the cells since daylight, it has walked since its portal: the portal's foot first. Empty with none. */
    public List<Cell> walked(List<Cell> wayIn) {
        int from = foot == null || wayIn == null ? -1 : wayIn.lastIndexOf(foot);
        return from < 0 || wayIn.size() - from < 2 ? List.of() : List.copyOf(wayIn.subList(from, wayIn.size()));
    }

    /** The same, asked for at {@code feet} as a dig would begin: empty as well where it was looked for close by, or was let go. */
    public List<Cell> soFar(List<Cell> wayIn, Cell feet, long tick) {
        if (foot == null || tick < notBefore || looked != null && looked.squaredDistance(feet) < AGAIN * AGAIN) return List.of();
        looked = feet;
        return walked(wayIn);
    }

    /** The way out so far was let go: till {@code until}, or {@link #FOR_GOOD}. */
    public void letGo(long until) {
        if (until == FOR_GOOD) ends();
        else notBefore = until;
    }
}
