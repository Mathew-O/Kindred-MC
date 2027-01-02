package dev.kindred.core.survival;

/**
 * In plain terms: a player that fights on a floor that burns gets off it first and fights then; and if it can't get off, it fights on, crouched, where the floor does it no harm.
 *
 * Technical: F-25c6i38, pure: how long the way off goes before the fight. One spell is a stay on such a floor; a hop from it is no end of one. The way off goes first until it has ended {@value #REFUSED} times
 * in the cell it began in, or {@value #LONGEST} ticks after a fight first gave way to it. From then on the fight goes first until the spell is over: else the two would give way to each other for good, as fight
 * and hazard did before.
 */
public final class OffHotFloor {
    /** The farthest the ground that doesn't burn may be, in blocks, for the walk there to go before a fight: crouched, it makes some 1.3 a second. */
    public static final double WITHIN = 4;
    public static final int REFUSED = 2, LONGEST = 100;

    private boolean on, stepping;
    private long from, gaveWay = -1;
    private int refused;

    /** Each tick: whether it stands on such a floor, on the ground or not, whether its way off is under way, and the cell it is in. */
    public void tick(boolean hot, boolean onGround, boolean stepping, long cell) {
        if (!hot) {
            if (onGround) reset();
            return;
        }
        on = true;
        if (stepping && !this.stepping) from = cell;
        if (!stepping && this.stepping && from == cell) refused++;
        this.stepping = stepping;
    }

    /** Asked with a fight on offer or under way, and a way off: whether that goes first. */
    public boolean first(long now) {
        if (!on) return false;
        if (gaveWay < 0) gaveWay = now;
        return !givenUp(now);
    }

    /** Whether its way off has had its turns in this spell. */
    public boolean givenUp(long now) { return refused >= REFUSED || gaveWay >= 0 && now - gaveWay >= LONGEST; }

    /** Whether it stays there crouched, a cell beside it or not: a fight and the way off have met in this spell, or that has had its turns. A walk over the corner of such a floor is neither. */
    public boolean crouches(long now) { return on && (gaveWay >= 0 || givenUp(now)); }

    public void reset() {
        on = stepping = false;
        gaveWay = -1;
        refused = 0;
    }
}
