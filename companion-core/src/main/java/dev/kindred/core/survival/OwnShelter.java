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
    private Cell openedFrom;
    private int again;

    /**
     * Its wall opened from {@code feet}: {@code cells} to dig, in order. Whether it opened one within {@link #AGAIN_WITHIN} ticks and
     * {@link #AGAIN_NEAR} blocks of here before: the ticks since, else -1.
     */
    public long open(long tick, Cell feet, List<Cell> cells) {
        opening.clear();
        opening.addAll(cells);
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
    public void giveUp() { opening.clear(); }

    public boolean opening() { return !opening.isEmpty(); }

    /** How often it opened a wall again so soon and so near. */
    public int again() { return again; }

    /**
     * The cells of its wall to dig, nearest its head first, for the way out of {@code feet} that goes most toward {@code toward}: level, a
     * step up where the cell ahead is rock, or, with neither, overhead. {@code open} holds for a cell a body fits through,
     * {@code wall} for one of its wall that may be dug. Empty when no way out is its wall's alone.
     */
    public static List<Cell> wayOut(Cell feet, Cell toward, Predicate<Cell> open, Predicate<Cell> wall) {
        List<Cell> best = List.of();
        long most = Long.MIN_VALUE;
        for (Side side : Side.HORIZONTAL) {
            Cell ahead = feet.offset(side);
            List<Cell> cells = open.test(ahead) || wall.test(ahead) ? List.of(ahead.up(), ahead) : List.of(feet.up(2), ahead.up(2), ahead.up());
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
            }
        }
        if (best.isEmpty() && wall.test(feet.up(2))) best = List.of(feet.up(2));
        return List.copyOf(best);
    }
}
