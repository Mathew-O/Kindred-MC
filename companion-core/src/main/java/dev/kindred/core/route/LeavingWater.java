package dev.kindred.core.route;

import java.util.Objects;

/**
 * Getting out of the water, kept to between bobs (F-25c4ep): afloat, a body's feet go from the water's top cell to the air over
 * it and back, and each time they were in the air another step had its turn. Begun when a way out is given, it is kept to
 * until it is {@link #done}, or until it has got no nearer to a way out for {@link #NO_NEARER} ticks: then it is let go for
 * {@link #LET_GO} ticks, so that it is no way of its own to stand still.
 */
public final class LeavingWater {
    /** Ticks without getting a block nearer to a way out than it has been, after which it is let go. */
    public static final int NO_NEARER = 300;
    /** Ticks it is let go for, before a way out given is kept to again. */
    public static final int LET_GO = 300;

    private boolean begun;
    private int nearest;
    private long nearestAt, letGoAt = Long.MIN_VALUE;

    /** A way out to {@code to} is given with it at {@code feet}. */
    public void given(Cell feet, Cell to, long now) {
        Objects.requireNonNull(feet, "feet");
        Objects.requireNonNull(to, "to");
        if (letGoAt != Long.MIN_VALUE) {
            if (now - letGoAt >= 0 && now - letGoAt < LET_GO) return;
            letGoAt = Long.MIN_VALUE;
        }
        int left = Math.abs(to.x() - feet.x()) + Math.abs(to.y() - feet.y()) + Math.abs(to.z() - feet.z());
        if (!begun || left < nearest) {
            begun = true;
            nearest = left;
            nearestAt = now;
        }
    }

    /** Whether it is still getting out, and a bob is no end of it. */
    public boolean kept(long now) {
        if (!begun) return false;
        if (now - nearestAt >= 0 && now - nearestAt < NO_NEARER) return true;
        begun = false;
        letGoAt = now;
        return false;
    }

    /** Whether a way out is being kept to, as last asked. */
    public boolean begun() { return begun; }

    /** It stands on ground, died, or is in another dimension. */
    public void done() {
        begun = false;
        letGoAt = Long.MIN_VALUE;
    }
}
