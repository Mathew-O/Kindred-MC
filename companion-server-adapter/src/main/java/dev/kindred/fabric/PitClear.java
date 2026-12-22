package dev.kindred.fabric;

/**
 * How far off a hostile it can see must be for its pit in the open to be begun (F-25c4di1h), from that mob's own speed and
 * width, both of which it can see. Pure: no game objects.
 *
 * The dig to the cap takes {@link #DIG_TICKS} (its own cap marker on the staged fixture). A mob chasing on the ground gains
 * its movement-speed attribute times itself a tick against a friction of {@link #FRICTION}, so it makes a × a / (1 −
 * friction) blocks a tick. It strikes when its box, widened sideways by {@link #ATTACK_RANGE} (Minecraft 1.21.1's
 * {@code MobEntity.ATTACK_RANGE}), meets the player's, so from its half width + that + the player's half width between
 * centres. For a zombie (0.23, 0.6 wide) that is the old constant, 12.6. A spider (0.3) made the old constant unsafe: in
 * the targeted run on #750 its deaths were 7 of 10 against main's 3 (the lead's ruling, 2026-12-22).
 */
final class PitClear {
    static final double DIG_TICKS = 96;
    static final double FRICTION = 0.546;
    static final double ATTACK_RANGE = Math.sqrt(2.04) - 0.6;
    static final double PLAYER_HALF_WIDTH = 0.3;

    private PitClear() { }

    /** Blocks a tick a mob of movement-speed attribute {@code speed} makes chasing on the ground. */
    static double blocksPerTick(double speed) {
        return speed * speed / (1 - FRICTION);
    }

    /** The distance a mob of {@code speed} and {@code width} must be beyond, seen, for a pit to be begun. */
    static double radius(double speed, double width) {
        return DIG_TICKS * blocksPerTick(speed) + width / 2 + ATTACK_RANGE + PLAYER_HALF_WIDTH;
    }
}
