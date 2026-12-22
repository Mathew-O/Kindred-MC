package dev.kindred.core.tactics;

/**
 * Cover offered instead of the held fight (F-25c4dh12): after a back-off refused with a mob on foot in reach, a block that
 * walls that mob off comes before the hold, at most {@link #MAX_OFFERS} times a hurt spell, and none again in the spell once
 * one was refused where it was placed; then the hold. The exception to {@code defend}'s own rule (no cover from a mob in
 * reach, which a block put up does not keep off) lives only here: {@link #defendTakesCover} is that rule, unchanged. Pure and
 * deterministic.
 */
public final class CoverInstead {
    /** Cover offers instead of the fight, a hurt spell. */
    public static final int MAX_OFFERS = 2;

    private long spell = Long.MIN_VALUE;
    private int offers;
    private boolean refused;

    /** {@code defend}'s own rule, unchanged: cover from the hunters only with none on foot in reach. */
    public static boolean defendTakesCover(boolean mobOnFootInReach) {
        return !mobOnFootInReach;
    }

    /** Whether cover may be offered instead of the fight in hurt spell {@code spell}: under the bound, none refused. */
    public boolean mayOffer(long spell) {
        roll(spell);
        return offers < MAX_OFFERS && !refused;
    }

    /** One offered; its count this spell. */
    public int offered(long spell) {
        roll(spell);
        return ++offers;
    }

    /** One offered was refused where it was to go: none again this spell, the hold instead. */
    public void refusedAtMutation(long spell) {
        roll(spell);
        refused = true;
    }

    private void roll(long spell) {
        if (spell != this.spell) {
            this.spell = spell;
            offers = 0;
            refused = false;
        }
    }
}
