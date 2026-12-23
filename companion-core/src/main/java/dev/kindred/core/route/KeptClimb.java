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
    /** Ticks after a climb's end for which its bottom is not jumped down to again: then it may be the only way off a ledge. */
    public static final int NO_JUMP = 1_200;
    /** Across from where the last one began, still the same bottom. */
    public static final int SAME = 4;

    /** How one ends. */
    public enum End {
        UP("up there"), OPEN("out in the open, nothing left to climb"), REFUSED("no step up to be had"), NO_HIGHER("no higher in " + TIME + " ticks"),
        SPENT("back at its bottom from the farthest it climbs: left alone"), FORGOTTEN("another portal, or a death");

        private final String said;
        End(String said) { this.said = said; }
        @Override public String toString() { return said; }
    }

    private boolean held, up, spent;
    /** One begun, and one ended, not yet told. */
    private boolean began;
    private End ended;
    private Cell bottom;
    private int far, highest;
    private long since, last, endedAt;
    /** A jump refused since the last climb ended has been told. */
    private boolean jumpTold;

    /** A step of it was given at {@code feet} for want of any way: begun there, if none is kept. */
    public void step(Cell feet, long now) {
        last = now;
        if (held || spent && atBottom(feet)) return;
        if (!atBottom(feet)) {
            far = UP;
            spent = false;
        }
        bottom = feet;
        begin(feet, now);
    }

    private void begin(Cell feet, long now) {
        held = began = true;
        up = false;
        highest = feet.y();
        since = now;
    }

    private boolean atBottom(Cell feet) {
        return bottom != null && feet.y() <= bottom.y() && Math.abs(feet.x() - bottom.x()) <= SAME && Math.abs(feet.z() - bottom.z()) <= SAME;
    }

    /** Whether it is still to be kept to, at {@code feet}, standing or not. Back at the bottom of the last one, it is begun again. */
    public boolean holds(Cell feet, boolean standing, long now) {
        last = now;
        if (!held) {
            if (spent || !atBottom(feet)) return false; // Standing or not: it is mostly asked as it comes down, and once up a step again it is not at the bottom.
            if (far >= MOST) {
                spent = true;
                end(End.SPENT);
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
        if (up || now - since >= TIME) end(up ? End.UP : End.NO_HIGHER);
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
    public void refused() {
        if (!held) return;
        up = false;
        end(End.REFUSED);
    }

    /** Out in the open, where there is nothing over it to climb: that is up, however few blocks it was. Whether one was kept. */
    public boolean open() {
        if (!held) return false;
        up = true;
        end(End.OPEN);
        return true;
    }

    private void end(End how) {
        held = jumpTold = false;
        ended = how;
        endedAt = last;
    }

    /** Whether one is kept. */
    public boolean held() { return held; }

    /** Whether {@code cell} is the bottom it climbed out of less than {@link #NO_JUMP} ticks ago: not jumped down to yet. */
    public boolean from(Cell cell, long now) { return atBottom(cell) && (held || now - endedAt < NO_JUMP); }

    /** Whether a jump refused for that is still to be told: once a climb. */
    public boolean tellJump() {
        boolean was = !jumpTold;
        jumpTold = true;
        return was;
    }

    /** Whether one was begun since this was last asked. */
    public boolean tellBegun() {
        boolean was = began;
        began = false;
        return was;
    }

    /** How one ended since this was last asked, or null. */
    public End tellEnded() {
        End was = ended;
        ended = null;
        return was;
    }

    /** Another portal, a death: forgotten. */
    public void reset() {
        if (held) end(End.FORGOTTEN);
        held = up = spent = false;
        bottom = null;
        far = 0;
    }
}
