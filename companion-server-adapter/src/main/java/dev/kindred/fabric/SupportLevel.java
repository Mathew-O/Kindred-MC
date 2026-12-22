package dev.kindred.fabric;

/**
 * What a standing player stands on (F-25c6l5): the cell of its feet's height less 0.2, the support read
 * {@code RoamingEdits.breakDenial} already uses. On a full block that is the cell under its feet; on a partial block
 * (soul sand, a bottom slab, mud, farmland, a path) it is its own feet's cell, and the cell under that is no floor of its.
 * Before, "on lava" read the cell under its feet's cell: on soul sand over lava, e40's p11 303 Sol stood on solid ground
 * for 41,614 ticks with every task cancelled as a hazard.
 */
final class SupportLevel {
    private SupportLevel() {}

    /** Whether a player standing at height {@code y} stands on its own feet's cell: a partial block's top under it. */
    static boolean supportIsFeetCell(double y) {
        return Math.floor(y - 0.2) == Math.floor(y);
    }

    /** The old read: lava at its feet, or in the cell under its feet's cell. */
    static boolean onLavaBefore(boolean feetLava, boolean underFeetCellLava) {
        return feetLava || underFeetCellLava;
    }

    /** On lava: lava at its feet, or lava as its floor, the cell under its feet's cell only when that is what it stands on. */
    static boolean onLava(boolean feetLava, boolean supportIsFeetCell, boolean underFeetCellLava) {
        return feetLava || !supportIsFeetCell && underFeetCellLava;
    }

    /** A block one stands on inside its own cell: solid, its top between a fifth of a block and a full block. */
    static boolean partialStand(double collisionTop) {
        return collisionTop > 0.2 && collisionTop < 1.0;
    }
}
