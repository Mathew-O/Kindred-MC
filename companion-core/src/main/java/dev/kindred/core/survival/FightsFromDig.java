package dev.kindred.core.survival;

/**
 * In plain terms: below ground, with its own narrow dig at its back, a player lets a mob on foot come to it and strikes it at the
 * mouth, and doesn't follow it out into the open cave, where the others are.
 *
 * Technical: F-25c6k35. Of the fights begun at 14 health or more below ground in twenty games (e40c14, main-t72c), 8 of 335 ended
 * in the player's death where it had followed the first mob three blocks or less, 16 of 121 where it had followed further. Pure:
 * no Minecraft types, no state.
 */
public final class FightsFromDig {
    /** How far from its dig's cell it steps in such a fight. */
    public static final double KEPT = 2;
    /** Steps of its own way it goes back to its dig, at most. */
    public static final int BACK = 5;
    /** A mob nearer than this is fought where the player stands, not walked away from. */
    public static final double ON_IT = 2.5;
    /** Ticks it waits for a mob out of reach before it lets it be and goes on with its work. */
    public static final int WAITS = 200;
    /** With a shield, this many after it are more than it fights from the open. */
    public static final int MANY = 3;

    /** Whether a step toward its foe is withheld: it would take the player further from its dig than {@link #KEPT}, or down a drop. */
    public static boolean keeps(double offNow, double offNext, boolean drop) {
        return drop || offNext > KEPT && offNext > offNow;
    }

    /** Whether it goes back into its dig before it fights: out of it, near enough by its own way, and nothing on it or in between. */
    public static boolean goesBack(int steps, double off, double foe, boolean mobNearer) {
        return steps > 0 && steps <= BACK && off > KEPT && foe > ON_IT && !mobNearer;
    }

    /** So many mobs on foot in reach at once are more than it trades blows with at the mouth: in its dig's own cell one gets at it at a time. */
    public static final int CROWD = 2;
    /** Out of the dig's own cell, from this far off its middle. */
    public static final double OUT = 0.6;

    /**
     * Whether it steps back into its dig's own cell before it strikes on: {@code reach} mobs on foot in reach of it, {@code off} blocks from
     * that cell, none of them nearer to it than the player is, and a blow landed since it last did: it isn't to turn in and out.
     */
    public static boolean stepsIn(int reach, double off, boolean mobNearer, boolean struckSince) {
        return reach >= CROWD && off > OUT && off <= KEPT && !mobNearer && struckSince;
    }

    /** Ticks one way back into its dig may take, and ticks from its start before another. */
    public static final int BACK_IN_TAKES = 200, BACK_IN_ONCE = 1200;

    /**
     * Whether it goes back into its dig before it shuts itself in: {@code since} ticks after it last began to, {@code same} the cell it was
     * going to then and it isn't {@code there} yet; or long enough after that one. Else it shuts itself in where it stands. With mobs beside
     * its dig behind the rock, which count as in reach there, its work went on; some cells further they didn't, it went back in, and so to and fro.
     */
    public static boolean goesBackIn(long since, boolean same, boolean there) {
        return since > BACK_IN_ONCE || same && !there && since <= BACK_IN_TAKES;
    }

    /** Whether it looks about for another mob again, a second after its last look or later, on whatever tick it is asked. */
    public static boolean looksAgain(long lastLook, long now) { return now - lastLook >= 20; }

    private FightsFromDig() {}
}
