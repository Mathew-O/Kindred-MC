package dev.kindred.core.route;

import java.util.Optional;

/**
 * In plain terms: a player fighting beside lava looks for the ground near it that is farthest from the lava, and that it can
 * walk straight to without going through the mob. If that is hardly farther than where it stands, it stays.
 *
 * <p>Technical: E-07e4. Straight walks of 1 to {@value #FARTHEST} blocks, sixteen ways, level all along and its sides too, not
 * nearer the mob than {@code clear}; the end with the most room to lava, counted up to {@code enough}, and of those alike the
 * nearest. Only one that ends {@value #WORTH} farther from lava than it stands.
 */
public final class LavaStep {
    /** How much farther from the lava a step must end to be taken. */
    public static final double WORTH = 1.0;
    static final int FARTHEST = 6;
    private static final int WAYS = 16;
    /** Half a player's width, for its sides. */
    private static final double HALF = 0.3;

    /** Where to, and how far that is from lava ({@code enough} at the most). */
    public record Spot(double x, double z, double room) {}

    private LavaStep() {
    }

    /** How far a body at x, y, z is from the nearest lava a push could carry it into, any way, up to {@code enough}. */
    public static double room(Navigator navigator, double x, double y, double z, double enough) {
        double room = enough;
        for (int way = 0; way < WAYS; way++) room = Math.min(room, navigator.lavaAlong(x, y, z, way * 360.0 / WAYS, enough));
        return room;
    }

    /** The step away from lava worth taking from x, y, z, with a mob at {@code mx, mz}; empty for none. */
    public static Optional<Spot> away(Navigator navigator, double x, double y, double z, double mx, double mz, double clear, double enough) {
        double here = room(navigator, x, y, z, enough);
        double keep = Math.min(clear, Math.hypot(x - mx, z - mz));
        Spot best = null;
        double bestLength = 0;
        for (int way = 0; way < WAYS; way++) {
            double radians = Math.toRadians(way * 360.0 / WAYS);
            double sx = -Math.sin(radians), sz = Math.cos(radians);
            for (double length = 0.5; length <= FARTHEST; length += 0.5) {
                double ax = x + sx * length, az = z + sz * length;
                if (!level(navigator, ax, y, az, sx, sz) || Math.hypot(ax - mx, az - mz) < keep - 1.0E-6) break;
                if (length < 1) continue;
                double room = room(navigator, ax, y, az, enough);
                if (room < here + WORTH) continue;
                if (best == null || room > best.room() + 0.25 || room > best.room() - 0.25 && length < bestLength) {
                    best = new Spot(ax, az, room);
                    bestLength = length;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /** Whether a body at x, z, going along sx, sz, has its floor under its middle and both its sides. */
    private static boolean level(Navigator navigator, double x, double y, double z, double sx, double sz) {
        int fy = (int) Math.floor(y + 0.2);
        for (double side : new double[] {0, -HALF, HALF}) {
            if (!navigator.standable(new Cell((int) Math.floor(x - sz * side), fy, (int) Math.floor(z + sx * side)))) return false;
        }
        return true;
    }
}
