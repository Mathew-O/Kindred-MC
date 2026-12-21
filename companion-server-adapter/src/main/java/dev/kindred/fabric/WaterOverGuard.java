package dev.kindred.fabric;

/**
 * In plain terms: a player climbing for water opens the water over its head only with a bucket to fill, a block to put
 * back over the opening, its breath full and at least half its health.
 *
 * Technical: F-25c4dz. Pure: no Minecraft object. The water fetch's guards for its climb's flag
 * ({@code Digger.wantsWaterOver}); the campaign's {@code waterUp} asks it with what the body holds and how it is.
 */
final class WaterOverGuard {
    private WaterOverGuard() {
    }

    /**
     * An empty bucket to fill, a block of its own to put back over the opening (with none placeable it does not open it at
     * all), full air, and half its health or more.
     */
    static boolean met(boolean emptyBucket, boolean blockToPutBack, int air, int maxAir, float health, float maxHealth) {
        return emptyBucket && blockToPutBack && air >= maxAir && health >= maxHealth / 2;
    }
}
