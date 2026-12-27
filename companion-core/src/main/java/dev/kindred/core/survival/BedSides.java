package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import java.util.HashSet;
import java.util.Set;

/**
 * In plain terms: a player that can't make room for its bed on one side of its hole tries another side, and doesn't ask all night for the same one.
 *
 * Technical: F-25c4gw. A side is known by the cell of the bed's foot. It is set aside for the night when a cell of it is found to be no room,
 * or when the breaks for it were refused for {@value #REFUSED} ticks running, whatever for: a passing thing, sand coming down or a step not
 * finished, costs it no side. A break that went, or {@value #APART} ticks with none asked, begin that again. {@link #morning} forgets them all.
 */
public final class BedSides {
    public static final int REFUSED = 60, APART = 20;

    private final Set<Cell> aside = new HashSet<>();
    private Cell asked;
    /** The first of the refusals running for {@link #asked}, and the last. */
    private long since, last;

    /** Whether the side with its bed's foot at {@code foot} is set aside tonight. */
    public boolean aside(Cell foot) { return aside.contains(foot); }

    /** That side is no room tonight. */
    public void setAside(Cell foot) {
        aside.add(foot);
        asked = null;
    }

    /** A break for that side ended at {@code tick}, or was refused; whether that sets the side aside. */
    public boolean ended(Cell foot, boolean completed, long tick) {
        if (completed) {
            asked = null;
            return false;
        }
        if (!foot.equals(asked) || tick - last > APART) since = tick;
        asked = foot;
        last = tick;
        if (tick - since < REFUSED) return false;
        setAside(foot);
        return true;
    }

    /** How many are set aside tonight. */
    public int count() { return aside.size(); }

    /** The night is over. */
    public void morning() {
        aside.clear();
        asked = null;
    }
}
