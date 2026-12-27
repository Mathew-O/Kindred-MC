package dev.kindred.fabric;

/**
 * F-25c6p9: whether a badly hurt player behind cover from a blaze seals itself in from a hoglin after it, from what it
 * knows: the open cells round its feet and head, the blocks it carries, and how far off the hoglin is. Otherwise it does
 * what it does for a hoglin. The climb two up was taken out after count 4 (the lead's fixed rule) and rests as a row of
 * its own.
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
    enum Way { SEAL, DEFEND }

    record Choice(Way way, String why) { }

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

    /**
     * The cells of the last seal a new seal begun where it was takes along as its own (F-25c6p16): those still standing, when
     * the new seal's feet are in the same column as the last one's (a step up or down allowed); none in another column or
     * with no last seal. A new seal kept only what it set itself: begun again while half open, it held one cell, and at its
     * end had nothing of its own to open at its feet.
     */
    static java.util.List<net.minecraft.util.math.BlockPos> carried(java.util.List<net.minecraft.util.math.BlockPos> last,
                                                                     net.minecraft.util.math.BlockPos lastFeet, net.minecraft.util.math.BlockPos feet,
                                                                     java.util.function.Predicate<net.minecraft.util.math.BlockPos> standing) {
        if (lastFeet == null || feet == null || last.isEmpty()) return java.util.List.of();
        if (lastFeet.getX() != feet.getX() || lastFeet.getZ() != feet.getZ() || Math.abs(lastFeet.getY() - feet.getY()) > 1) return java.util.List.of();
        return last.stream().filter(standing).toList();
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

    /** The seal if it has the blocks for every open cell and the hoglin's time is a quarter more than the seal's; else what it does for a hoglin. */
    static Choice choose(int cells, int blocks, double off) {
        long arrives = arrives(off), needs = (long) cells * SEAL_TICKS_EACH;
        if (cells > 0 && blocks >= cells && arrives >= needs * SEAL_ROOM) {
            return new Choice(Way.SEAL, String.format(java.util.Locale.ROOT, "%d cells, %d blocks, about %d ticks to set, the hoglin on it in about %d",
                    cells, blocks, needs, arrives));
        }
        String why = cells == 0 ? "nothing open to seal" : blocks < cells ? blocks + " blocks for " + cells + " cells"
                : "about " + needs + " ticks to seal, the hoglin on it in about " + arrives + ", too little room";
        return new Choice(Way.DEFEND, why);
    }
}
