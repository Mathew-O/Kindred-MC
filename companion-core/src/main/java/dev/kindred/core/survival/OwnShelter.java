package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Side;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * In plain terms: a player that walled itself in to get better opens its wall again once it is as well as it can get and has
 * heard nothing for ten seconds, on the side it wants to leave by.
 *
 * Technical: F-25c4ft. Decides when, and by which cells; what is seen, and the dig, are the campaign's. Asked once a look while
 * the player is inside its wall. Not safe for more than one thread.
 */
public final class OwnShelter {
    /** How long on end with no hostile seen or near before it opens, in ticks. */
    public static final int QUIET = 200;
    /** The health that is well enough, as its hole-up's own end has it. */
    public static final float WELL = 18;
    /** Under this much food a wait heals nothing. */
    public static final int HEALS_AT = 18;

    /** A player inside its own wall: {@code edible} with anything to eat, {@code hostile} seen or near, {@code night} held by the night: let out under its sky, or in its night's shelter. */
    public record Seen(float health, int food, boolean edible, boolean hostile, boolean night) { }

    private long quietSince = -1;

    /** Whether it opens now. */
    public boolean ready(long tick, Seen seen) {
        if (seen.hostile() || quietSince < 0 || quietSince > tick) quietSince = tick;
        if (tick - quietSince < QUIET || seen.night()) return false;
        return seen.health() >= WELL || seen.food() < HEALS_AT && !seen.edible();
    }

    /** Out of its wall, or none: the quiet is counted from the start next time. */
    public void outside() { quietSince = -1; }

    /** How soon and how near a second opening is "again". */
    public static final int AGAIN_WITHIN = 1_200, AGAIN_NEAR = 8;

    private final ArrayDeque<Cell> opening = new ArrayDeque<>();
    private long openedAt = Long.MIN_VALUE;
    private Cell openedFrom, out;
    private int again;

    /**
     * Its wall opened from {@code feet}: {@code way}, its cells to dig in order and then the step out. Whether it opened one within {@link #AGAIN_WITHIN} ticks and
     * {@link #AGAIN_NEAR} blocks of here before: the ticks since, else -1.
     */
    public long open(long tick, Cell feet, Way way) {
        opening.clear();
        opening.addAll(way.dig());
        out = way.out();
        outside();
        long since = openedFrom != null && tick - openedAt <= AGAIN_WITHIN && openedFrom.squaredDistance(feet) <= AGAIN_NEAR * AGAIN_NEAR ? tick - openedAt : -1;
        if (since >= 0) again++;
        openedAt = tick;
        openedFrom = feet;
        return since;
    }

    /** The next cell to dig, those already open passed over; empty when done. */
    public Optional<Cell> next(Predicate<Cell> open) {
        while (!opening.isEmpty() && open.test(opening.getFirst())) opening.removeFirst();
        return Optional.ofNullable(opening.peekFirst());
    }

    /** The opening given up: a dig of it failed or was refused, a hostile, or a cell out of reach. It is not asked for again. */
    public void giveUp() {
        opening.clear();
        out = null;
    }

    public boolean opening() { return !opening.isEmpty() || out != null; }

    /** Its cells all dug: the cell to step out into, until that step has ended ({@link #giveUp}) or {@code feet} stand there; none for overhead. */
    public Optional<Cell> stepOut(Cell feet) {
        if (feet.equals(out)) out = null;
        return opening.isEmpty() ? Optional.ofNullable(out) : Optional.empty();
    }

    /** How often it opened a wall again so soon and so near. */
    public int again() { return again; }

    /** A way out through its wall: the cells to dig, in order, and the cell it steps out into, null for overhead only. */
    public record Way(List<Cell> dig, Cell out) { }

    /**
     * The cells of its wall to dig, nearest its head first, for the way out of {@code feet} that goes most toward {@code toward}: level, a
     * step up where the cell ahead is rock, or, with neither, overhead. {@code open} holds for a cell a body fits through,
     * {@code wall} for one of its wall that may be dug. No cells when no way out is its wall's alone.
     */
    public static Way wayOut(Cell feet, Cell toward, Predicate<Cell> open, Predicate<Cell> wall) {
        List<Cell> best = List.of();
        Cell out = null;
        long most = Long.MIN_VALUE;
        for (Side side : Side.HORIZONTAL) {
            Cell ahead = feet.offset(side);
            boolean level = open.test(ahead) || wall.test(ahead);
            List<Cell> cells = level ? List.of(ahead.up(), ahead) : List.of(feet.up(2), ahead.up(2), ahead.up());
            List<Cell> dig = new ArrayList<>();
            boolean way = true;
            for (Cell cell : cells) {
                if (open.test(cell)) continue;
                if (wall.test(cell)) dig.add(cell);
                else way = false;
            }
            if (!way || dig.isEmpty()) continue;
            long along = (long) (toward.x() - feet.x()) * (ahead.x() - feet.x()) + (long) (toward.z() - feet.z()) * (ahead.z() - feet.z());
            if (along > most) {
                most = along;
                best = dig;
                out = level ? ahead : ahead.up();
            }
        }
        if (best.isEmpty() && wall.test(feet.up(2))) best = List.of(feet.up(2));
        return new Way(List.copyOf(best), out);
    }
}
