package dev.kindred.fabric;

/**
 * In plain terms: whether a player is too worn down to go for a blaze, counting what the fire still on it will take, and
 * when it is well enough again.
 *
 * Technical: F-25c4fh. A fire takes a health each {@value #TICKS_A_HEALTH} ticks, whatever the armour, so one fireball that
 * shows as three costs seven or eight. Of the third fortress batch's 11 blaze fights begun with under {@value #BEGIN}, one
 * was won and eight broken off hurt or died in; of the nine begun with 12 to 16, six were won. Pure: the campaign reads the
 * player and passes the facts.
 */
final class BlazeWorn {
    /** Counted health a blaze fight is begun with, at the least. */
    static final float BEGIN = 12;
    /** Counted health under which a blaze fight is broken off. */
    static final float BREAK = 6;
    /** Counted health at which it goes for a blaze again; {@link PortalRunCampaign#HURT_SPELL_END}, with the fire counted. */
    static final float WELL = PortalRunCampaign.HURT_SPELL_END;
    static final int TICKS_A_HEALTH = 20;
    /** This long healing with no gain, in ticks, it goes on as it did before the rule. */
    static final int NO_GAIN = 600;
    /** With nothing to get behind it fights, and is not asked again for this long. */
    static final int NEITHER_FOR = 200;
    /** With a block in hand, this long on end in the blaze's sight with no cover found before it fights: as long as a refused cell is passed over. */
    static final int OPEN_FOR = 40;
    /** A blow's reach, feet to feet: a blaze this near is struck, not hidden from. */
    static final double REACH = 2.8;

    private BlazeWorn() { }

    /** Its health less what the fire on it will take, rounded up as the meal while alight rounds it (F-25c6n5a); nothing with fire resistance. */
    static float counted(float health, int fireTicks, boolean fireproof) {
        return fireproof ? health : health - (Math.max(0, fireTicks) + TICKS_A_HEALTH - 1) / TICKS_A_HEALTH;
    }

    /**
     * Whether it hides and heals rather than begin on a blaze it sees: under {@link #BEGIN}. One in reach is struck instead
     * ({@link #strikes}).
     */
    static boolean begins(float counted, boolean blazeSeen, boolean blazeInReach, boolean canHeal, boolean fireproof) {
        return !fireproof && blazeSeen && counted < BEGIN && !strikes(counted, blazeInReach, canHeal);
    }

    /** Whether a blaze fight under way is broken off for the fire to come, where its health as it stands would not end it. */
    static boolean breaksOff(float counted, boolean blazeInReach) {
        return counted < BREAK && !blazeInReach;
    }

    /** With this many ticks of a meal left or fewer it is eaten up, seen or not: no more than ten in its sight, with the tick or two to the next step. */
    static final int MEAL_ENDS_IN = 8;

    /** Whether a meal under way, {@code left} ticks of it to come, is broken off once a blaze sees the player: eaten on to its end, one took 33 ticks in its sight. */
    static boolean mealBreaksOff(boolean worn, int left) {
        return worn && left > MEAL_ENDS_IN;
    }

    /** A cell with fire, lava or magma in it. */
    interface Burns { boolean at(int x, int y, int z); }

    /** Nothing that burns under its feet, at them or at its head half a block and a block on, the way it is moving; standing still it steps into none (from F-25c6i3e). */
    static boolean wayClear(double x, double y, double z, double vx, double vz, Burns burns) {
        double speed = Math.hypot(vx, vz);
        if (speed < 0.01) return true;
        int feet = (int) Math.floor(y + 0.2);
        for (double on : new double[]{0.6, 1.1}) {
            int cx = (int) Math.floor(x + vx / speed * on), cz = (int) Math.floor(z + vz / speed * on);
            if (burns.at(cx, feet - 1, cz) || burns.at(cx, feet, cz) || burns.at(cx, feet + 1, cz)) return false;
        }
        return true;
    }

    /**
     * Whether a rest in the healing spell ends now: a blaze sees it, and the goal's latest step is one that does something about it.
     * Before, the rest ran out its second in the blaze's sight.
     */
    static boolean endsRest(boolean worn, boolean blazeInSight, String latest, String runningSkill, String running) {
        return worn && blazeInSight && latest != null && "native_wait".equals(runningSkill) && BlazeWalkStop.blazeAway(running)
                && (latest.startsWith("Take cover from blaze") || latest.startsWith(BlazeWalkStop.WITHDRAW) || latest.startsWith("Back off from blaze") || latest.startsWith("Fight blaze"));
    }

    /** Whether the blaze in reach is struck now, the healing left for it. Not by a player that can't heal: that one hides first (F-25c6i3f4). */
    static boolean strikes(float counted, boolean blazeInReach, boolean canHeal) {
        return blazeInReach && canHeal && counted >= BREAK;
    }
}
