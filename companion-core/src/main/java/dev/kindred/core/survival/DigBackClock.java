package dev.kindred.core.survival;

/**
 * In plain terms: how long a player's dig back to the portal frame it is building may gain nothing before the frame is given up. Time in which it had no
 * chance to dig, a night sat out in its pocket, a fight, a walk for lava, is not held against the dig.
 *
 * Technical: F-25c4hz, the clock of F-25c4dm1's dig back up and F-25c4bx2's dig along. {@link #LIMIT} ticks with no gain are a failure, and so is an answer with no
 * cell to dig, once in {@link #LIMIT}; {@link #FAILURES} give the site up. A tick counts only where the dig was asked at most {@link #GAP} ticks before and the player
 * was not held off it. A dig that is offered and set aside or refused counts, so that a player can't stand under its frame for good. Farther than
 * {@link #NEAR} under the frame the clock is as it was before: every tick since the last gain. {@link #NEAR} is set, not measured. Pure: ticks in, a verdict out.
 */
public final class DigBackClock {
    public static final int LIMIT = 600, GAP = 20, NEAR = 16, FAILURES = 2;

    private int failures;
    private long since, askedAt, spent, emptyAt = Long.MIN_VALUE / 2;
    private boolean spared, sparedSaid;

    /** A site's dig begun: nothing held against it yet. */
    public void begin(long tick) {
        failures = 0;
        emptyAt = Long.MIN_VALUE / 2;
        spared = sparedSaid = false;
        askedAt = tick;
        gained(tick);
    }

    /** It has got higher, or nearer. */
    public void gained(long tick) {
        since = askedAt = tick;
        spent = 0;
    }

    /**
     * Asked at {@code tick} with nothing gained. {@code held}: what the player was given since the last ask kept it from its dig; {@code under}: how far over
     * its feet the frame's floor is. True if that is a failure.
     */
    public boolean asked(long tick, boolean held, int under) {
        long gap = tick - askedAt;
        askedAt = tick;
        if (gap <= GAP && !held) spent += gap;
        boolean before = tick - since > LIMIT;
        if (under > NEAR ? !before : spent <= LIMIT) {
            if (before) {
                spared = true;
                since = tick;
            }
            return false;
        }
        failures++;
        since = tick;
        spent = 0;
        return true;
    }

    /** Whether a failure the clock counted before F-25c4hz has just not been one: true once a site. */
    public boolean spared() {
        if (!spared || sparedSaid) return false;
        sparedSaid = true;
        return true;
    }

    /** No cell to dig from here at {@code tick}: a failure, once in {@link #LIMIT}. True if the site is to be given up. */
    public boolean empty(long tick) {
        if (open() && tick - emptyAt <= LIMIT) return false;
        emptyAt = tick;
        failures++;
        return !open();
    }

    /** Whether it may still dig. */
    public boolean open() { return failures < FAILURES; }

    public int failures() { return failures; }
}
