package dev.kindred.core.survival;

import dev.kindred.core.atlas.Atlas;

/**
 * In plain terms: how long a hungry player goes on fishing at one water. It stops when cast after cast brings nothing to eat, or
 * when a good while has passed there and it is no better fed: it must not starve with its rod out.
 *
 * <p>Technical: F-25c4ey3. Pure. Fed is its food bar and the food points it holds together, so a fish caught and one eaten both
 * count, and one caught and then eaten counts once. {@link #MISSES} casts running with no gain, or {@link #LONGEST} ticks since the
 * last, and it is over. By vanilla's own odds a cast brings a cod or a salmon some 72 times in 100: five casts running without
 * come in under one bout in a hundred, three in eight.
 */
public final class FishingBout {
    public static final int MISSES = 5, LONGEST = 2400;

    private final Atlas.Place at;
    private final long began;
    private final int foodAtStart;
    private int fed, misses, casts, gains;
    private long gainedAt;

    public FishingBout(Atlas.Place at, long tick, int food, int held) {
        this.at = at;
        this.began = tick;
        this.gainedAt = tick;
        this.foodAtStart = food;
        this.fed = food + held;
    }

    /** What it has now, bar and bag; a gain begins its count of casts afresh. */
    public void has(int food, int held, long tick) {
        if (food + held > fed) {
            misses = 0;
            gains++;
            gainedAt = tick;
        }
        fed = food + held;
    }

    /** A cast ended, with a bite or with none. */
    public void castEnded() {
        casts++;
        misses++;
    }

    /** Why it is over, or null. */
    public String over(long tick) {
        if (misses >= MISSES) return misses + " casts running with nothing to eat";
        return tick - gainedAt > LONGEST ? LONGEST + " ticks there no better fed" : null;
    }

    public Atlas.Place at() { return at; }

    /** For its line: how long, how many casts, how often it gained, and its food then and now. */
    public String told(long tick, int food) {
        return (tick - began) + " ticks, " + casts + " casts, " + gains + " that fed it, food " + foodAtStart + " to " + food;
    }
}
