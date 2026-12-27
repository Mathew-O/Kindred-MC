package dev.kindred.core.route;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The last place a player's head was out of the water, and the cells it has swum through since, by its own feet (F-25c4et):
 * the way back to air it knows with nothing in sight. Its own memory only; nothing is read of what is there now. Moved
 * further in a tick than it can swim, or in another dimension, or dead, it knows no way back.
 */
public final class AirMemory {
    /** Ticks a block takes swimming along or up with the head under. */
    public static final int SWIM_TICKS = 12;
    /** Breath kept back, in ticks. */
    public static final int KEPT = 20;
    /** The longest way back it keeps; a breath swims a small part of it. */
    static final int LONGEST = 256;
    /** Further than this from one tick to the next, it did not swim there. */
    static final int STEP = 3;

    private String dimension;
    private Cell air;
    private final List<Cell> since = new ArrayList<>();

    /** Where its feet are this tick, and whether its head is out of the water. */
    public void at(String dimension, Cell feet, boolean headOut) {
        Objects.requireNonNull(dimension, "dimension");
        Objects.requireNonNull(feet, "feet");
        if (!dimension.equals(this.dimension)) forget();
        this.dimension = dimension;
        if (headOut) {
            air = feet;
            since.clear();
            return;
        }
        if (air == null) return;
        Cell last = since.isEmpty() ? air : since.get(since.size() - 1);
        if (feet.equals(last)) return;
        if (apart(last, feet) > STEP || since.size() >= LONGEST) {
            forget();
            return;
        }
        // Back over a cell it swam through: the way back is shorter by what lay between.
        if (feet.equals(air)) since.clear();
        else {
            int been = since.indexOf(feet);
            if (been >= 0) since.subList(been + 1, since.size()).clear();
            else since.add(feet);
        }
    }

    /** The cell it last had its head out of the water in, if it knows the way back. */
    public Optional<Cell> air() { return Optional.ofNullable(air); }

    /** How many blocks the way back is, as it swam it. */
    public int blocks() {
        if (air == null) return Integer.MAX_VALUE;
        int blocks = 0;
        Cell from = air;
        for (Cell cell : since) {
            blocks += apart(from, cell);
            from = cell;
        }
        return blocks;
    }

    /** Whether it has swum through {@code cell} since. */
    public boolean swam(Cell cell) { return since.contains(cell) || cell.equals(air); }

    public void forget() {
        dimension = null;
        air = null;
        since.clear();
    }

    /** Whether {@code air} ticks of breath swim {@code blocks} with the head under, {@code first} spent before setting out. */
    public static boolean reaches(int air, int blocks, int first) {
        return blocks < LONGEST && first < 100_000 && first + blocks * SWIM_TICKS + KEPT <= air;
    }

    private static int apart(Cell a, Cell b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y()) + Math.abs(a.z() - b.z());
    }
}
