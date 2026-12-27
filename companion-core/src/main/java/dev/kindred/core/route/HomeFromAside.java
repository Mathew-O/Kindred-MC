package dev.kindred.core.route;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * In plain terms: gone aside from a danger on its way down, a player takes each step down nearer to where it is going again, as
 * soon as the danger lets it, and not all of the way back at the bottom.
 *
 * Technical: F-25c6k20a. By columns only. Its stairs wound round a point further out all the way down, and it came to the portal's
 * level some 32 across from the portal.
 */
public final class HomeFromAside {
    private HomeFromAside() { }

    /**
     * The side to step down to from {@code feet}, come down from {@code from} (null for none), that brings it nearer {@code home}'s
     * column: along the longer way first, else the shorter. Never one {@code barred}, nor back under the cell it came from; none
     * within {@code ring} of the column, where its stairs wind as ever, or where neither goes.
     */
    public static Optional<Side> way(Cell feet, Cell from, Cell home, int ring, Predicate<Side> barred) {
        int dx = home.x() - feet.x(), dz = home.z() - feet.z();
        if (Math.hypot(dx, dz) < ring) return Optional.empty();
        Side alongX = dx == 0 ? null : dx > 0 ? Side.EAST : Side.WEST, alongZ = dz == 0 ? null : dz > 0 ? Side.SOUTH : Side.NORTH;
        boolean xFirst = Math.abs(dx) >= Math.abs(dz);
        for (Side side : new Side[] {xFirst ? alongX : alongZ, xFirst ? alongZ : alongX}) {
            if (side == null || barred.test(side)) continue;
            Cell next = feet.offset(side);
            if (from != null && next.x() == from.x() && next.z() == from.z()) continue;
            return Optional.of(side);
        }
        return Optional.empty();
    }
}
