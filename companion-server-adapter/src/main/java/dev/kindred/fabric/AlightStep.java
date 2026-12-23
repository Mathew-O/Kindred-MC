package dev.kindred.fabric;

import java.util.List;

/**
 * Which of its steps against a ranged shooter the hazard interrupt leaves alone while the player burns and nothing worse (F-25c6i3e).
 *
 * Burning has no step of its own: a step aside puts out nothing (F-25c6n5), so a step called off for it left the player standing in the
 * open. In seven of the thirteen blaze deaths of the third fortress batch the player had broken off, and its cover, its rest behind it
 * or its walk out of the blaze's sight was called off 3 to 54 times in its last eight seconds. Anything but its own burning still
 * calls them off: the caller asks for that, and for fire or lava on the way of a walk.
 */
final class AlightStep {
    /** Cover going down and the holds behind it, by how their labels begin; never cover from a creeper, whose blast is not waited out alight. */
    static final List<String> COVER_OR_HOLD = List.of("Take cover from", "Keep behind cover from", "Rest behind cover from", "Out of the blaze's sight");
    /** The walk out of a blaze's sight. */
    static final List<String> WALK_OUT = List.of("Withdraw out of the blaze's sight");
    /** How long a shooter counts as seen, in ticks: behind its own block it no longer sees the blaze, just as the block works. */
    static final int SEEN_WITHIN = 40;
    /** How often it looks for a shooter during such a step when it does not burn. */
    static final int LOOK_EVERY = 5;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private long seenAt = NEVER;
    /** A step was kept while this fire burned: it is not given up part-way for the shooter having been out of sight too long. */
    private boolean keptThisFire;
    private String told = "";

    static boolean coverOrHold(String label) {
        return label != null && !label.startsWith("Take cover from creeper") && COVER_OR_HOLD.stream().anyMatch(label::startsWith);
    }

    static boolean walkOut(String label) { return label != null && WALK_OUT.stream().anyMatch(label::startsWith); }

    static boolean concerns(String label) { return coverOrHold(label) || walkOut(label); }

    void saw(long now) { seenAt = now; }

    /** Its fire is out: the next one is asked afresh. */
    void fireOut() { keptThisFire = false; told = ""; }

    /** Dead: what it saw before is not seen after. */
    void died() { seenAt = NEVER; fireOut(); }

    /**
     * Whether that step goes on through its burning: alight and nothing worse, a ranged shooter seen lately (or a step kept already in
     * this fire), and for a walk, no fire or lava where it steps next.
     */
    boolean keeps(String label, boolean alightOnly, boolean wayClear, long now) {
        if (!alightOnly || !concerns(label) || walkOut(label) && !wayClear) return false;
        if (!keptThisFire && now - seenAt > SEEN_WITHIN) return false;
        keptThisFire = true;
        return true;
    }

    /** Whether the kept step is to be said: once a fire for each step. */
    boolean tell(String label) {
        if (told.contains("[" + label + "]")) return false;
        told += "[" + label + "]";
        return true;
    }

    long sinceSeen(long now) { return now - seenAt; }

    /** A cell with fire or lava in it. */
    interface Burns { boolean at(int x, int y, int z); }

    /**
     * No fire or lava in the cells its body goes into next, at its feet and its head: looked for half a block and a block on, the way it is
     * moving. Standing still it steps into none, and its own cell is the caller's to ask.
     */
    static boolean wayClear(double x, double y, double z, double vx, double vz, Burns burns) {
        double speed = Math.hypot(vx, vz);
        if (speed < 0.01) return true;
        int feet = (int) Math.floor(y + 0.2);
        for (double on : new double[]{0.6, 1.1}) {
            int cx = (int) Math.floor(x + vx / speed * on), cz = (int) Math.floor(z + vz / speed * on);
            if (burns.at(cx, feet, cz) || burns.at(cx, feet + 1, cz)) return false;
        }
        return true;
    }
}
