package dev.kindred.core.route;

/**
 * Whether a hit could carry a body over an edge (E-07e2): the reach and fan of a blow as the fight models it. A heavy
 * hitter's toss (a hoglin, a zoglin, a ravager, an iron golem, a piglin brute) is read as 3.6 blocks, and fanned to
 * ±45° and ±90°, since vanilla adds a second push turned by a random angle. A light one's is read as 1.6 blocks straight
 * back. These are today's numbers; whether they are right is a separate, measured change.
 */
public final class KnockbackGuard {
    /** How far a light hitter's blow is read to carry a body. */
    public static final double LIGHT = 1.6;
    /** How far a heavy hitter's toss is read to carry a body. */
    public static final double HEAVY = 3.6;
    private static final float[] HEAVY_FAN = {0, -45, 45, -90, 90};
    private static final float[] LIGHT_FAN = {0};

    private KnockbackGuard() {
    }

    /**
     * Whether a blow pushing a body at x, y, z toward {@code away} (degrees) leaves it on safe ground, whichever way the fan
     * turns it: no lava, hazard or deep drop within the blow's reach, short of a wall.
     */
    public static boolean safe(Navigator navigator, double x, double y, double z, float away, boolean heavy) {
        for (float turn : heavy ? HEAVY_FAN : LIGHT_FAN) if (!navigator.safeKnockback(x, y, z, away + turn, heavy ? HEAVY : LIGHT)) return false;
        return true;
    }
}
