package dev.kindred.core.route;

import java.util.Objects;

/**
 * Walks out of the water refused from about one place (F-25c4eo). After {@link #MOST} with no ground gained, no more are
 * asked for from there for {@link #HOLD_TICKS} ticks, whichever dry ground they were to: it tries another way out. The
 * count goes when it stands dry, and starts again from another place. In e40c13 four stays of 22 to 228 minutes were one
 * such walk refused over and over, each time to the next dry cell in turn.
 */
public final class WalksOut {
    /** Refusals from one place before it stops asking. */
    public static final int MOST = 3;
    /** How far it may bob or drift and still be at that place: blocks along, and blocks up or down. */
    static final int ALONG = 1, UP_DOWN = 2;
    /** How long it asks for no walk from there before it looks again, in ticks. */
    public static final int HOLD_TICKS = 1200;
    /** The same with no walk there to ask for: how long before it looks whether there is one now. */
    public static final int NONE_LEFT_TICKS = 200;

    private Cell from;
    private int refused;
    private long heldFrom = Long.MIN_VALUE;

    /** A walk out of the water was refused with it at {@code feet}. Whether that is the one that begins the hold. */
    public boolean refused(Cell feet, long now) {
        Objects.requireNonNull(feet, "feet");
        if (from == null || !near(feet)) {
            from = feet;
            refused = 0;
            heldFrom = Long.MIN_VALUE;
        }
        if (++refused != MOST) return false;
        heldFrom = now;
        return true;
    }

    /**
     * No walk is left to ask for at {@code feet}: held at once, for {@link #NONE_LEFT_TICKS}, if one was refused from there
     * since it last stood dry. Whether it is.
     */
    public boolean noneLeft(Cell feet, long now) {
        if (from == null || !near(feet)) return false;
        refused = Math.max(refused, MOST);
        heldFrom = now - HOLD_TICKS + NONE_LEFT_TICKS;
        return true;
    }

    /** Whether no walk out is to be asked for at {@code feet} now. Once the hold is over, it counts from none again, the place kept. */
    public boolean held(Cell feet, long now) {
        if (heldFrom == Long.MIN_VALUE || !near(feet)) return false;
        if (now - heldFrom >= 0 && now - heldFrom < HOLD_TICKS) return true;
        refused = 0;
        heldFrom = Long.MIN_VALUE;
        return false;
    }

    /** It stands on dry ground, or died: nothing counted. */
    public void forget() {
        from = null;
        refused = 0;
        heldFrom = Long.MIN_VALUE;
    }

    private boolean near(Cell feet) {
        return Math.abs(feet.x() - from.x()) <= ALONG && Math.abs(feet.z() - from.z()) <= ALONG && Math.abs(feet.y() - from.y()) <= UP_DOWN;
    }
}
