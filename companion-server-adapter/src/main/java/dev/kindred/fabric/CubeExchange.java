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
