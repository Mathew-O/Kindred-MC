package dev.kindred.fabric;

/**
 * In plain terms: a player that cannot get at its foe because of an edge between them gives the fight up after a second at that edge, however often it
 * steps back from it and up to it again.
 *
 * Technical: F-25c6i18. The ticks at the edge in one fight, all together; afresh only once the foe is {@link #NEARER} nearer than as the count began, or,
 * a mob on foot, has moved on by as much, since it is then coming round. Pure.
 */
final class EdgeStand {
    /** Ticks at the edge, those of the steps up to it again not counted: about two seconds of a fight. */
    static final int MOST = 20;
    static final double NEARER = 1;

    private int ticks;
    private double began, x, z;

    /** The foe now, {@code distance} off at x, z; {@code onFoot}: one that walks to its foe. */
    void look(double distance, boolean onFoot, double x, double z) {
        if (ticks > 0 && (distance <= began - NEARER || onFoot && Math.hypot(x - this.x, z - this.z) >= NEARER)) ticks = 0;
    }

    /** One tick more at the edge. Whether that is enough. */
    boolean stands(double distance, double x, double z) {
        if (ticks++ == 0) {
            began = distance;
            this.x = x;
            this.z = z;
        }
        return ticks >= MOST;
    }
}
