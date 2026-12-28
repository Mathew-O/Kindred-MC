package dev.kindred.core.route;

import java.util.List;

/**
 * In plain terms: whether the water a player finds itself in is what it poured out itself, and whether a drop lies where that water could have carried it.
 *
 * Technical: F-22c256. Poured water is its source and what runs from it, seven cells along the ground; a pond's is still. Pure: the caller reads the cells.
 */
public final class PouredWater {
    /** How far the water runs along the ground, and how far off a drop it carried comes to rest: it rolls on a little past the water's end. */
    public static final int RUNS = 7, CARRIES = 10;

    /** A cell of water by the player; {@code still} for a source, of its own or a pond's. */
    public record Wet(Cell at, boolean still) { }

    private PouredWater() { }

    /** Whether all the water by the player is what runs from {@code source}, that source with it; false with none. */
    public static boolean standsIn(Cell source, List<Wet> water) {
        boolean poured = false;
        for (Wet wet : water) {
            if (wet.still() && !wet.at().equals(source)) return false;
            poured |= near(wet.at(), source, RUNS);
        }
        return poured;
    }

    /** Whether a drop at {@code at} lies where the water from {@code source} could have left it. */
    public static boolean carriedTo(Cell source, Cell at) { return near(at, source, CARRIES); }

    private static boolean near(Cell at, Cell source, int reach) {
        return Math.abs(at.x() - source.x()) + Math.abs(at.z() - source.z()) <= reach && at.y() <= source.y() + 1 && at.y() >= source.y() - 2;
    }
}
