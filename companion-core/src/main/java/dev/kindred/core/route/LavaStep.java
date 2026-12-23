package dev.kindred.core.route;

import java.util.List;
import java.util.Optional;

/**
 * In plain terms: a player fighting a hoglin beside lava it sees looks for the ground near it that is farthest from that lava, and
 * that it can walk straight to without going through the mob or ending by a drop. If that is hardly farther than where it
 * stands, it stays.
 *
 * <p>Technical: E-07e4. Straight walks of 1 to {@value #FARTHEST} blocks, sixteen ways, level all along and its sides too, not
 * nearer the mob than {@code clear}; the end with the most room to lava, counted up to {@code enough}, and of those alike the
 * nearest. Only one that ends {@value #WORTH} farther from lava than it stands. Room is measured to the lava it was given, what the
 * player sees from where it stands: lava it does not see is not counted, wherever the walk goes. No end is taken where a blow from
 * the mob, as it stands now, could carry it over a drop, unless one could already where it stands.
 */
public final class LavaStep {
    /** How much farther from the lava a step must end to be taken. */
    public static final double WORTH = 1.0;
    /** The longest step, in blocks. */
    public static final int FARTHEST = 6;
    private static final int WAYS = 16;
    /** Half a player's width, for its sides. */
    private static final double HALF = 0.3;

    /** Where to, and how far that is from lava ({@code enough} at the most). */
    public record Spot(double x, double z, double room) {}

    private LavaStep() {
    }

    /** How far x, z is across from the nearest of {@code lava}'s cells, up to {@code enough}. */
    public static double room(List<Cell> lava, double x, double z, double enough) {
        double room = enough;
        for (Cell cell : lava) {
            double dx = Math.max(0, Math.max(cell.x() - x, x - cell.x() - 1)), dz = Math.max(0, Math.max(cell.z() - z, z - cell.z() - 1));
            if (dx < room && dz < room) room = Math.min(room, Math.hypot(dx, dz));
        }
        return room;
    }

    /** The step away from {@code lava} worth taking from x, y, z, with a mob at {@code mx, mz}; empty for none. */
    public static Optional<Spot> away(Navigator navigator, List<Cell> lava, double x, double y, double z, double mx, double mz, double clear, double enough) {
        double here = room(lava, x, z, enough);
        if (here + WORTH > enough) return Optional.empty();
        double keep = Math.min(clear, Math.hypot(x - mx, z - mz));
        boolean byDrop = KnockbackGuard.drop(navigator, x, y, z, away(x, z, mx, mz));
        Spot best = null;
        double bestLength = 0;
        for (int way = 0; way < WAYS; way++) {
            double radians = Math.toRadians(way * 360.0 / WAYS);
            double sx = -Math.sin(radians), sz = Math.cos(radians);
            for (double length = 0.5; length <= FARTHEST; length += 0.5) {
                double ax = x + sx * length, az = z + sz * length;
                if (Math.hypot(ax - mx, az - mz) < keep - 1.0E-6 || !level(navigator, ax, y, az, sx, sz)) break;
                if (length < 1) continue;
                double room = room(lava, ax, az, enough);
                if (room < here + WORTH) continue;
                boolean better = best == null || room > best.room() + 0.25 || room > best.room() - 0.25 && length < bestLength;
                if (!better || !byDrop && KnockbackGuard.drop(navigator, ax, y, az, away(ax, az, mx, mz))) continue;
                best = new Spot(ax, az, room);
                bestLength = length;
            }
        }
        return Optional.ofNullable(best);
    }

    /** The way a blow from a mob at {@code mx, mz} pushes a body at x, z, in Minecraft's degrees. */
    private static float away(double x, double z, double mx, double mz) {
        return (float) Math.toDegrees(Math.atan2(-(x - mx), z - mz));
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
