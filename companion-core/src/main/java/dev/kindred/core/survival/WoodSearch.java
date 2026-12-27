package dev.kindred.core.survival;

/**
 * In plain terms: a player's trip for wood before a dig: how long it has been away for it, and when to leave off and dig with
 * the pickaxe it has. In a desert there is no wood to find.
 *
 * Technical: F-25c6k6, F-25c6k6a. The whole trip counts, from its start until the wood is had: the climb out, the walk, a fight,
 * a meal, another errand; only a night dug in is left out. Counted by passes of the search alone, 707's A1 was away 9,800 ticks on a
 * bound of 6,000. Given up, it stays so for that portal: it is not sent for wood again on the same dig. With no pickaxe held it is
 * never given up, and its clock has not begun: there is nothing to dig with.
 *
 * <p>It is judged by the levels it set out for till it is over. Asked by one way down for 60 levels and by another in the same pass for
 * 84, it was over by the one and begun afresh by the other, its time from nought each time and never up. For the same reason a trip over
 * with nothing gained leaves its time to the next.
 *
 * <p>A trip begun on a near miss, for a tree near, stays one (F-25c6k6a). Three levels up its own climb had turned the budget's
 * answer to "wood first", which has no limit on distance.
 */
public final class WoodSearch {
    /** Ticks of the trip after which it is given up. */
    public static final int AFTER = 6_000;
    /** Ticks a near miss's trip goes on with no tree near where it began: seen from afar, one is lost sight of on the way. */
    public static final int NONE_NEAR = 200;

    private boolean on, near, over, night;
    private int levels, setOutUses;
    private long last, spent, noneSince = -1;

    /** Sets out at tick {@code now} with {@code has} uses for a dig of {@code digLevels}, on a near miss or not; one under way goes on as it began. */
    public void begin(long now, int digLevels, int has, boolean nearMiss) {
        if (on || over) return;
        on = true;
        near = nearMiss;
        night = false;
        levels = digLevels;
        setOutUses = has;
        last = now;
        noneSince = -1;
    }

    /** The levels to judge it by: those it set out for while it is under way, else those {@code asked}. */
    public int levels(int asked) { return on ? levels : asked; }

    /** Every pass, whatever it is doing, at tick {@code now}: the time since the last counts unless it was {@code dugIn} for the night then. */
    public void pass(long now, boolean dugIn) {
        if (!on) return;
        if (!night) spent += Math.max(0, now - last);
        last = now;
        night = dugIn;
    }

    /** Whether its trip is over with no wood for it, a {@code pickaxe} held or not: it digs with what it has. */
    public boolean givenUp(boolean pickaxe) {
        if (over) return pickaxe;
        if (!pickaxe) spent = 0;
        if (!on || spent < AFTER) return false;
        over = true;
        on = false;
        return true;
    }

    /**
     * On a near miss's trip, at tick {@code now}: whether it is over, with no {@code tree} near where it began for {@link #NONE_NEAR}
     * ticks, or at once when its next step goes {@code beyond} what is near.
     */
    public boolean noneNear(long now, boolean tree, boolean beyond) {
        if (!on || !near || tree && !beyond) {
            noneSince = -1;
            return false;
        }
        if (noneSince < 0) noneSince = now;
        if (!beyond && now - noneSince < NONE_NEAR) return false;
        over = true;
        on = false;
        return true;
    }

    /** It has what its dig needs, {@code has} uses: the trip is done, and with more than it set out with a later one has its own time. */
    public void got(int has) {
        if (on && has > setOutUses) spent = 0;
        on = false;
    }

    /**
     * Whether the leg's own clock stands still for it, a {@code pickaxe} held: only while its time runs. Whoever asks whether it is given
     * up may not be asked for good, as below the portal's level, and then neither clock ran.
     */
    public boolean holdsTheLeg(boolean pickaxe) { return on && pickaxe && spent < AFTER; }

    public boolean on() { return on; }

    /** Whether the trip under way began on a near miss. */
    public boolean nearMiss() { return on && near; }

    public long spent() { return spent; }

    /** For another portal, or in another life. */
    public void reset() {
        on = false;
        over = false;
        spent = 0;
        noneSince = -1;
    }
}
