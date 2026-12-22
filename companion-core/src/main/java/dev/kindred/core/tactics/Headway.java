package dev.kindred.core.tactics;

/**
 * Its own way out making headway (F-25c4dh12): when it last climbed, cleared a block of its way up, or put up cover, by its
 * own doing only: its feet rising on the ground it stands on, a clear of its climb completed, a cover or hole-up block
 * placed. Nothing read from ground it has not seen. Pure and deterministic.
 */
public final class Headway {
    private static final long NEVER = Long.MIN_VALUE / 2;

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

    /** What the last headway was. */
    public String what() {
        return what;
    }
}
