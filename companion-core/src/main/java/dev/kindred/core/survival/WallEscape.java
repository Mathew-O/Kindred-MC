package dev.kindred.core.survival;

/**
 * F-25c4ed: out of a wall in deep water. Its eyes in a block beside its own cell (it stood off its cell's middle, the slab
 * about its eyes reaching the next), the break of that block, under water and afloat, is far slower than suffocation (the
 * staged case: the break ran two seconds and it died, 0 of 20); a step to the middle of its own cell clears its eyes of it.
 * In its own cell, or out of the water, the break stands; under a falling column the column's own way out stands.
 */
public final class WallEscape {
    private WallEscape() { }

    /** Whether to step to the middle of its own cell rather than break the wall. */
    public static boolean stepToMiddle(boolean deepWater, boolean wallInItsOwnCell, boolean fallingColumn) {
        return deepWater && !wallInItsOwnCell && !fallingColumn;
    }
}
