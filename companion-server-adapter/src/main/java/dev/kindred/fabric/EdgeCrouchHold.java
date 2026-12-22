package dev.kindred.fabric;

/**
 * In plain terms (F-25c6n5c): when a bridge is stopped while its player's feet hang over the bridge's open edge, the stop
 * keeps the crouch until the next skill acts, as a player who lets go of the keys at the tip of a bridge still holds
 * shift. Vanilla's edge rule clips the step at the edge but not the speed the player carries; let go of the crouch
 * there and that speed carries it off. Anywhere else, or after any other skill, a stop lets go of everything as before.
 *
 * Technical: the pure rule behind {@link NativePlayerBody}'s halt. Only {@code native_bridge} steers with
 * {@link NativePlayerBody#crouchWalk}, so a crouch walk as the last steer is the bridge's. The hold is a pose, not a
 * movement: no input is applied under it, no lease is needed for it, and the revocation itself is unchanged.
 */
final class EdgeCrouchHold {
    /** How far past the side of its box a step is tried for the open edge, as vanilla's edge rule tries it. */
    static final double REACH = 0.3;

    private EdgeCrouchHold() {}

    /**
     * Whether a halt keeps the crouch: the last steer was the bridge's crouch walk (or a hold already kept), and the player
     * is alive, on the ground, and at an open edge.
     */
    static boolean keeps(boolean bridgeSteered, boolean alive, boolean onGround, boolean openEdge) {
        return bridgeSteered && alive && onGround && openEdge;
    }

    /** Whether a kept crouch is still held this tick: alive and on the ground; off it, nothing is left to hold it to. */
    static boolean stillHeld(boolean alive, boolean onGround) {
        return alive && onGround;
    }
}
