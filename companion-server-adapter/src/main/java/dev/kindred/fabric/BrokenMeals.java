package dev.kindred.fabric;

/**
 * In plain terms: a hiding place where a blaze has twice caught the player eating is no place to eat again; it moves on.
 *
 * Technical: F-25c4fh. A meal is broken off once a blaze sees the player ({@link BlazeWorn#mealBreaksOff}); begun again and again in
 * the same place with the blaze circling, it would nibble to its death. Kept for one healing spell. Pure.
 */
final class BrokenMeals {
    static final int AT_MOST = 2;

    private int broken, x, y, z;

    void spellBegins() { broken = 0; }

    void brokenOffAt(int x, int y, int z) {
        broken = here(x, y, z) ? broken + 1 : 1;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** Whether no meal is begun at this place any more this spell. */
    boolean spentAt(int x, int y, int z) { return broken >= AT_MOST && here(x, y, z); }

    /** The same hiding place: the cell of the last broken meal or one beside it. */
    private boolean here(int x, int y, int z) {
        return broken > 0 && Math.abs(x - this.x) <= 1 && Math.abs(y - this.y) <= 1 && Math.abs(z - this.z) <= 1;
    }
}
