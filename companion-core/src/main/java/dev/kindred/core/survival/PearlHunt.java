package dev.kindred.core.survival;

/**
 * In plain terms: when a player is well enough to pick a fight with an enderman for its pearl, and a note of the times it
 * left one alone because it wasn't.
 *
 * Technical: F-25c6i17. A hunt is begun, or begun again, only at {@link #BEGIN} health or more; one under way is never cut
 * by this, and fighting back is no hunt and never asked. In 120 staged plays with two endermen, the plan's next hunt begun
 * under sixteen went badly (dead, or under six health) in 26 of 52, at sixteen or more in none of 22.
 *
 * The rest is bookkeeping for one line a meeting: a meeting is the time an enderman it wants is about, ended after
 * {@link #OVER} ticks with none in sight. State of one player, asked once a plan pass; no Minecraft types.
 */
public final class PearlHunt {
    /** The health a hunt is begun at: where a hurt spell ends too, so there is one number (F-25c6i17). */
    public static final float BEGIN = 16;
    /** Ticks with no wanted enderman in sight after which a meeting is over: as the consoles' meetings are counted. */
    public static final long OVER = 1200;

    /** What changed on a pass: nothing, a hunt held off (once a meeting), one begun after all, or a meeting over with none begun. */
    public enum Told { NOTHING, HELD, BEGUN_AFTER_ALL, NEVER_BEGUN }

    private boolean open, held, begun;
    private long seenAt;

    /** Whether a hunt may be given at {@code health}: well enough to begin one, or {@code underWay} already. */
    public static boolean may(float health, boolean underWay) {
        return underWay || health >= BEGIN;
    }

    /**
     * One plan pass at {@code tick}.
     *
     * @param wanted   an enderman in sight, pearls short and armed: what a hunt asks besides the player's health
     * @param may      {@link #may} on this pass
     * @param underWay a hunt's own fight is running
     */
    public Told pass(long tick, boolean wanted, boolean may, boolean underWay) {
        if (wanted || underWay) {
            Told over = open && tick - seenAt > OVER ? close() : Told.NOTHING;
            open = true;
            seenAt = tick;
            if (over != Told.NOTHING) return over; // This meeting's own line on the next pass.
            if (underWay) {
                boolean after = held && !begun;
                begun = true;
                return after ? Told.BEGUN_AFTER_ALL : Told.NOTHING;
            }
            if (!may && !held) {
                held = true;
                begun = false; // Held off after a round: whether it is begun again is what is asked from here.
                return Told.HELD;
            }
            return Told.NOTHING;
        }
        return open && tick - seenAt > OVER ? close() : Told.NOTHING;
    }

    private Told close() {
        boolean never = held && !begun;
        open = held = begun = false;
        return never ? Told.NEVER_BEGUN : Told.NOTHING;
    }
}
