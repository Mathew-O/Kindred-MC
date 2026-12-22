package dev.kindred.core.survival;

/**
 * In plain terms: when a player at work below ground goes up for food: while it still has a meal, not too often, and not
 * where it has just looked and found no game.
 *
 * Technical: F-25c4ej, slice D ({@code docs/evidence/F-25c4ej.md}). At {@link #BAG} food points or less in the bag and food
 * {@link #FOOD} or less, or with its last meal still in the bag, whatever its health (a raw beef is eaten as soon as food is
 * down to 18, so the two hardly ever hold together); one climb begun in any {@link #EVERY} ticks, given up after {@link #CLIMB}
 * ticks of climbing; none within {@link #NEAR} blocks of where a look found nothing in the last {@link #EVERY}. Pure.
 */
public final class MealClimb {
    public static final int BAG = 4, FOOD = 18, EVERY = 24000, CLIMB = 12000, NEAR = 160;
    /** Longer than this between two steps is not climbing: a night, a fight. */
    static final int GAP = 200;

    public enum Verdict { STAY, NO_GAME_NEAR, GO }

    private long began = Long.MIN_VALUE / 2, last, barrenTick = Long.MIN_VALUE / 2;
    private int climbed, barrenX, barrenZ;

    /** A look for game ended at {@code (x, z)} with none found. */
    public void barren(int x, int z, long tick) {
        barrenX = x;
        barrenZ = z;
        barrenTick = tick;
    }

    /** Game seen: what it looked at in vain is forgotten. */
    public void game() { barrenTick = Long.MIN_VALUE / 2; }

    public Verdict verdict(int points, int food, int x, int z, long tick) {
        if (points > BAG || points == 0 && food > FOOD || tick - began < EVERY) return Verdict.STAY;
        return tick - barrenTick < EVERY && Math.hypot(x - barrenX, z - barrenZ) <= NEAR ? Verdict.NO_GAME_NEAR : Verdict.GO;
    }

    public void begin(long tick) {
        began = tick;
        last = tick;
        climbed = 0;
    }

    /** A step of the climb given at {@code tick}: whether it has time for it still. */
    public boolean climbing(long tick) {
        if (tick - last <= GAP) climbed += (int) (tick - last);
        last = tick;
        return climbed <= CLIMB;
    }
}
