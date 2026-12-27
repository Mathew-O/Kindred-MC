package dev.kindred.core.route;

import java.util.LinkedHashSet;
import java.util.Objects;

/**
 * In plain terms: where a player has been in the water, by its own body rather than its eyes, so that the water it is
 * floating in is not taken for dry ground only because it has not looked down yet.
 *
 * Technical: F-25c6k21. Columns, of the dimension it is in since it last came there, the last {@value #LIMIT}; cleared at death.
 * A column it stands on dry ground in is water no longer: its feet are the newer word. It says "water here" and nothing more:
 * never a place to stand or a way to go. Nothing is read from the world.
 *
 * <p>F-25c6k4c: of the dry ground it keeps the very cells too, as many: a cell is one it stood on only if it was on the ground in
 * it, and one it hopped through, over ground it stood on before or after, is not.
 */
public final class WaterItWasIn {
    /** Columns kept, the oldest let go: as many as its trail has cells. */
    public static final int LIMIT = 4_096;

    private final LinkedHashSet<Long> water = new LinkedHashSet<>(), dry = new LinkedHashSet<>();
    private final LinkedHashSet<Cell> stoodOn = new LinkedHashSet<>();
    private Object dimension;

    /** Its feet at {@code feet} in {@code dimension}: in the {@code water}, or standing on {@code dryGround}; neither, in the air, says nothing. */
    public void note(Object dimension, Cell feet, boolean inWater, boolean dryGround) {
        if (!Objects.equals(dimension, this.dimension)) {
            clear();
            this.dimension = dimension;
        }
        if (inWater) keep(water, dry, column(feet));
        else if (dryGround) {
            keep(dry, water, column(feet));
            stoodOn.remove(feet);
            stoodOn.add(feet);
            if (stoodOn.size() > LIMIT) stoodOn.remove(stoodOn.iterator().next());
        }
    }

    /** Whether it was in the water in {@code cell}'s column and has not stood there dry since. */
    public boolean water(Cell cell) { return water.contains(column(cell)); }

    /** Whether it stood on dry ground in {@code cell}'s column and has not been in the water there since (for a log line). */
    public boolean stoodDry(Cell cell) { return dry.contains(column(cell)); }

    /** Whether it was on dry ground in {@code cell} itself, not only in its column (F-25c6k4c). */
    public boolean stoodOn(Cell cell) { return stoodOn.contains(cell); }

    /** Forgotten, as at its death. */
    public void clear() {
        water.clear();
        dry.clear();
        stoodOn.clear();
    }

    private static void keep(LinkedHashSet<Long> in, LinkedHashSet<Long> out, long column) {
        out.remove(column);
        in.remove(column);
        in.add(column);
        if (in.size() > LIMIT) in.remove(in.iterator().next());
    }

    private static long column(Cell cell) { return (long) cell.x() << 32 | cell.z() & 0xFFFFFFFFL; }
}
