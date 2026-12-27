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

    /**
     * The cell a player stands in, for a plan or a step that begins there (F-25c6n11a): the one over the block it stands on, though its
     * feet are a little lower than that block's full height, on soul sand, mud, a path or farmland. As the walk's own start is read
     * ({@link NativeGoToSkill}). A way planned from the player's block instead began inside the soul sand: it could neither dig nor
     * place from there, went one on to where it could, and began there inside the soul sand again, a hundred times over.
     * Only on the ground: afloat or in the air it is the player's block as ever, or a swimmer bobbing at .85 would stand over the water.
     */
    static net.minecraft.util.math.BlockPos standsIn(net.minecraft.entity.Entity body) {
        return net.minecraft.util.math.BlockPos.ofFloored(body.getX(), standsAt(body.getY(), body.isOnGround()), body.getZ());
    }

    /** The height that tells the cell: a top four fifths of a block or higher holds a body in the cell over it; a slab's does not. */
    static double standsAt(double y, boolean onGround) {
        return onGround ? y + 0.2 : y;
    }

    /** A block one stands on inside its own cell: solid, its top between a fifth of a block and a full block. */
    static boolean partialStand(double collisionTop) {
        return collisionTop > 0.2 && collisionTop < 1.0;
    }
}
