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
    /** No stocking for this long, and the next is a new stop. */
    static final int GAP = 200;

    public enum Verdict { ON, FULL, TEAMMATE_SHORT, RESTING, STOP_OVER, EARLY_OVER }

    private long began, last = Long.MIN_VALUE / 2, restUntil = Long.MIN_VALUE / 2;
    private int early;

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

    /** A stop that ran out of time: none again for {@link #REST_TICKS}. */
    public void rest(long tick) { restUntil = tick + REST_TICKS; }
}
