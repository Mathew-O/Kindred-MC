package dev.kindred.core.survival;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.Side;

import java.util.ArrayList;
import java.util.List;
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

    /** A player inside its own wall: {@code edible} with anything to eat, {@code hostile} seen or near, {@code outUnderNight} let out under the night's sky. */
    public record Seen(float health, int food, boolean edible, boolean hostile, boolean outUnderNight) { }

    private long quietSince = -1;

    /** Whether it opens now. */
    public boolean ready(long tick, Seen seen) {
        if (seen.hostile() || quietSince < 0 || quietSince > tick) quietSince = tick;
        if (tick - quietSince < QUIET || seen.outUnderNight()) return false;
        return seen.health() >= WELL || seen.food() < HEALS_AT && !seen.edible();
    }

    /** Out of its wall, or none: the quiet is counted from the start next time. */
    public void outside() { quietSince = -1; }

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
