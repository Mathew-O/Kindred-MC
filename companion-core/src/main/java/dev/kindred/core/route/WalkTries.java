package dev.kindred.core.route;

/**
 * In plain terms: how often a walk to one place has been tried and has not brought the player any nearer.
 *
 * Technical: F-25c6k4, F-25c6k24, F-25c6k24d. By the walk and not by the ask. A walk set out nearer than any before is headway and
 * begins the count afresh. One refused, or ended short, counts once: counted where it failed and again as the next set out from the
 * same place, two refusals within a tick were three tries, and on 707 a player gave its own stairs up for a table that stood on them.
 */
public final class WalkTries {
    private final double nearer;
    private double best = Double.MAX_VALUE;
    private int misses;
    private boolean counted;

    /** {@code nearer}: how much nearer a walk must set out than the best before it for headway. */
    public WalkTries(double nearer) { this.nearer = nearer; }

    /** A walk dispatched with {@code left} to go. */
    public void setOut(double left) {
        if (left <= best - nearer) {
            best = left;
            misses = 0;
        } else if (!counted) {
            misses++;
        }
        counted = false;
    }

    /** That walk refused, or ended short. */
    public void missed() {
        misses++;
        counted = true;
    }

    /** Whether {@code most} of them came to nothing. */
    public boolean over(int most) { return misses >= most; }

    public void reset() {
        best = Double.MAX_VALUE;
        misses = 0;
        counted = false;
    }
}
