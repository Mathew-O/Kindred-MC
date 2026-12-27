package dev.kindred.core.survival;

/**
 * In plain terms: a healthy player with a weapon and a shield walls itself off from the same zombies once. When it opens up and they
 * are still there, it fights them.
 *
 * Technical: F-25c6k40. A dark passage is sealed against two or more mobs after the player (F-25c4dc). Opened by its own work with the
 * same two behind it, it was sealed again at once: 30 times in 57 minutes in one game of main-t74, at 20 health. Pure: no Minecraft
 * types, no state.
 */
public final class SealsOnce {
    /** So many mobs after it, down one passage, are sealed out. */
    public static final int MANY = 2;
    /** Health from which it fights those it has sealed off once. */
    public static final float FIT = 14;
    /** Ticks after which it no longer knows them for the same. */
    public static final int KEPT = 12_000;

    /**
     * Whether a block of a seal that would go in is left out: {@code after} mobs after the player, {@code known} of them zombies it has
     * sealed itself off from once, {@code others} of them no zombies. Never by a player not fit to fight them, whatever their number, nor
     * with another kind among them.
     */
    public static boolean leavesOut(int after, int known, int others, float health, boolean weapon, boolean shield) {
        return health >= FIT && weapon && shield && known > 0 && others == 0 && after - known < MANY;
    }

    private SealsOnce() {}
}
