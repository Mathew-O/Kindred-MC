package dev.kindred.core.survival;

/**
 * In plain terms: the times a player in the Nether is low on health and can't heal, because it has nothing to eat and is too
 * hungry to heal by itself: when each began, what the player first did about it, and how it ended. For the log only.
 *
 * Technical: F-25c6i17c, read by no rule. A spell begins under {@link #LOW} health with food under {@link #HEALS} and nothing to
 * eat, in the Nether; it ends healed ({@link #HEALED} health), fed (something to eat, or food enough to heal), out of the Nether,
 * or dead. State of one player, asked once a tick; no Minecraft types.
 */
public final class LowSpell {
    public static final float LOW = 10, HEALED = 16;
    /** The food level from which vanilla heals a player by itself. */
    public static final int HEALS = 18;

    public enum Told { NOTHING, BEGUN, HEALED, FED, OUT, DEAD }

    private boolean on;
    private long since;
    private String first = "";

    /**
     * One tick.
     *
     * @param step what the plan does on this tick, in its own words; "" while it does nothing
     * @param busy whether that is a fight, a flight or a rest: not what it chose to do about it
     */
    public Told tick(long tick, boolean nether, float health, int foodLevel, int foodPoints, String step, boolean busy) {
        if (!on) {
            if (!nether || health <= 0 || health >= LOW || foodLevel >= HEALS || foodPoints > 0) return Told.NOTHING;
            on = true;
            since = tick;
            first = "";
            note(step, busy);
            return Told.BEGUN;
        }
        note(step, busy);
        Told end = health <= 0 ? Told.DEAD : !nether ? Told.OUT : foodPoints > 0 || foodLevel >= HEALS ? Told.FED : health >= HEALED ? Told.HEALED : Told.NOTHING;
        if (end != Told.NOTHING) on = false;
        return end;
    }

    /** The player died: {@link Told#DEAD} with a spell on, as its last tick may not have been asked. */
    public Told died() {
        if (!on) return Told.NOTHING;
        on = false;
        return Told.DEAD;
    }

    private void note(String step, boolean busy) {
        if (first.isEmpty() && !busy && !step.isEmpty()) first = step;
    }

    /** When the spell on, or the last one, began. */
    public long since() { return since; }

    /** The first thing it did in it that was no fight, flight or rest; "" with none yet. */
    public String first() { return first; }
}
