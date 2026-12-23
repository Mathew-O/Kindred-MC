package dev.kindred.core.route;

/**
 * In plain terms: a player that climbs because it found no way on keeps climbing for a few blocks before it looks again. It does not go
 * up one step, walk back down it, and climb it again. Led back to the same bottom all the same, it climbs twice as far the next time.
 *
 * Technical: F-35c3. Over a portal it could neither walk nor make a way to, a player was given one step up at a time, and the way asked
 * for from the top of each led back down it: 352 steps undone in one pit over 707's portal, and the same in six of e40c13's ten worlds and
 * five of e40c14's. Here a climb begun for want of a way is kept until it stands {@link #UP} blocks over where it began, or the climb is
 * refused, or {@link #TIME} ticks pass without its getting higher. Back at the bottom it began from, within {@link #SAME} across, it is
 * begun again there at once for twice as far, to {@link #MOST} blocks; back there from that too, it is {@link #spent}, and the bottom is
 * left to what the goal does next. What else is due, a fight, food, air, is asked before it, as ever.
 */
public final class KeptClimb {
    /** Blocks up at which it looks for its way again, the first time; and the most. */
    public static final int UP = 3, MOST = 24;
    /** Ticks without getting higher before it is let go: a step dug by hand is three blocks of stone, some 450. */
    public static final int TIME = 600;
    /** Across from where the last one began, still the same bottom. */
    public static final int SAME = 4;

    private boolean held, up, spent;
    private Cell bottom;
    private int far, highest;
    private long since;

    /** A step of it was given at {@code feet} for want of any way: begun there, if none is kept. */
    public void step(Cell feet, long now) {
        if (held || spent && atBottom(feet)) return;
        if (!atBottom(feet)) {
            far = UP;
            spent = false;
        }
        bottom = feet;
        begin(feet, now);
    }

    private void begin(Cell feet, long now) {
        held = true;
        up = false;
        highest = feet.y();
        since = now;
    }

    private boolean atBottom(Cell feet) {
        return bottom != null && feet.y() <= bottom.y() && Math.abs(feet.x() - bottom.x()) <= SAME && Math.abs(feet.z() - bottom.z()) <= SAME;
    }

    /** Whether it is still to be kept to, at {@code feet}, standing or not. Back at the bottom of the last one, it is begun again. */
    public boolean holds(Cell feet, boolean standing, long now) {
        if (!held) {
            if (spent || !atBottom(feet)) return false; // Standing or not: it is mostly asked as it comes down, and once up a step again it is not at the bottom.
            if (far >= MOST) {
                spent = true;
                return false;
            }
            far = Math.min(MOST, 2 * far);
            begin(feet, now);
            return true;
        }
        if (standing && feet.y() > highest) {
            highest = feet.y();
            since = now;
        }
        up = standing && feet.y() >= bottom.y() + far;
        if (up || now - since >= TIME) held = false;
        return held;
    }

    /** Whether it has just got up there: true once. */
    public boolean gotUp() {
        boolean was = up;
        up = false;
        return was;
    }

    /** How far up the one kept, or the last, goes. */
    public int far() { return far; }

    /** Whether it came back to the same bottom from the farthest it climbs. */
    public boolean spent() { return spent; }

    /** No step up to be had: this one is over, its bottom kept. */
    public void refused() { held = up = false; }

    /** Another portal, a death: forgotten. */
    public void reset() {
        held = up = spent = false;
        bottom = null;
        far = 0;
    }
}
