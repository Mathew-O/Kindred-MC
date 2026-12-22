package dev.kindred.fabric;

/**
 * What a standing player stands on (F-25c6l5): vanilla's supporting block under its box ({@code Entity#getLandingPos}). On a
 * full block that is the cell under its feet; on a partial block (soul sand, a bottom slab, mud, farmland, a path) its own
 * feet's cell; on a block's edge, the block under the edge, whatever is under its centre. Only with nothing holding it up is
 * it the cell under its centre. Before, the floor was the cell under its feet's cell, wherever its box was held up: on soul
 * sand over lava e40's p11 303 Sol stood on solid ground for 41,614 ticks with every task cancelled as a hazard.
 */
final class SupportLevel {
    private SupportLevel() {}

    /** The old read: lava at its feet, or in the cell under its feet's cell (under its centre). */
    static boolean onLavaBefore(boolean feetLava, boolean underCentreLava) {
        return feetLava || underCentreLava;
    }

    /** On lava: lava at its feet, or lava as the block that holds it up (its supporting block). */
    static boolean onLava(boolean feetLava, boolean supportLava) {
        return feetLava || supportLava;
    }

    /** Its floor a hazard: the supporting block is lava, or burns or pricks (magma, cactus). */
    static boolean onHazard(boolean supportHurts, boolean supportLava) {
        return supportHurts || supportLava;
    }

    /** A block one stands on inside its own cell: solid, its top between a fifth of a block and a full block. */
    static boolean partialStand(double collisionTop) {
        return collisionTop > 0.2 && collisionTop < 1.0;
    }
}
