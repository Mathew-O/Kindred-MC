package dev.kindred.core.wants;

/**
 * In plain terms: how strongly a player with no goal wants each of a few things, from how it is itself and how far the
 * way to each is, and whether it keeps to what it has begun. These are authored choices, not goals of its own.
 *
 * Technical: slice 2 of E-73 (docs/proposals/wants-first-slice.md). A score is 100 x need x reach, reach being
 * 1 / (1 + blocks / 32). There is no constant per kind. A want begun counts {@value #MARGIN} higher, so that another
 * takes over only when it scores at least that much more.
 */
public final class Wants {
    /** How much more another want must score to take over from the one begun. */
    public static final double MARGIN = 15;
    /** The distance taken for a way not known: to the edge of what it has seen, where it goes to look. */
    public static final double EDGE = 48;

    public enum Kind { FOOD, NIGHT, DEFENCE, PAST }

    private Wants() { }

    public static double reach(double blocks) { return 1 / (1 + Math.max(0, blocks) / 32); }

    public static double score(double need, double blocks) { return 100 * need * reach(blocks); }

    /** The score a want is ranked by: its own, and the margin on top where it is the one begun. */
    public static double ranked(Kind kind, double need, double blocks, Kind begun) {
        return score(need, blocks) + (kind == begun ? MARGIN : 0);
    }

    /** What lies past what it has seen: a tenth, rising to three tenths over a day in which nothing new was seen. */
    public static double past(long ticksSinceSomethingNew) {
        return 0.1 + 0.2 * Math.min(1, Math.max(0, ticksSinceSomethingNew) / 24000.0);
    }
}
