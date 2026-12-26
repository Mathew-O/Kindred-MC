package dev.kindred.core.tactics;

/**
 * Its own way out making headway (F-25c4dh12): when it last climbed, cleared a block of its way up, or put up cover, by its
 * own doing only: its feet rising on the ground it stands on, a clear of its climb completed, a cover or hole-up block
 * placed. Nothing read from ground it has not seen. Pure and deterministic.
 */
public final class Headway {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /**
     * How recent its last headway must be for its way out to count as under way, in ticks: from the data (F-25c4dh12's
     * criteria commit), between its climb in CoverClimb (4 and 19 ticks measured, the rest within a wall-second) and the
     * cornered (Sealed never; e40c11's sealed shelter some 2,860 to 7,200).
     */
    public static final long WINDOW = 60;

    /**
     * How recent its last headway may be while the way out is still tried, a step of it begun or cut off within {@link #WINDOW}: a fight
     * given and broken off by turns keeps a climb from getting on for longer than that. Covered was held to its fight 91 and 231
     * ticks after its climb's last block, the climb tried between every two fights, and was killed (2 of 5 such plays; none of 9
     * without the hold). Well short of the sealed shelter's 2,860.
     */
    public static final long TRIED_FOR = 600;

    private long at = NEVER, triedAt = NEVER;
    private String what = "none";
    private int groundY = Integer.MIN_VALUE;

    /** A step of its way out completed at {@code tick}. */
    public void made(long tick, String what) {
        this.at = tick;
        this.what = what;
    }

    /** A step of its way out was cut off or did not go at {@code tick}: tried, no headway. */
    public void tried(long tick) {
        triedAt = tick;
    }

    /** Its feet on the ground at {@code feetY} at {@code tick}: higher than the last ground it stood on is headway. */
    public void onGround(long tick, int feetY) {
        if (groundY != Integer.MIN_VALUE && feetY > groundY) made(tick, "its feet rose to " + feetY);
        groundY = feetY;
    }

    /** Ticks since its way out last made headway at {@code now}; {@link Long#MAX_VALUE} if it never has. */
    public long age(long now) {
        return at == NEVER ? Long.MAX_VALUE : now - at;
    }

    /**
     * Whether its way out is under way at {@code now}, and then no hold at a refusal: headway within {@link #WINDOW} ticks, or within
     * {@link #TRIED_FOR} with a step of it tried within {@link #WINDOW}.
     */
    public boolean underWay(long now) {
        return age(now) <= WINDOW || age(now) <= TRIED_FOR && triedAt != NEVER && now - triedAt <= WINDOW;
    }

    /** What the last headway was. */
    public String what() {
        return what;
    }
}
