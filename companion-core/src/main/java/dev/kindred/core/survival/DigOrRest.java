package dev.kindred.core.survival;

/**
 * In plain terms: a hurt player halfway through digging itself a night shelter, still in the open, finishes the hole before
 * it sits down to recover. If it has food it eats as always, and if the hole can't be finished it rests at once.
 *
 * Technical: F-25c6k13. Only the wait for health to come back by itself is dropped, only while a step farther in has been
 * given in the last {@value #STEP_LASTS} ticks and not ended or given up since, and only with a way in still open. A step not
 * asked for again in that time (something else came first) counts as given up, so a player is never left doing neither.
 */
public final class DigOrRest {
    /** No step farther in under way: none begun, or the last one done, refused or given up. */
    public static final long NO_STEP = -1;
    /** A block of stone by hand is 150 ticks, and the step is given again meanwhile. */
    public static final long STEP_LASTS = 200;

    private DigOrRest() { }

    /** Whether the rest waits for the step: {@code stepGivenAt} the tick it was last given, or {@link #NO_STEP}. */
    public static boolean digsFirst(int edibleFood, boolean wayInOpen, long stepGivenAt, long now) {
        return edibleFood == 0 && wayInOpen && stepGivenAt != NO_STEP && now - stepGivenAt <= STEP_LASTS;
    }
}
