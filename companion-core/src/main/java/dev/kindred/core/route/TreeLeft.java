package dev.kindred.core.route;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * In plain terms: tells when a player after wood turns away from a tree it has come to and cut nothing of, so that it is said once a tree.
 *
 * Technical: F-25c4hm1, for the log only. It goes by the labels of the steps given out: a turn is a step for logs or trees of another kind, or to another
 * place, than the last. The caller looks for logs only at a turn. At a tree: within {@value #NEAR} across of a log, that log at most {@value #BELOW} below
 * and {@value #ABOVE} above its feet. A walk to a tree that ended short of it, or was given up, counts within {@value #SHORT}.
 */
public final class TreeLeft {
    public static final int NEAR = 5, BELOW = 3, ABOVE = 8, SHORT = 32;
    /** Ticks between two lines of one player. */
    public static final int GAP = 1200;
    /** Ticks after a log cut there within which going off is no tree left uncut, and how far across from it. */
    public static final int CUT_WITHIN = 600, CUT_NEAR = 8;
    /** Ticks after the end of a walk to a tree within which the next step still tells of it. */
    public static final int WALK_ENDED = 40;
    private static final int TREES_KEPT = 256;
    private static final Pattern WOOD = Pattern.compile("\\b(?:logs|trees)\\b");
    private static final Pattern PLACE = Pattern.compile(" at (-?\\d+), (-?\\d+), (-?\\d+)");
    private static final String MINE = "Mine logs at ", CLEAR = "Clear the way to logs at ";

    private String last = "";
    private Cell aim, cut;
    private long walkEnded = Long.MIN_VALUE / 2, cutAt = Long.MIN_VALUE / 2, saidAt = Long.MIN_VALUE / 2;
    private final Set<Long> said = new HashSet<>();

    /** The step given at {@code tick}, null for none: whether it turns to something else for wood, and it is time to look what it leaves. */
    public boolean turns(String label, long tick) {
        if (label == null) return false;
        String kind = kind(label);
        if (kind.equals(last)) return false;
        last = kind;
        return WOOD.matcher(label).find() && !label.startsWith(MINE) && !label.startsWith(CLEAR) && tick - saidAt >= GAP;
    }

    /** After {@link #turns} was asked of the same step: the tree it walks to by this step, remembered for when it turns from it. */
    public void given(String label) {
        if (label == null || !label.startsWith("Walk ") || !WOOD.matcher(label).find()) return;
        Cell to = place(label);
        if (to != null && !to.equals(aim)) {
            aim = to;
            walkEnded = Long.MIN_VALUE / 2;
        }
    }

    /** A step over: a log cut, or a walk to a tree at its end. */
    public void ended(String label, boolean completed, long tick) {
        if (!completed || label == null) return;
        Cell at = place(label);
        if (at == null) return;
        if (label.startsWith(MINE)) {
            cut = at;
            cutAt = tick;
        } else if (at.equals(aim) && label.startsWith("Walk ")) walkEnded = tick;
    }

    /** The tree it was walking to, if that walk has just ended; null otherwise. */
    public Cell walkedTo(long tick) { return tick - walkEnded <= WALK_ENDED ? aim : null; }

    /** The tree it was last given a walk to; null for none. */
    public Cell aim() { return aim; }

    /** Whether it stands at {@code log}. */
    public static boolean at(Cell feet, Cell log) {
        int up = log.y() - feet.y();
        return across(feet, log) <= NEAR && up >= -BELOW && up <= ABOVE;
    }

    /** Whether the step it is given now goes to that same tree: then it is not left. */
    public static boolean goesTo(String label, Cell log) {
        Cell to = place(label);
        return to != null && across(to, log) <= NEAR;
    }

    /** Whether it cut a log there just before: that tree was used, whatever is left of it. */
    public boolean cutThere(Cell log, long tick) { return cut != null && tick - cutAt <= CUT_WITHIN && across(cut, log) <= CUT_NEAR; }

    /** Whether the tree of {@code log} is told for the first time; from then on it is not told again. */
    public boolean tell(Cell log, long tick) {
        if (said.size() >= TREES_KEPT) said.clear();
        if (!said.add(new Cell(log.x() >> 2, 0, log.z() >> 2).asLong())) return false;
        saidAt = tick;
        return true;
    }

    /** The larger of the two distances across. */
    public static int across(Cell a, Cell b) { return Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z())); }

    /** A label without what changes from step to step of one kind: a climb's cells, but not the tree a walk goes to. */
    static String kind(String label) {
        int colon = label.indexOf(": ");
        return colon < 0 ? label : label.substring(0, colon);
    }

    private static Cell place(String label) {
        Matcher m = PLACE.matcher(label);
        return m.find() ? new Cell(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))) : null;
    }
}
