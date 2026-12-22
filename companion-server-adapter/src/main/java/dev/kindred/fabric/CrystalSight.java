package dev.kindred.fabric;

/**
 * In plain terms: whether a player sees an End crystal (F-22c135k1). A crystal in its iron cage is seen through the bars,
 * as a human sees it; nothing else is seen through.
 *
 * Technical: the vanilla sight line ({@code canSee}: a raycast of collision shapes from its eyes to the target's eyes),
 * except that a hit on iron bars goes on from where the line leaves that block, at most {@link #MAX_BARS} times (a
 * cage's near and far walls, with room for its roof). Any other block stops it. For crystals only: the general
 * perception is unchanged. No Minecraft types, for its JUnit; the adapter gives the raycast.
 */
final class CrystalSight {
    /** Bar blocks a sight line may pass, a cage's two walls and its roof among them. */
    static final int MAX_BARS = 4;

    /** What a raycast stopped at: bars, or anything else. */
    enum Kind { BARS, OTHER }

    /** A raycast's hit: its kind and its block. */
    record Hit(Kind kind, int x, int y, int z) {}

    /** The raycast of collision shapes from one point to another; null when nothing is in the way. */
    interface Caster {
        Hit cast(double fx, double fy, double fz, double tx, double ty, double tz);
    }

    /** Whether the line from one point to the other reaches it, passing at most {@link #MAX_BARS} bar blocks. */
    static boolean reaches(double fx, double fy, double fz, double tx, double ty, double tz, Caster caster) {
        double dx = tx - fx, dy = ty - fy, dz = tz - fz;
        double x = fx, y = fy, z = fz;
        for (int crossed = 0; ; crossed++) {
            Hit hit = caster.cast(x, y, z, tx, ty, tz);
            if (hit == null) return true;
            if (hit.kind() != Kind.BARS || crossed >= MAX_BARS) return false;
            // On from where the line leaves the bars' block, along the whole line's direction.
            double t = Math.min(exit(fx, dx, hit.x()), Math.min(exit(fy, dy, hit.y()), exit(fz, dz, hit.z())));
            if (t >= 1) return true;
            t += 1e-6;
            x = fx + dx * t;
            y = fy + dy * t;
            z = fz + dz * t;
        }
    }

    /** Where along the whole line (0 at its start, 1 at its end) it leaves the block at {@code cell} on one axis. */
    private static double exit(double from, double d, int cell) {
        if (d == 0) return Double.POSITIVE_INFINITY;
        double edge = d > 0 ? cell + 1 : cell;
        return (edge - from) / d;
    }
}
