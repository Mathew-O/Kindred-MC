package dev.kindred.core.survival;

import java.util.List;

/**
 * F-25c6k2: the picks a dig down to the portal wears out, counted before it begins. On F-25c6k's sealed scene with the
 * crossing kit's two stone picks, the staircase broke exactly 131 blocks (a stone pick's uses) by Y 3 of the portal's 0;
 * one pick worn out, the crossing's gate (two picks) sent the goal back to its Prepare stage and it climbed back up the
 * staircase for a spare. Counted first, the spare is made on the surface and the descent keeps two picks to its end.
 */
public final class DescentPicks {
    /** Blocks the staircase breaks for each block down: its feet, its head and the step ahead (2.98 on F-25c6k's scene). */
    public static final int BREAKS_PER_BLOCK = 3;
    /** And a few more at its foot, for the way into the portal. */
    public static final int BREAKS_AT_FOOT = 3;

    private DescentPicks() { }

    /** The blocks a staircase {@code below} down breaks, its foot's few included; nothing for none below. */
    public static int breaks(int below) {
        return below <= 0 ? 0 : BREAKS_PER_BLOCK * below + BREAKS_AT_FOOT;
    }

    /**
     * How many of the picks with {@code usesLeft} uses each wear out over {@code breaks} blocks, at most: used up from the
     * one with fewest uses, so as many as could wear out are counted.
     */
    public static int wornOut(List<Integer> usesLeft, int breaks) {
        int worn = 0, left = breaks;
        for (int uses : usesLeft.stream().sorted().toList()) {
            if (left <= 0) break;
            if (uses <= left) worn++;
            left -= uses;
        }
        return worn;
    }

    /** The picks the trip can count on: those carried less the ones the descent ahead wears out. */
    public static int counted(int pickaxes, List<Integer> usesLeft, int below) {
        return Math.max(0, pickaxes - wornOut(usesLeft, breaks(below)));
    }
}
