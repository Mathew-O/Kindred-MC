package dev.kindred.fabric;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: the food floor's look for animals (F-25c4ea) remembers which ways have just led to a fight or a death, so
 * the next look goes another way (F-25c6k10). Each such way is passed over for {@link #PASSED_OVER} ticks.
 *
 * Technical: the look's target was kept until it was reached, so a look a fight broke off was taken up again after it, and a
 * death did not end it: on e40c12r seed 20261030 Kindred set out for the same cell in every life from its second respawn on.
 * With every way passed over, the floor's look is spent and its work goes on. No Minecraft types, for its JUnit.
 */
final class FoodLook {
    enum Way { NORTH, EAST, SOUTH, WEST }

    /** As long as an outmatched cave is kept away from ({@code CAVE_DANGER_TICKS}). */
    static final long PASSED_OVER = 6_000;

    private final Map<Way, Long> until = new EnumMap<>(Way.class);

    /** A look that way ended in a fight or a death at {@code now}. */
    void trouble(Way way, long now) {
        until.put(way, now + PASSED_OVER);
    }

    /** The ways not to look at {@code now}. */
    Set<Way> passedOver(long now) {
        until.values().removeIf(end -> end <= now);
        return until.isEmpty() ? EnumSet.noneOf(Way.class) : EnumSet.copyOf(until.keySet());
    }

    /** Every way passed over: no look to take. */
    boolean spent(long now) {
        return passedOver(now).size() == Way.values().length;
    }

    /** The way back from {@code way}. */
    static Way back(Way way) { return Way.values()[(way.ordinal() + 2) % 4]; }

    /** Of the ways not in {@code not}, the one with the fewest places it has stood, north first among equals; null with none (F-25c4ej). */
    static Way freshest(Set<Way> not, java.util.function.ToIntFunction<Way> stood) {
        Way best = null;
        int least = Integer.MAX_VALUE;
        for (Way way : Way.values()) {
            if (not.contains(way)) continue;
            int n = stood.applyAsInt(way);
            if (n < least) { least = n; best = way; }
        }
        return best;
    }

    /** The way from {@code (x, z)} toward {@code (toX, toZ)}, by its longer side. */
    static Way way(int x, int z, int toX, int toZ) {
        int dx = toX - x, dz = toZ - z;
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? Way.EAST : Way.WEST;
        return dz >= 0 ? Way.SOUTH : Way.NORTH;
    }
}
