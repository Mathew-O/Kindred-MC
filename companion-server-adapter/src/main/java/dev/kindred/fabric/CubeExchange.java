package dev.kindred.fabric;

import java.util.List;

/** The exchange with magma cubes as a player weighs it from what it sees and holds (F-25c6w1); pure. */
final class CubeExchange {
    private CubeExchange() {
    }

    /** A magma cube nearer than this is fought, as an enderman is; one farther is not chased (F-25c6w1). */
    static final double CUBE_REACH = 3.5;

    /**
     * A cube's blow for its size as a player knows it (NORMAL): a big one 6, a medium 4, a small 3; after armour by
     * vanilla's rule, toughness left out.
     */
    static float blow(int size, float armour) {
        float blow = size >= 4 ? 6 : size >= 2 ? 4 : 3;
        return (float) dev.kindred.core.tactics.CombatRuleset.afterArmour(blow, armour, 0);
    }

    /**
     * A magma cube's armour by its size, as vanilla sets it (three a size: a big one 12, a medium 6, a small 3), and as a
     * player knows it from the size it sees: a big cube's 12 takes a stone sword's 5 to about 3.1.
     */
    static int armour(int size) {
        return 3 * size;
    }

    /**
     * Whether fighting {@code cubes} ({size, believed health} each) would leave the player under six health, the line a
     * fight is broken off at: its blows to kill them all, from their believed health and its sword's damage through each
     * cube's armour by its size, each met by a blow of the hardest-hitting of them, after its armour. What the player sees
     * and holds; no hidden value.
     */
    static boolean lost(float health, float armour, float swordDamage, List<int[]> cubes) {
        if (swordDamage <= 0) return true;
        int blows = 0;
        float hit = 0;
        for (int[] cube : cubes) {
            double dealt = dev.kindred.core.tactics.CombatRuleset.afterArmour(swordDamage, armour(cube[0]), 0);
            blows += (int) Math.ceil(cube[1] / dealt);
            hit = Math.max(hit, blow(cube[0], armour));
        }
        return health - blows * hit < 6;
    }

    /** What the keep-away from magma cubes asks for this decision. */
    enum Keep { NONE, AWAY, STAND }

    /**
     * The keep-away's decision, pure: {@code holding}, a keep-away begun within the hold; {@code seen}, a cube after the
     * player seen within the hold's reach (16) while holding, or the start's (8) when not; {@code nearest}, its distance;
     * {@code lost}, the exchange weighed lost. In reach ({@link #CUBE_REACH} or nearer) nothing: the fight rule meets it at
     * once. None seen: stand while held, else nothing (the hold ends three seconds after one was last seen). Lost: away
     * (or stand, its caller's, with no way off).
     */
    static Keep keep(boolean holding, boolean seen, double nearest, boolean lost) {
        if (!seen) return holding ? Keep.STAND : Keep.NONE;
        if (nearest <= CUBE_REACH) return Keep.NONE;
        if (!holding && nearest > 8.0) return Keep.NONE;
        return lost ? Keep.AWAY : Keep.NONE;
    }
}
