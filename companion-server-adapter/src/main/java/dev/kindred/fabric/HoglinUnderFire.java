package dev.kindred.fabric;

/**
 * F-25c6p9: the way a badly hurt player behind cover from a blaze takes from a hoglin after it, from what it knows: the open
 * cells round its feet and head, the blocks it carries, how far off the hoglin is, and, two up, whether it has head room,
 * whether the blaze where it last saw it would see it there, and whether the hoglin leaves it time to get up.
 */
final class HoglinUnderFire {
    private HoglinUnderFire() { }

    /** How fast a hoglin closes on its target, in blocks a tick: its 0.3 speed at a chase's 1.0, about four blocks a second. */
    static final double HOGLIN_PACE = 0.2;
    /** How far off a hoglin strikes, centre to centre, with a margin: its attack box reaches a little past its own width. */
    static final double HOGLIN_STRIKE_OFF = 2.0;
    /** The ticks one block of a seal takes, placing and its acknowledgement: measured at 5 to 6 in the fixture's seal (F-25c6p9). */
    static final int SEAL_TICKS_EACH = 6;

    /** The seal is chosen only with the hoglin's time at least this much longer than the seal's: a block that will not go in leaves it half shut. */
    static final double SEAL_ROOM = 1.25;
    /** A climb chosen from a hoglin that has gained no height this long is not kept from a fight any more (F-25c6i5 again). */
    static final long CLIMB_STALL = 30;

    /** The fastest two-block climb measured in the fixture's plays (23 to 28 ticks over 16 climbs): up is offered only if the hoglin's time covers it. */
    static final long CLIMB_TICKS = 23;

    enum Way { SEAL, UP, DEFEND }

    record Choice(Way way, String why) { }

    /**
     * Whether a climb chosen from a hoglin (its way {@link Way#UP}) is still kept from being broken off to fight that hoglin:
     * only that hoglin, only while it gains (a block higher within {@link #CLIMB_STALL} ticks) with no hit taken on the way,
     * and never once it has reached its height, even if it is knocked off again.
     */
    static boolean climbHeld(boolean chosenUp, boolean sameHoglin, boolean reachedHeight, long sinceHigher, boolean hitOnTheWay) {
        return chosenUp && sameHoglin && !reachedHeight && sinceHigher < CLIMB_STALL && !hitOnTheWay;
    }

    /** A foot's block that takes longer than this to break is put back, its head's with it, rather than broken in the blaze's sight. */
    static final long OPEN_UNDER_FIRE = 40;

    enum Seen { OPEN_FOOT, RECLOSE }

    /**
     * The blaze seen during the look out through its opened head's cell: the foot's block is opened at once if it breaks
     * within {@link #OPEN_UNDER_FIRE} ticks; else the head's block goes back and the other side is opened after the next
     * quiet spell. Once only: put back before, it goes out whatever it sees.
     */
    static Seen onBlazeSeen(long footTicks, boolean reclosedBefore) {
        return reclosedBefore || footTicks <= OPEN_UNDER_FIRE ? Seen.OPEN_FOOT : Seen.RECLOSE;
    }

    /**
     * The side a seal opens by, from its own sides in order of preference (farthest from where it last saw the blaze
     * first): one other than the side it put back, else that side again (all its others natural wall): never none while it
     * has a side of its own, or it stays boxed.
     */
    static <T> T sideToOpen(java.util.List<T> preferred, T putBack) {
        for (T side : preferred) if (!side.equals(putBack)) return side;
        return preferred.isEmpty() ? null : preferred.getFirst();
    }

    /** The ticks a block of {@code hardness} takes to break at {@code speed}, as vanilla counts them: a third of the pace without the right tool. */
    static long breakTicks(float hardness, float speed, boolean harvestable) {
        if (hardness < 0) return Long.MAX_VALUE;
        if (hardness == 0) return 0;
        double perTick = speed / hardness / (harvestable ? 30.0 : 100.0);
        return perTick >= 1 ? 0 : (long) Math.ceil(1 / perTick);
    }

    /** The ticks until a hoglin {@code off} blocks across is on it. */
    static long arrives(double off) {
        return Math.round(Math.max(0, off - HOGLIN_STRIKE_OFF) / HOGLIN_PACE);
    }

    /**
     * {@code footing}: it stands on solid ground with head room two up, so a climb can start; {@code clear}: the hoglin is
     * beyond the campaign's near line and has not struck it this moment.
     */
    static Choice choose(int cells, int blocks, double off, boolean footing, boolean hidden, boolean clear) {
        long arrives = arrives(off), needs = (long) cells * SEAL_TICKS_EACH;
        boolean timeToGetUp = clear && arrives >= CLIMB_TICKS;
        boolean headRoom = footing;
        if (cells > 0 && blocks >= cells && arrives >= needs * SEAL_ROOM) {
            return new Choice(Way.SEAL, String.format(java.util.Locale.ROOT, "%d cells, %d blocks, about %d ticks to set, the hoglin on it in about %d",
                    cells, blocks, needs, arrives));
        }
        // Seen by the blaze two up is the smaller danger: it needs some 60 ticks from seeing a player to its first shot, and
        // the hoglin kills in one or two blows; defend climbed there anyway, only to be broken off halfway (count 1's run 35).
        if (blocks > 0 && headRoom && timeToGetUp) {
            String seal = cells == 0 ? "nothing open to seal" : blocks < cells ? blocks + " blocks for " + cells + " cells"
                    : "about " + needs + " ticks to seal, the hoglin on it in about " + arrives + ", too little room";
            return new Choice(Way.UP, seal + (hidden ? "; two up, the blaze where it last saw it cannot see it"
                    : "; two up, though the blaze where it last saw it would see it"));
        }
        String why = blocks == 0 ? "no blocks" : !headRoom ? "no footing or head room for a climb"
                : "the hoglin too near to get up in time (on it in about " + arrives + " ticks, a climb takes " + CLIMB_TICKS + " at the least)";
        return new Choice(Way.DEFEND, why);
    }
}
