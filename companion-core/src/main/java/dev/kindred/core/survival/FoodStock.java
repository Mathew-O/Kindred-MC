package dev.kindred.core.survival;

/**
 * In plain terms: how much food a player takes while animals are at hand, and when it stops and gets on with its work.
 *
 * Technical: F-25c4ej, slice A ({@code docs/evidence/F-25c4ej.md}). Food is counted in points, as each item gives them raw or
 * cooked. {@link #FULL} is a half-hour trip below and one heal; {@link #LOW} is half of it, where a player stops while a
 * teammate in sight has less than that, and from which it leaves the last two of a kind. One stop lasts at most
 * {@link #STOP_TICKS}; after one that ran out it takes none for {@link #REST_TICKS}. Before its iron pickaxe all the stops of
 * one life together last at most {@link #EARLY_TICKS}, and its looks have as long, on a clock of their own; both begin afresh
 * with each life (slice E). They were one clock of two minutes for the whole game: in e40c14, 43 of 97 looks ended "its time
 * up" with no step taken, 39 of them after a death. Pure: ticks and counts in, a verdict out.
 */
public final class FoodStock {
    public static final int FULL = 24, LOW = 12, PAIR = 2;
    public static final int STOP_TICKS = 1800, REST_TICKS = 6000, EARLY_TICKS = 3600;
    /**
     * The looks for game out of sight (slice B): all of a life before its iron pickaxe within {@link #EARLY_TICKS} of their own;
     * the first with it at most {@link #FIRST_LOOK_TICKS}; after that at most {@link #LOOK_TICKS} in any {@link #LOOK_EVERY}.
     */
    public static final int FIRST_LOOK_TICKS = 6000, LOOK_TICKS = 2400, LOOK_EVERY = 24000;
    /** How far one look goes on along one heading, how many headings, and how far out it must have gone to count as one. */
    public static final int LOOK_REACH = 160, LOOK_HEADINGS = 2, LOOK_LEAST = 28;
    /** No stocking for this long, and the next is a new stop. */
    static final int GAP = 200;

    public enum Verdict { ON, FULL, TEAMMATE_SHORT, RESTING, STOP_OVER, EARLY_OVER }

    private long began, last = Long.MIN_VALUE / 2, restUntil = Long.MIN_VALUE / 2;
    private int early, earlyLooked;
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

    /** A step of stocking given at {@code tick}, {@code points} in the bag: with {@link #LOW} of them it spends none of the life's clock. */
    public void took(long tick, boolean ironPickaxe, int points) {
        if (tick - last > GAP) began = tick;
        else if (!ironPickaxe && points < LOW) early += (int) (tick - last);
        last = tick;
    }

    /** Whether it may look for game out of sight now, by time alone. Changes nothing. */
    public boolean mayLook(long tick, boolean ironPickaxe) {
        if (!ironPickaxe) return earlyLooked < EARLY_TICKS;
        return lookCap == 0 || tick - lookBegan >= LOOK_EVERY || looked < lookCap;
    }

    /** A step of a look given at {@code tick}. */
    public void looked(long tick, boolean ironPickaxe) {
        int took = tick - lookLast <= GAP ? (int) (tick - lookLast) : 0;
        lookLast = tick;
        if (!ironPickaxe) {
            earlyLooked += took;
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

    /** A new life (slice E): its stops and its looks have all their time again. */
    public void newLife() {
        early = earlyLooked = looked = lookCap = 0;
        last = lookLast = restUntil = Long.MIN_VALUE / 2;
        lookAfresh();
    }

    /** How long a climb out for a look may take, five minutes: from deepslate with a stone pickaxe, and not a whole day. */
    public static final int CLIMB_TICKS = 6000;
    /** The end of the light a climb and its look are to be done in: nightfall, a little before hostile mobs come. */
    public static final int NIGHTFALL = 12_500;
    /** What a block of the climb is allowed of that light: so that from 60 down it wants all of {@link #CLIMB_TICKS}. */
    public static final int CLIMB_BLOCK = 40;

    /**
     * Whether there is day enough left to climb {@code depth} blocks out and look (slice E): a look's time and the climb's by
     * its depth as it has seen it, together {@link #CLIMB_TICKS} at most, and all of them where it does not know its depth. Come up at dusk, it would stand in the open in the dark, short of food.
     * {@code nightfall} is when the player counts it as night; the last of the night is the day to come.
     */
    public static boolean dayToClimb(long timeOfDay, java.util.OptionalInt depth, long nightfall) {
        long time = Math.floorMod(timeOfDay, 24_000L);
        if (time >= 22_000) time -= 24_000;
        return time + (depth.isEmpty() ? CLIMB_TICKS : Math.min(CLIMB_TICKS, EARLY_TICKS + (long) CLIMB_BLOCK * Math.max(0, depth.getAsInt()))) <= nightfall;
    }

    /** Whether a climb for its look is on: begun, and neither up nor given up. */
    public boolean climbing() { return climbBegan >= 0 && !climbed; }

    private long climbBegan = -1;
    private boolean climbed;

    /** Whether it may climb out of the ground for its look (slice E): once a look, so that it does not go up and down for one. */
    public boolean mayClimb(long tick) { return !climbed && (climbBegan < 0 || tick - climbBegan < CLIMB_TICKS); }

    /** A step of that climb given at {@code tick}. True as it begins. */
    public boolean climbs(long tick) {
        if (climbBegan >= 0) return false;
        climbBegan = tick;
        return true;
    }

    /**
     * How long that climb goes on with no step higher and no cell it had not been in, 15 seconds of its own turns. A stair's step dug in deepslate with a stone
     * pickaxe takes seven. Between two walls with no step up it walked to and fro for the whole of {@link #CLIMB_TICKS}.
     */
    public static final int CLIMB_STALL = 300;
    /** The climb's longest step. Asked again later than this, something else had the turn between (a fight, a meal, a night), and the while begins afresh. */
    public static final int CLIMB_STEP = 140;
    private long climbAsked = Long.MIN_VALUE / 2;
    private final java.util.Set<Long> climbCells = new java.util.HashSet<>();
    private int climbTop = Integer.MIN_VALUE;
    private long climbGained;

    /** At {@code cell}, {@code y} up, on that climb: whether it has got nowhere for {@link #CLIMB_STALL}. */
    public boolean climbStalls(long tick, long cell, int y) {
        if (!climbing()) return false;
        boolean anew = climbCells.add(cell), higher = y > climbTop;
        if (higher) climbTop = y;
        if (anew || higher || tick - climbAsked > CLIMB_STEP) climbGained = tick;
        climbAsked = tick;
        return tick - climbGained >= CLIMB_STALL;
    }

    /** Up on the ground, or with no way up: that look's climb is over. True if one was on. */
    public boolean climbOver() {
        boolean on = climbBegan >= 0 && !climbed;
        if (on) climbed = true;
        return on;
    }

    /** A new look to take: a climb for it is its own. */
    public void lookAfresh() {
        climbBegan = -1;
        climbed = false;
        climbCells.clear();
        climbTop = Integer.MIN_VALUE;
        climbAsked = Long.MIN_VALUE / 2;
    }

    /** A stop that ran out of time: none again for {@link #REST_TICKS}. */
    public void rest(long tick) { restUntil = tick + REST_TICKS; }
}
