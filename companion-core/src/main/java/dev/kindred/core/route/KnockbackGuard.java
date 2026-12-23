package dev.kindred.core.route;

/**
 * Whether a hit could carry a body over an edge (E-07e2, E-07e4): the reach and fan of a blow as the fight models it. A heavy
 * hitter's throw (a hoglin, a zoglin, a ravager, an iron golem, a piglin brute) is fanned to ±45° and ±90°, since vanilla
 * adds a second push turned by a random angle; a light one's goes straight back.
 *
 * <p>The lengths are measured, 75 blows each (E-07e4), and set a little over the most seen: a hoglin's threw a standing player
 * 6.27 blocks and one in a jump 8.19, a zombie's 1.79 and 3.03, a big magma cube's 2.18. {@link #LIGHT} and {@link #HEAVY}
 * are the older, shorter ones, kept for the step off a drop: 6.5 from every edge would have it backing about on the Nether's ledges.
 */
public final class KnockbackGuard {
    /** How far from a drop a light and a heavy hitter's blow is read to carry a body. */
    public static final double LIGHT = 1.6, HEAVY = 3.6;
    /** How far a blow carries a standing body: how far from lava it keeps. */
    public static final double LIGHT_STANDING = 2.4, HEAVY_STANDING = 6.5;
    /** How far a blow carries a body in a jump: how far from lava or a drop it jumps. */
    public static final double LIGHT_JUMP = 3.3, HEAVY_JUMP = 8.5;
    private static final float[] HEAVY_FAN = {0, -45, 45, -90, 90};
    private static final float[] LIGHT_FAN = {0};

    private KnockbackGuard() {
    }

    /**
     * Whether a blow pushing a body at x, y, z toward {@code away} (degrees) leaves it on safe ground, whichever way the fan
     * turns it: no lava, hazard or deep drop within the blow's reach, short of a wall.
     */
    public static boolean safe(Navigator navigator, double x, double y, double z, float away, boolean heavy) {
        return safe(navigator, x, y, z, away, heavy, heavy ? HEAVY : LIGHT);
    }

    /** As {@link #safe(Navigator, double, double, double, float, boolean)}, for a body the blow would meet in a jump. */
    public static boolean safeInAJump(Navigator navigator, double x, double y, double z, float away, boolean heavy) {
        return safe(navigator, x, y, z, away, heavy, heavy ? HEAVY_JUMP : LIGHT_JUMP);
    }

    private static boolean safe(Navigator navigator, double x, double y, double z, float away, boolean heavy, double reach) {
        for (float turn : heavy ? HEAVY_FAN : LIGHT_FAN) if (!navigator.safeKnockback(x, y, z, away + turn, reach)) return false;
        return true;
    }

    /** The nearest lava, in blocks, a blow within {@code reach} could carry the body into, whichever way the fan turns it; infinite for none. */
    public static double lava(Navigator navigator, double x, double y, double z, float away, boolean heavy, double reach) {
        double nearest = Double.POSITIVE_INFINITY;
        for (float turn : heavy ? HEAVY_FAN : LIGHT_FAN) nearest = Math.min(nearest, navigator.lavaAlong(x, y, z, away + turn, reach));
        return nearest;
    }
}
