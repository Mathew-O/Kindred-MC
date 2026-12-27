package dev.kindred.core.route;

/**
 * Whether a hit could carry a body over an edge (E-07e2, E-07e4): the reach and fan of a blow as the fight models it. A heavy
 * hitter's throw (a hoglin, a zoglin, a ravager, an iron golem, a piglin brute) is fanned to ±45° and ±90°, since vanilla
 * adds a second push turned by a random angle; a light one's goes straight back.
 *
 * <p>A hoglin's throw was measured, 75 blows each way (E-07e4): a standing player goes up to 6.27 blocks, one in a jump 8.19. So a
 * heavy hitter has two longer lengths, a little over those: {@link #HEAVY_STANDING} from lava and {@link #HEAVY_JUMP} for the
 * jump. {@link #HEAVY} is the older one, kept for the step off a drop: 6.5 from every edge would have it backing about on the
 * Nether's ledges. A light hitter's {@link #LIGHT} is short of what was measured too (a zombie's 1.79, and 3.03 in a jump; a
 * big magma cube's 2.18): from lava it has two longer lengths as well (F-25c6n32), {@link #LIGHT_STANDING} and {@link #LIGHT_JUMP}, and from any other edge
 * the old one.
 */
public final class KnockbackGuard {
    /** How far from a drop a light and a heavy hitter's blow is read to carry a body. */
    public static final double LIGHT = 1.6, HEAVY = 3.6;
    /** How far a heavy hitter's blow carries a standing body: how far from lava it keeps. */
    public static final double HEAVY_STANDING = 6.5;
    /** How far it carries a body in a jump: how far from lava or a drop it jumps. */
    public static final double HEAVY_JUMP = 8.5;
    /** How far a light hitter's blow carries a standing body, and one in a jump: kept from lava alone (F-25c6n32). */
    public static final double LIGHT_STANDING = 2.4, LIGHT_JUMP = 3.3;
    private static final float[] HEAVY_FAN = {0, -45, 45, -90, 90};
    private static final float[] LIGHT_FAN = {0};
    /** A light one goes round the player between its look and its blow, farther in the twelve ticks of a jump (that takes the wider fan): F-25c6n32. */
    private static final float[] ROUND_FAN = {0, -45, 45};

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
        return safe(navigator, x, y, z, away, heavy, heavy ? HEAVY_JUMP : LIGHT);
    }

    private static boolean safe(Navigator navigator, double x, double y, double z, float away, boolean heavy, double reach) {
        for (float turn : heavy ? HEAVY_FAN : LIGHT_FAN) if (!navigator.safeKnockback(x, y, z, away + turn, reach)) return false;
        return true;
    }

    /** The nearest lava, in blocks, a heavy hitter's blow could carry a standing body into, whichever way the fan turns it; infinite for none. */
    public static double lava(Navigator navigator, double x, double y, double z, float away) {
        double nearest = Double.POSITIVE_INFINITY;
        for (float turn : HEAVY_FAN) nearest = Math.min(nearest, navigator.lavaAlong(x, y, z, away + turn, HEAVY_STANDING));
        return nearest;
    }

    /** Whether a light hitter's blow could carry a body into lava, standing or {@code jumping} (F-25c6n32); {@code drops}: a deep drop counts as lava. */
    public static boolean lightIntoLava(Navigator navigator, double x, double y, double z, float away, boolean jumping, boolean drops) {
        for (float turn : jumping ? HEAVY_FAN : ROUND_FAN) {
            if (navigator.lavaThrown(x, y, z, away + turn, jumping ? LIGHT_JUMP : LIGHT_STANDING, drops) < Double.POSITIVE_INFINITY) return true;
        }
        return false;
    }

    /** Whether a heavy hitter's blow, at the older length, could carry the body over an edge that is not lava's: a deep drop, or fire. */
    public static boolean drop(Navigator navigator, double x, double y, double z, float away) {
        for (float turn : HEAVY_FAN) {
            if (!navigator.safeKnockback(x, y, z, away + turn, HEAVY) && navigator.lavaAlong(x, y, z, away + turn, HEAVY) == Double.POSITIVE_INFINITY) return true;
        }
        return false;
    }
}
