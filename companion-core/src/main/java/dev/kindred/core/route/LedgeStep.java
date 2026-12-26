package dev.kindred.core.route;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Afloat beside a ledge one block too high to swim up onto (F-25c4fl): where a block to stand on goes, so that it gets up. The block goes into
 * the water's top cell beside the ledge, its top level with the water; from there the ledge is a step. In water with nothing solid beside that
 * cell, one more goes first, into a cell next to it that has. Only what the caller has seen is asked about: it answers no for the rest.
 */
public final class LedgeStep {
    private static final List<Side> ROUND = List.of(Side.NORTH, Side.SOUTH, Side.WEST, Side.EAST);
    /** How far aside of its body a block to stand on may be. */
    static final int ASIDE = 2;

    /** What it knows of the cells about it. */
    public interface Ground {
        /** Water a block can go into. */
        boolean water(Cell cell);
        /** Room for its body: nothing to collide with, and no water. */
        boolean open(Cell cell);
        /** A block with a whole top to stand on. */
        boolean floor(Cell cell);
        /** The side of a solid block it sees and reaches, against which a block goes into {@code cell}; none. */
        Optional<Side> against(Cell cell);
    }

    /** The block to put down next, the side it goes against, where it is to stand and the ledge above; {@code last}, that block is the one to stand on. */
    public record Step(Cell put, Side against, Cell stand, Cell ledge, boolean last) { }

    private LedgeStep() { }

    /**
     * @param top the water's top cell in the column its body is in
     * @param free whether a cell is clear of its own body, so that a block goes in
     */
    public static Optional<Step> next(Ground ground, Cell top, Predicate<Cell> free) {
        Step blocked = null, first = null;
        for (int far = 0; far <= ASIDE; far++) {
            for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) {
                if (Math.abs(dx) + Math.abs(dz) != far) continue;
                Cell stand = new Cell(top.x() + dx, top.y(), top.z() + dz);
                if (!ground.water(stand) || !ground.open(stand.up()) || !ground.open(stand.up(2)) || !ground.open(stand.up(3))) continue;
                for (Side side : ROUND) {
                    Cell ledge = stand.offset(side).up(2);
                    if (!ground.floor(ledge.down()) || !ground.open(ledge) || !ground.open(ledge.up())) continue;
                    var against = ground.against(stand);
                    if (against.isPresent()) {
                        var step = new Step(stand, against.get(), stand, ledge, true);
                        if (free.test(stand)) return Optional.of(step);
                        if (blocked == null) blocked = step;
                        continue;
                    }
                    if (first != null) continue;
                    for (Side beside : ROUND) {
                        Cell put = stand.offset(beside);
                        if (!ground.water(put) || !free.test(put)) continue;
                        var hold = ground.against(put);
                        if (hold.isPresent()) {
                            first = new Step(put, hold.get(), stand, ledge, false);
                            break;
                        }
                    }
                }
            }
        }
        return Optional.ofNullable(blocked != null ? blocked : first);
    }

    /** The ledge a block level with the water already leads up to, within {@link #ASIDE} of {@code top}: walked up now. */
    public static Optional<Cell> ready(Ground ground, Cell top) {
        for (int dx = -ASIDE; dx <= ASIDE; dx++) for (int dz = -ASIDE; dz <= ASIDE; dz++) {
            Cell stand = new Cell(top.x() + dx, top.y(), top.z() + dz);
            if (!ground.floor(stand) || !ground.open(stand.up()) || !ground.open(stand.up(2)) || !ground.open(stand.up(3))) continue;
            for (Side side : ROUND) {
                Cell ledge = stand.offset(side).up(2);
                if (ground.floor(ledge.down()) && ground.open(ledge) && ground.open(ledge.up())) return Optional.of(ledge);
            }
        }
        return Optional.empty();
    }

    /** What one time in the water may spend on it: a block that goes down and does not help would else have no end. */
    public static final class Use {
        /** Blocks put down, moves aside made, and steps of either kind refused. */
        public static final int BLOCKS = 3, ASIDES = 6, REFUSALS = 6;
        private int blocks, asides, refusals;

        public void put() { blocks++; }
        public void aside() { asides++; }

        /** A step of it was refused. Whether another may be tried. */
        public boolean failed() { return ++refusals < REFUSALS; }

        /** Whether it has had its share of blocks or moves aside: no more of those, and up the step they made it still goes. */
        public boolean spent() { return blocks >= BLOCKS || asides >= ASIDES; }

        /** Whether it was refused too often for any more of it, up included. */
        public boolean ended() { return refusals >= REFUSALS; }

        /** It stands dry, or died. */
        public void clear() { blocks = asides = refusals = 0; }

        @Override public String toString() { return blocks + " blocks put down, " + asides + " times aside, " + refusals + " refused"; }
    }
}
