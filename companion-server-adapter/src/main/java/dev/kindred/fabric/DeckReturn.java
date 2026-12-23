package dev.kindred.fabric;

/**
 * In plain terms: a player far below a Nether fortress's deck goes back up to it before it looks for blazes again (F-25c6n10):
 * first the way it came, to the last place it stood level with the deck; else up from where it is; then across to it.
 *
 * Technical: the stage and its clock, nothing else. In e40c12r four visits on seed 303 spent 94,731 ticks under Y 60 with the
 * deck at 73, the search counting them as at the fortress. A try lasts {@link #TRY} ticks; given up, the search goes on where
 * it is for {@link #REST}, then another try. No Minecraft types, for its JUnit.
 */
final class DeckReturn {
    /** More than this many blocks under the deck is below the fortress, not at it. */
    static final int BELOW = 6;
    /** Up, for the way across, once no more than this under it. */
    static final int LEVEL = 1;
    static final long TRY = 2_400, REST = 2_400;
    /** The way it came got no nearer for this long: up from here instead. */
    static final long STALL = 200;

    enum Stage { NONE, TRAIL, CLIMB, ACROSS }

    private Stage stage = Stage.NONE;
    private long began, restUntil = Long.MIN_VALUE, nearerAt;
    private double nearest;
    /** How the last try ended, for its line; null while one runs or once told. */
    private String ended;

    /**
     * A pass at {@code now}: {@code under} blocks below the deck; {@code trail} blocks from the last place it stood level with
     * it, or -1 with none; {@code refused} the walk there set aside; {@code onDeck} it stands on the fortress.
     */
    Stage pass(long now, int under, double trail, boolean refused, boolean onDeck) {
        if (stage == Stage.NONE) {
            if (onDeck || under <= BELOW || now < restUntil) return stage;
            began = now;
            ended = null;
            to(trail >= 0 && !refused ? Stage.TRAIL : Stage.CLIMB, now);
            return stage;
        }
        if (onDeck) return end("up on it", now, false);
        if (now - began > TRY) return end("given up", now, true);
        if (stage == Stage.ACROSS) {
            if (under > BELOW) to(Stage.CLIMB, now);
        } else if (under <= LEVEL) {
            to(Stage.ACROSS, now);
        } else if (stage == Stage.TRAIL) {
            if (trail >= 0 && trail < nearest - 1) {
                nearest = trail;
                nearerAt = now;
            }
            if (trail < 2 || refused || now - nearerAt > STALL) to(Stage.CLIMB, now);
        }
        return stage;
    }

    /** No step to be had for its stage: the try is over, and the search goes on where it is. */
    void none(String why, long now) {
        end(why, now, true);
    }

    /** Up by the deck, the rest the search's own: over, and no rest. */
    void done(String why) {
        stage = Stage.NONE;
        ended = why;
    }

    /** Resting after a try given up: the search as it was before, its floor with it. */
    boolean resting(long now) {
        return stage == Stage.NONE && now < restUntil;
    }

    long ticks(long now) {
        return now - began;
    }

    /** How the last try ended, once. */
    String ended() {
        String told = ended;
        ended = null;
        return told;
    }

    void forget() {
        stage = Stage.NONE;
        restUntil = Long.MIN_VALUE;
        ended = null;
    }

    private void to(Stage next, long now) {
        stage = next;
        nearest = Double.MAX_VALUE;
        nearerAt = now;
    }

    private Stage end(String why, long now, boolean rest) {
        stage = Stage.NONE;
        ended = why;
        if (rest) restUntil = now + REST;
        return stage;
    }
}
