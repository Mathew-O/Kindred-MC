package dev.kindred.core.route;

import java.util.EnumSet;
import java.util.Set;

/**
 * In plain terms: a player with no pickaxe digs on through soft rock by hand, but not for ever and not in circles.
 *
 * Technical: the limits of an explorer's dig by hand in the Nether (F-25c6n25). A way ends {@value #WAY} blocks along, or after {@value #BLOCKS}
 * blocks dug, with no open ground reached and its portal not {@value #NEARER} nearer; the ways it then takes are neither that one nor back through
 * its own tunnel. After {@value #WAYS} such ways, or {@value #WAYS} times {@value #BLOCKS} blocks in all, it rests {@value #RESTS} ticks and does what it
 * did before this rule; with no way left on any side where it stands, {@value #SHORT}, what it dug still counted. Open ground is {@value #OFF} blocks walked from where it last dug: all begins anew.
 */
public final class HandDig {
    /** A block counts as dug soon enough by a bare hand in this many ticks: netherrack takes 40, nether brick 200. */
    public static final int BLOCK_TICKS = 60;
    public static final int WAY = 24, BLOCKS = 72, WAYS = 2, NEARER = 12, OFF = 8, RESTS = 3600, SHORT = 600;

    /** What {@link #ask} answers: dig on; not this way; this way has just ended; or it rests. */
    public enum Answer { DIG, BARRED, ENDS, RESTS }

    private Side way;
    private Cell from, last, cleared;
    private double portalOff;
    private int blocks, all;
    private final Set<Side> ended = EnumSet.noneOf(Side.class);
    private long restsUntil = Long.MIN_VALUE;

    /** Whether it may dig on toward {@code side} from {@code feet}, its portal {@code toPortal} blocks off (infinite when it knows none). */
    public Answer ask(Side side, Cell feet, double toPortal, long tick) {
        if (last != null && off(last, feet) > OFF) forget();
        if (way == null && all >= WAYS * BLOCKS) rest(tick);
        if (tick < restsUntil) return Answer.RESTS;
        if (way == null) return Answer.DIG;
        if (side == back(way) || ended.contains(side) || ended.contains(back(side))) return Answer.BARRED;
        if (all >= WAYS * BLOCKS) return end(side, tick);
        if (side != way || along(feet) < WAY && blocks < BLOCKS) return Answer.DIG;
        if (portalOff - toPortal >= NEARER) {
            begin(side, feet, toPortal);
            return Answer.DIG;
        }
        return end(side, tick);
    }

    /** A step toward {@code side} was given from {@code feet}: {@code cell} the block it digs by hand, null for a step along. True as a dig begins. */
    public boolean step(Side side, Cell feet, Cell cell, double toPortal) {
        boolean begins = way == null && cell != null;
        if (way == null && cell == null) return false;
        if (way != side) begin(side, feet, toPortal);
        last = feet;
        if (cell != null && !cell.equals(cleared)) {
            cleared = cell;
            blocks++;
            all++;
        }
        return begins;
    }

    /** No way on is left on any side: a dig under way ends there, and it rests a while; for long once it has dug all it may. True when one was. */
    public boolean none(long tick) {
        if (way == null) return false;
        int dug = all;
        Cell where = last;
        if (dug >= WAYS * BLOCKS) {
            rest(tick);
            return true;
        }
        forget();
        all = dug;
        last = where; // Open ground walked from there still begins all anew.
        restsUntil = tick + SHORT;
        return true;
    }

    /** The blocks dug by hand since it began. */
    public int dug() { return all; }

    public boolean resting(long tick) { return tick < restsUntil; }

    private Answer end(Side side, long tick) {
        ended.add(side);
        if (ended.size() >= WAYS || all >= WAYS * BLOCKS) rest(tick);
        return Answer.ENDS;
    }

    private void rest(long tick) {
        forget();
        restsUntil = tick + RESTS;
    }

    private void begin(Side side, Cell feet, double toPortal) {
        way = side;
        from = feet;
        portalOff = toPortal;
        blocks = 0;
    }

    private void forget() {
        way = null;
        from = null;
        last = null;
        cleared = null;
        blocks = 0;
        all = 0;
        ended.clear();
    }

    private int along(Cell feet) { return (feet.x() - from.x()) * way.dx + (feet.z() - from.z()) * way.dz; }

    private static Side back(Side side) { return side.clockwise().clockwise(); }

    private static double off(Cell a, Cell b) {
        double x = a.x() - b.x(), y = a.y() - b.y(), z = a.z() - b.z();
        return Math.sqrt(x * x + y * y + z * z);
    }
}
