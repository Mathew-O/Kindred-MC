package dev.kindred.core.route;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * In plain terms: where a player's digs down broke into water, and where to dig instead: well clear of every such place, farther
 * each time one more fails.
 *
 * Technical: F-25c6k24. A mark is the cell a dig was refused at for the liquid by it. It belongs to the ground, whichever portal
 * the dig was for, and is kept past a death, as what it has seen is; the last {@value #LIMIT}. Only its own digs set one:
 * nothing is read of where the water goes.
 */
public final class WaterMarks {
    /** Marks kept, the oldest let go. */
    public static final int LIMIT = 32;
    /** How clear of every mark the first, second and third farther start is, across. */
    private static final int[] CLEAR = {24, 40, 56};
    /** Farther starts tried for one portal. */
    public static final int STARTS = CLEAR.length;
    /** The staircase's column lies this far on from its start, away from the nearest mark, so that no step of its ring goes back toward it. */
    public static final int SHAFT_ON = 6;

    /** A farther start is no nearer than this to one that failed. */
    public static final int APART = 16;

    private record Mark(Object dimension, Cell at) { }

    private final ArrayDeque<Mark> marks = new ArrayDeque<>();

    /** A dig broke into water at {@code at}: whether that is a new mark. */
    public boolean note(Object dimension, Cell at) {
        Mark mark = new Mark(Objects.requireNonNull(dimension, "dimension"), Objects.requireNonNull(at, "at"));
        boolean fresh = !marks.remove(mark);
        marks.addLast(mark);
        if (marks.size() > LIMIT) marks.removeFirst();
        return fresh;
    }

    public int size() { return marks.size(); }

    /** The mark nearest {@code cell} across in {@code dimension}. */
    public Optional<Cell> nearest(Object dimension, Cell cell) {
        Cell best = null;
        for (Mark mark : marks) {
            if (mark.dimension().equals(dimension) && (best == null || across(mark.at(), cell) < across(best, cell))) best = mark.at();
        }
        return Optional.ofNullable(best);
    }

    /** How far {@code cell} is across from the nearest mark in {@code dimension}; without one, as far as can be. */
    public double clearOf(Object dimension, Cell cell) {
        return nearest(dimension, cell).map(at -> Math.sqrt(across(at, cell))).orElse(Double.MAX_VALUE);
    }

    /** With no farther start left: how far from every mark, up and down counted, and from each earlier such try, a dig may still be tried (F-25c6k25). */
    public static final int LAST_CLEAR = 4, LAST_APART = 8;

    /** At most so many such tries for one portal. */
    public static final int LAST_TRIES = 6;

    /**
     * With its farther starts used up, whether {@code feet} is a place to dig down from all the same (F-25c6k25): {@value #LAST_CLEAR} or more from every
     * mark, up and down counted, and {@value #LAST_APART} or more from every place {@code tried} so before, of which there
     * are at most {@value #LAST_TRIES}. A mark bars {@link #clear} across at any height;
     * under the water, or beside it, that barred ground with no water in it, and the player circled over its portal with no dig tried.
     */
    public boolean lastPlace(Object dimension, Cell feet, Collection<Cell> tried) {
        if (tried.size() >= LAST_TRIES) return false;
        for (Mark mark : marks) if (mark.dimension().equals(dimension) && feet.squaredDistance(mark.at()) < (long) LAST_CLEAR * LAST_CLEAR) return false;
        for (Cell at : tried) if (feet.squaredDistance(at) < (long) LAST_APART * LAST_APART) return false;
        return true;
    }

    /** How clear of every mark the start after {@code failed} farther ones is to be. */
    public static int clear(int failed) { return CLEAR[Math.clamp(failed, 0, CLEAR.length - 1)]; }

    /**
     * The dry ground to dig down from instead: of the cells {@code stood} in, the one nearest {@code portal}'s column that is
     * {@code clear} of every mark and {@code least} or more over the portal, on ground it {@code stoodDry} on, with no water seen
     * within {@link DryStart#BACK}, and {@value #APART} or more from every start {@code spent}. A cell over another it stood in is
     * one it jumped through, and is none.
     */
    public Optional<Cell> start(Object dimension, Collection<Cell> stood, Predicate<Cell> stoodDry, Predicate<Cell> water, Cell portal, int least,
            int clear, Collection<Cell> spent) {
        Set<Cell> cells = new HashSet<>(stood);
        Cell best = null;
        for (Cell cell : cells) {
            if (cell.y() - portal.y() < least || cells.contains(cell.down()) || !stoodDry.test(cell)) continue;
            if (best != null && !nearer(cell, best, portal)) continue;
            if (spent.stream().anyMatch(tried -> across(tried, cell) < (long) APART * APART)) continue;
            if (clearOf(dimension, cell) < clear || !DryStart.backFromWater(cell, water)) continue;
            best = cell;
        }
        return Optional.ofNullable(best);
    }

    /** The column a staircase from {@code start} winds down round: {@link #SHAFT_ON} on from it, straight away from the nearest mark. */
    public Cell shaft(Object dimension, Cell start) {
        Cell mark = nearest(dimension, start).orElse(start);
        return on(start, mark, SHAFT_ON);
    }

    /** {@code blocks} on from {@code from}, straight away from {@code mark} across; east of it when they share a column. */
    public static Cell on(Cell from, Cell mark, int blocks) {
        double dx = from.x() - mark.x(), dz = from.z() - mark.z(), far = Math.hypot(dx, dz);
        if (far == 0) return new Cell(from.x() + blocks, from.y(), from.z());
        return new Cell((int) Math.round(from.x() + dx / far * blocks), from.y(), (int) Math.round(from.z() + dz / far * blocks));
    }

    /** What a dig says of a side with nothing to land on past the step. */
    private static final String A_DROP = "a drop past the step";

    /**
     * Whether a dig's {@code refusal} is an open cave's under it (F-25c6k24c): a drop on all four sides, and nothing else said of any. A side shut
     * for something else is a side it might yet go down by.
     */
    public static boolean overACave(String refusal) {
        int drops = 0, sides = 0;
        for (String side : refusal.split(";")) {
            if (side.isBlank() || side.strip().equals(")")) continue;
            sides++;
            if (side.contains(A_DROP)) drops++;
        }
        return sides == 4 && drops == 4;
    }

    /**
     * Whether a dig's {@code refusal}, each side's reason in turn, is the water's: two sides or more for liquid, and none for
     * danger. One wet side with the others shut for want of a tool says little of where the water is.
     */
    public static boolean forWater(String refusal) {
        int wet = 0;
        for (int at = refusal.indexOf("liquid"); at >= 0; at = refusal.indexOf("liquid", at + 1)) wet++;
        return wet >= 2 && !refusal.contains("danger");
    }

    /** Nearer the portal's column; of two as near, the lower x and then z, so that the choice does not hang on the order asked in. */
    private static boolean nearer(Cell a, Cell b, Cell portal) {
        long da = across(a, portal), db = across(b, portal);
        return da != db ? da < db : a.x() != b.x() ? a.x() < b.x() : a.z() != b.z() ? a.z() < b.z() : a.y() > b.y();
    }

    private static long across(Cell a, Cell b) {
        long dx = a.x() - b.x(), dz = a.z() - b.z();
        return dx * dx + dz * dz;
    }
}
