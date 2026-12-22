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
     * (F-25c6w): its blows to kill them all, from their believed health and its sword's damage through each cube's armour
     * ({@link #armour}, by its seen size: F-25c6w (A2)), each met by a blow of the hardest-hitting of them, after its
     * armour. What the player sees and holds; no hidden value.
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

    /**
     * A magma cube's armour by its size, as vanilla sets it (three a size: a big one 12, a medium 6, a small 3), and as a
     * player knows it from the size it sees (F-25c6w (A2)): a big cube's 12 takes a stone sword's 5 to about 3.1.
     */
    static int armour(int size) {
        return 3 * size;
    }

    /** How far from any seen lava a stand is clear of the rim (F-25c6w): three cells, Chebyshev, across. */
    static final int RIM_CLEAR = 3;

    /**
     * Where to stand off the rim when there is no way off a magma cube (F-25c6w): of {@code candidates} (cells it can walk
     * to, nearest first, as {x, y, z}), the first that is at least {@link #RIM_CLEAR} across from every seen lava top in
     * {@code lava} ({x, y, z}) and no nearer the cube at {@code cube} ({x, z}) than the player stands now, at
     * {@code feet}; none (null) when no such cell is offered: it stands where it is, as before, and never walks into the
     * cube to get off the rim.
     */
    static int[] standClearOfLava(int[] feet, List<int[]> candidates, List<int[]> lava, double[] cube) {
        double now = Math.hypot(feet[0] + 0.5 - cube[0], feet[2] + 0.5 - cube[1]);
        for (int[] c : candidates) {
            if (Math.hypot(c[0] + 0.5 - cube[0], c[2] + 0.5 - cube[1]) < now) continue;
            boolean clear = true;
            for (int[] l : lava) {
                if (Math.max(Math.abs(l[0] - c[0]), Math.abs(l[2] - c[2])) < RIM_CLEAR && l[1] <= c[1] && l[1] >= c[1] - 2) {
                    clear = false;
                    break;
                }
            }
            if (clear) return c;
        }
        return null;
    }

    /**
     * How deep under a cell lava is counted as below it (F-25c6w (A2)): the deepest drop a route takes
     * ({@code Navigator.MAX_SAFE_DROP}) and the floor under it, as {@code Navigator.safeStand} counts an open side's drop.
     */
    static final int LAVA_BELOW = dev.kindred.core.route.Navigator.MAX_SAFE_DROP + 1;

    /**
     * Whether a cell is a stand off the lava's edge, the second tier (F-25c6w (A2)): no seen lava top within one across,
     * diagonals too, from its own level down to {@link #LAVA_BELOW} under it. maa3 stood on a one-wide spit with lava a cell
     * off, no cell {@link #RIM_CLEAR} clear within reach, and the cube's blow put it in.
     */
    static boolean offTheEdge(int[] cell, List<int[]> lava) {
        for (int[] l : lava) {
            if (Math.max(Math.abs(l[0] - cell[0]), Math.abs(l[2] - cell[2])) <= 1 && l[1] <= cell[1] && l[1] >= cell[1] - 1 - LAVA_BELOW) return false;
        }
        return true;
    }

    /**
     * The second tier of the stand off the rim (F-25c6w (A2)), when {@link #standClearOfLava} offers none: of
     * {@code candidates} (nearest first), the first {@link #offTheEdge} and no nearer the cube than the player at
     * {@code feet}; none (null) when the player already stands so, or when none is offered.
     */
    static int[] standOffTheEdge(int[] feet, List<int[]> candidates, List<int[]> lava, double[] cube) {
        if (offTheEdge(feet, lava)) return null;
        double now = Math.hypot(feet[0] + 0.5 - cube[0], feet[2] + 0.5 - cube[1]);
        for (int[] c : candidates) {
            if (Math.hypot(c[0] + 0.5 - cube[0], c[2] + 0.5 - cube[1]) < now) continue;
            if (offTheEdge(c, lava)) return c;
        }
        return null;
    }

    /**
     * Whether a walk to {@code target} ({x, z}) from {@code feet} ({x, z}) heads toward the cube at {@code cube} ({x, z})
     * (F-25c6w (A2)): it ends more than a block nearer the cube than the player stands. After a keep-away's hold, the goal's
     * "Explore east for animals" walked the Rim walk fixture's player back toward the cube 14.4 off, and the cube met it on
     * the rim.
     */
    static boolean towardCube(double[] feet, double[] target, double[] cube) {
        double now = Math.hypot(feet[0] - cube[0], feet[1] - cube[1]);
        double then = Math.hypot(target[0] - cube[0], target[1] - cube[1]);
        return then < now - 1;
    }

    /**
     * How near a magma cube the fight stops closing in and holds its shield toward it (F-25c6w (A2), design (ii)): a
     * cube's leap. It comes into reach itself; closing in, the shield was down when its blow landed (0 of 8 blocked).
     */
    static final double GUARD_WITHIN = 4.5;

    /**
     * Whether the player guards with its shield toward a magma cube rather than wait bare (the keep-away's stand) or close
     * in (the fight, within {@link #GUARD_WITHIN}) (F-25c6w (A2), design (ii)): only with a shield it already holds in its
     * off hand, not put out of use, and a cube it sees at {@code distance}. With none, as before.
     */
    static boolean guards(boolean shieldInOffHand, boolean shieldCooling, double distance, double within) {
        return shieldInOffHand && !shieldCooling && distance <= within;
    }

    /** What the keep-away from magma cubes asks for this decision (F-25c6w). */
    enum Keep { NONE, AWAY, STAND }

    /**
     * The keep-away's decision, pure (F-25c6w): {@code holding}, a keep-away begun within the hold; {@code seen}, a cube after
     * the player seen within the hold's reach (16) while holding, or the start's (8) when not; {@code nearest}, its distance;
     * {@code lost}, the exchange weighed lost. In reach (3.5 or nearer) nothing: the fight rule meets it at once, so a stand
     * never latches against a cube that has come in. None seen: stand while held, else nothing (the hold ends three
     * seconds after one was last seen). Lost: away (or stand, its caller's, with no way off).
     */
    static Keep keep(boolean holding, boolean seen, double nearest, boolean lost) {
        if (!seen) return holding ? Keep.STAND : Keep.NONE;
        if (nearest <= CUBE_REACH) return Keep.NONE;
        if (!holding && nearest > 8.0) return Keep.NONE;
        return lost ? Keep.AWAY : Keep.NONE;
    }

    /** A magma cube nearer than this is fought, as an enderman is; one farther is not chased (F-25c6w). */
    static final double CUBE_REACH = 3.5;
}
