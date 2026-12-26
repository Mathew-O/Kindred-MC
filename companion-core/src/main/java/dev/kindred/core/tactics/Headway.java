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

    private long at = NEVER;
    private String what = "none";
    private int groundY = Integer.MIN_VALUE;

    /** A step of its way out completed at {@code tick}. */
    public void made(long tick, String what) {
        this.at = tick;
        this.what = what;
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

    /** Whether its way out made headway within {@link #WINDOW} ticks of {@code now}: then no hold at a refusal. */
    public boolean underWay(long now) {
        return age(now) <= WINDOW;
    }

    /** What the last headway was. */
    public String what() {
        return what;
    }
}
