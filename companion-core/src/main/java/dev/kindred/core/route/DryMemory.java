package dev.kindred.core.route;

import java.util.Objects;
import java.util.Optional;

/**
 * Where a player last stood on dry ground, on its own feet, in which dimension: what it swims back to when it is far out
 * in water with no dry ground in reach where it is (M-06m3). Its own memory only, the cell it stood on; nothing is read of
 * what is there now. A swim back is offered only in the dimension the cell was in, within {@link #BOUND} blocks, and not
 * once given up: after a swim there failed, or one that set out no nearer than the last. Forgotten at a death and a
 * respawn; another dimension's cell is no way back.
 */
public final class DryMemory {
    /** How far back it swims to the dry ground it last stood on, in blocks. */
    public static final int BOUND = 128;
    /** Nearer than this, in blocks, it is there already: no swim back. */
    static final int THERE = 3;

    private String dimension;
    private Cell cell;
    private Cell givenUp;
    private long backFrom = -1;
    /** Its swim back is under way (F-25c4if); and asked again on it from no nearer than it set out, once a swim. */
    private boolean underWay, keptOn, told;

    /** It stands dry at {@code at} in {@code dimension}: remembered, and anything given up of the cell before it with it. */
    public void stoodDry(String dimension, Cell at) {
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(at, "at");
        if (at.equals(cell) && dimension.equals(this.dimension)) return;
        this.dimension = dimension;
        this.cell = at;
        this.givenUp = null;
        this.backFrom = -1;
        swimOver();
    }

    /** It is in {@code dimension} now: a cell remembered in another is no way back, and is forgotten. */
    public void in(String dimension) {
        if (this.dimension != null && !this.dimension.equals(dimension)) forget();
    }

    /** At a death or a respawn: nothing remembered. */
    public void forget() {
        dimension = null;
        cell = null;
        givenUp = null;
        backFrom = -1;
        swimOver();
    }

    /**
     * The cell to swim back to from {@code feet} in {@code dimension}, or empty: none remembered, another dimension's, given
     * up, beyond {@link #BOUND}, or within {@link #THERE} already. Offered, it is not yet set out on: a plan asked again
     * before its swim is dispatched offers it again (M-06m3a). Once a swim back has set out ({@link #setOut}), the next
     * one must set out nearer, or the cell is given up, so that it cannot loop. Asked on that swim itself, it is the same cell
     * still (F-25c4if): the plan is asked again within the second, the player where it was, and e40c21's 31102026 Kindred had
     * its shore given up so as it set out, twice, and was led out to sea again three blocks from it.
     */
    public Optional<Cell> swimBack(String dimension, Cell feet) {
        if (cell == null || !Objects.equals(this.dimension, dimension) || cell.equals(givenUp)) return Optional.empty();
        long far = squared(cell, feet);
        if (far > (long) BOUND * BOUND || far < (long) THERE * THERE) return Optional.empty();
        if (backFrom >= 0 && far >= backFrom && underWay) keptOn = !told;
        else if (backFrom >= 0 && far >= backFrom) {
            givenUp = cell;
            return Optional.empty();
        }
        return Optional.of(cell);
    }

    /**
     * A swim back dispatched from {@code feet}: set out from here (M-06m3a). Counted when the swim is dispatched, not when
     * a plan offers it: in the shipped configuration's runs the goal's plan was asked again within the second, from the
     * same cell, before anything was dispatched, and the cell was given up on an offer that never swam.
     */
    public void setOut(String dimension, Cell feet) {
        if (cell == null || !Objects.equals(this.dimension, dimension)) return;
        backFrom = squared(cell, feet);
        swimOver();
        underWay = true;
    }

    /** No swim back is under way: the task it was is over, however it ended, another was begun in its place, or it never went (F-25c4if). */
    public void swimOver() { underWay = keptOn = told = false; }

    /** Whether, on this swim, it was asked again from no nearer than it set out and the cell kept: once a swim, for the log. */
    public boolean keptOn() {
        boolean kept = keptOn && underWay;
        if (kept) {
            keptOn = false;
            told = true;
        }
        return kept;
    }

    /** A swim back that did not get there: that cell given up until it stands dry again. */
    public void swimFailed() {
        givenUp = cell;
        swimOver();
    }

    /** The cell remembered, if any (for logs and fixtures). */
    public Optional<Cell> cell() {
        return Optional.ofNullable(cell);
    }

    private static long squared(Cell a, Cell b) {
        long dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return dx * dx + dy * dy + dz * dz;
    }
}
