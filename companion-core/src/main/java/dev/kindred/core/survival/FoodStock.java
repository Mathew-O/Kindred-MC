package dev.kindred.core.survival;

/**
 * In plain terms: how much food a player takes while animals are at hand, and when it stops and gets on with its work.
 *
 * Technical: F-25c4ej, slice A ({@code docs/evidence/F-25c4ej.md}). Food is counted in points, as each item gives them raw or
 * cooked. {@link #FULL} is a half-hour trip below and one heal; {@link #LOW} is half of it, where a player stops while a
 * teammate in sight has less than that, and from which it leaves the last two of a kind. One stop lasts at most
 * {@link #STOP_TICKS}; after one that ran out it takes none for {@link #REST_TICKS}. Before its first iron pickaxe all its
 * stops together last at most {@link #EARLY_TICKS}. Pure: ticks and counts in, a verdict out.
 */
public final class FoodStock {
    public static final int FULL = 24, LOW = 12, PAIR = 2;
    public static final int STOP_TICKS = 1800, REST_TICKS = 6000, EARLY_TICKS = 2400;
    /**
     * The looks for game out of sight (slice B): all before the first iron pickaxe within {@link #EARLY_TICKS} with the stops;
     * the first with it at most {@link #FIRST_LOOK_TICKS}; after that at most {@link #LOOK_TICKS} in any {@link #LOOK_EVERY}.
     */
    public static final int FIRST_LOOK_TICKS = 6000, LOOK_TICKS = 2400, LOOK_EVERY = 24000;
    /** How far one look goes on along one heading, how many headings, and how far out it must have gone to count as one. */
    public static final int LOOK_REACH = 160, LOOK_HEADINGS = 2, LOOK_LEAST = 28;
    /** No stocking for this long, and the next is a new stop. */
    static final int GAP = 200;

    public enum Verdict { ON, FULL, TEAMMATE_SHORT, RESTING, STOP_OVER, EARLY_OVER }

    private long began, last = Long.MIN_VALUE / 2, restUntil = Long.MIN_VALUE / 2;
    private int early;
    private long lookBegan, lookLast = Long.MIN_VALUE / 2;
    private int looked, lookCap;

    /** The points it stocks to: all of it, or {@link #LOW} with a teammate in sight who has less than that. */
    public static int target(boolean mateShort) { return mateShort ? LOW : FULL; }

    /** Whether an animal of a kind with {@code inSight} of them about is left alone: the last two, once it has enough for itself. */
    public static boolean spared(int points, int inSight) { return points >= LOW && inSight <= PAIR; }

    /** Whether it may stock now. Changes nothing; {@link #took} counts the time once it does. */
    public Verdict verdict(long tick, int points, boolean mateShort, boolean ironPickaxe) {
        if (points >= FULL) return Verdict.FULL;
        if (points >= target(mateShort)) return Verdict.TEAMMATE_SHORT;
        if (tick < restUntil) return Verdict.RESTING;
        if (!ironPickaxe && early >= EARLY_TICKS) return Verdict.EARLY_OVER;
        if (tick - last <= GAP && tick - began >= STOP_TICKS) return Verdict.STOP_OVER;
        return Verdict.ON;
    }

    /** A step of stocking given at {@code tick}. */
    public void took(long tick, boolean ironPickaxe) {
        if (tick - last > GAP) began = tick;
        else if (!ironPickaxe) early += (int) (tick - last);
        last = tick;
    }

    /** Whether it may look for game out of sight now, by time alone. Changes nothing. */
    public boolean mayLook(long tick, boolean ironPickaxe) {
        if (!ironPickaxe) return early < EARLY_TICKS;
        return lookCap == 0 || tick - lookBegan >= LOOK_EVERY || looked < lookCap;
    }

    /** A step of a look given at {@code tick}. */
    public void looked(long tick, boolean ironPickaxe) {
        int took = tick - lookLast <= GAP ? (int) (tick - lookLast) : 0;
        lookLast = tick;
        if (!ironPickaxe) {
            early += took;
            return;
        }
        if (lookCap == 0 || tick - lookBegan >= LOOK_EVERY) {
            lookCap = lookCap == 0 ? FIRST_LOOK_TICKS : LOOK_TICKS;
            lookBegan = tick;
            looked = 0;
        } else {
            looked += took;
        }
    }

    /** A stop that ran out of time: none again for {@link #REST_TICKS}. */
    public void rest(long tick) { restUntil = tick + REST_TICKS; }
}
