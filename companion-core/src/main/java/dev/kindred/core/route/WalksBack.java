package dev.kindred.core.route;

/**
 * In plain terms: a player called away from a block it had walked to and could already mine walks back to it as it did the first time.
 *
 * Technical: F-25c6k42. A walk to a block that ends counts as a try, and after one the next walk has to end right beside the block, as
 * after a stand that gave no view of it. A walk that ended where the block could be mined had done its job: its try is given back. Pure: no
 * Minecraft types, no state.
 */
public final class WalksBack {
    /** So often a block's tries are given back; then they count as ever, or one called away again and again would walk to it for good. */
    public static final int MOST = 3;

    /** Whether the {@code tries} counted for a block that can be mined from where the player stands are given back, {@code given} times before. */
    public static boolean givesBack(int tries, int given) { return tries > 0 && given < MOST; }

    private WalksBack() {}
}
