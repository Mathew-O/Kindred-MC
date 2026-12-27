package dev.kindred.core.route;

/**
 * Along the middle line of a level step of a route from one block to the next beside it (F-25c4eo3). Coordinates are the world's, a block's
 * middle at its half.
 */
public final class LegLine {
    private LegLine() {}

    /** How far along the line it walks at: near enough that it holds against a current straight across within a body's play in a way one wide. */
    static final double AHEAD = 0.15;

    /** How far off the line. */
    public static double off(int fromX, int fromZ, int nextX, double x, double z) {
        return Math.abs(fromX != nextX ? fromZ + 0.5 - z : fromX + 0.5 - x);
    }

    /**
     * The way to face, in the game's degrees, to walk at the line a little ahead of where it stands; NaN from the next block's middle on, where
     * the step is done: it would lead on past it, away from where a way's last block has it come to rest.
     */
    public static float facing(int fromX, int fromZ, int nextX, int nextZ, double x, double z) {
        int sx = nextX - fromX, sz = nextZ - fromZ;
        if ((nextX + 0.5 - x) * sx + (nextZ + 0.5 - z) * sz <= 0) return Float.NaN;
        double dx = sx == 0 ? fromX + 0.5 - x : sx * AHEAD, dz = sz == 0 ? fromZ + 0.5 - z : sz * AHEAD;
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}
