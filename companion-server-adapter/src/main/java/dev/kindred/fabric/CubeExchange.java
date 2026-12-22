package dev.kindred.fabric;

import java.util.List;

/** The exchange with magma cubes as a player weighs it from what it sees and holds (F-25c6w); pure. */
final class CubeExchange {
    private CubeExchange() {
    }

    /**
     * A cube's blow for its size as a player knows it (NORMAL): a big one 6, a medium 4, a small 3; after armour by
     * vanilla's rule, toughness left out (F-25c6w).
     */
    static float blow(int size, float armour) {
        float blow = size >= 4 ? 6 : size >= 2 ? 4 : 3;
        float cut = Math.min(20, Math.max(armour / 5, armour - blow / 2)) / 25;
        return blow * (1 - cut);
    }

    /**
     * Whether fighting {@code cubes} would leave the player under six health, the line a fight is broken off at
     * (F-25c6w): its blows to kill them all, from their believed health and its sword's damage, each met by a blow of the
     * hardest-hitting of them, after its armour. What the player sees and holds; no hidden value.
     */
    static boolean lost(float health, float armour, float swordDamage, List<int[]> cubes) {
        if (swordDamage <= 0) return true;
        int blows = 0;
        float hit = 0;
        for (int[] cube : cubes) {
            blows += (int) Math.ceil(cube[1] / swordDamage);
            hit = Math.max(hit, blow(cube[0], armour));
        }
        return health - blows * hit < 6;
    }
}
