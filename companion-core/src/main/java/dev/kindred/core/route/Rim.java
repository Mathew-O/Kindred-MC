package dev.kindred.core.route;

/**
 * F-25c6q2: below its own rim. A pit or an unfinished stair the player dug, open to the sky, walled at head height on
 * three sides or more (a wall there is two or more above its feet, more than a step): no walk gets out of it, and it is
 * not "underground", so the last resort's climb was never asked for, and the goal waited at the bottom (F-25c6q's
 * fixture, 3 of 20). Geometry alone: a walk refused from level ground (to a target across water, behind a cliff) is not
 * a pit and starts no climb.
 */
public final class Rim {
    private Rim() { }

    /** Head-height walls this many sides or more: a pit, or a stair whose way up is more than a step. */
    public static final int WALLED_SIDES = 3;

    /**
     * @param skyLight the dimension has a sky (the Nether has none, and no surface to climb to)
     * @param skyOpen open sky over its head
     * @param walledSides sides whose head-height cell is a wall, or whose ground it has seen is a step and more up
     */
    public static boolean belowOwnRim(boolean skyLight, boolean skyOpen, int walledSides) {
        return skyLight && skyOpen && walledSides >= WALLED_SIDES;
    }
}
