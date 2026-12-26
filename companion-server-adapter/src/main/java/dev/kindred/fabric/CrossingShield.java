package dev.kindred.fabric;

/** Where a player's shield is, in the words of the crossing line (E-40u; log only). Apart, so a plain unit test reaches it. */
final class CrossingShield {
    private CrossingShield() { }

    /** In either hand, else in the bag, else none. */
    static String at(boolean inHand, boolean carried) { return inHand ? "in hand" : carried ? "in the bag" : "none"; }
}
