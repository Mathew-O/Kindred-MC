package dev.kindred.fabric;

/**
 * In plain terms: how long a hungry player holds at its portal to the Nether for food before it goes through anyway: on
 * the trip's own clocks, with a climb that gains no height counted as no step toward food at all.
 *
 * Technical: F-25c6j1. The clocks of {@code StrongholdLeg}'s crossing hold, with no Minecraft types. It gives up with none
 * got in {@code stall} ticks of the hold, or no step toward food for {@code idle} ticks. A hunt, a fish or a look counts
 * as a step; a climb counts only while it gains height: the ticks spent in climb steps since the hold's highest Y last
 * rose are counted, paused through a hunt, a fish or a look and cleared only by a gain, and at {@code idle} of them it
 * gives up (sealed in obsidian, the climb out stepped to the wall and back for the whole watch at one height, and never
 * gave up). So one climb step up top after a hunt there is not a climb that gained nothing, and no-gain climbs between
 * looks still add up (the lead's rule).
 */
final class CrossingHold {
    /** The kind of step the hold took on a pass. */
    enum Step { CLIMB, OTHER, NONE }

    private final long stall, idle;
    private long since = -1, idleSince = -1, lastPass = -1, climbing;
    private int topY, skyY = Integer.MIN_VALUE;

    CrossingHold(long stall, long idle) {
        this.stall = stall;
        this.idle = idle;
    }

    /** Whether a hold is on. */
    boolean held() { return since >= 0; }

    /** The hold over: fed, out of the Overworld or not going through. */
    void reset() {
        since = -1;
        idleSince = -1;
        lastPass = -1;
        climbing = 0;
        skyY = Integer.MIN_VALUE;
    }

    /** Its feet at {@code y} under the open sky in this hold (F-25c6j4): the highest such is where it was up. */
    void sky(int y) { skyY = Math.max(skyY, y); }

    /** The highest Y it stood at under the open sky in this hold, or {@link Integer#MIN_VALUE} if none yet. */
    int skyY() { return skyY; }

    /** The highest Y its feet reached in this hold. */
    int topY() { return topY; }

    /** A pass of the hold at tick {@code now}, its feet at {@code y}, taking {@code step}: why it gives up, or null to hold on. */
    String pass(long now, int y, Step step) {
        if (since < 0) {
            since = now;
            idleSince = -1;
            lastPass = now;
            climbing = 0;
            topY = y;
        }
        if (step == Step.CLIMB) climbing += now - lastPass;
        lastPass = now;
        if (y > topY) {
            topY = y;
            climbing = 0;
        }
        if (now - since > stall) return "none got in " + stall + " ticks";
        if (step == Step.CLIMB && climbing >= idle) return "climb: " + climbing + " climbing ticks without gain (highest Y " + topY + ")";
        if (step == Step.NONE) {
            if (idleSince < 0) idleSince = now;
        } else {
            idleSince = -1;
        }
        if (idleSince >= 0 && now - idleSince > idle) return "no step toward food in " + idle + " ticks";
        return null;
    }

    /**
     * Whether a planned look goes below {@code anchorY} (F-25c6j4): by its end, as the hurt spell judges it ({@code held}
     * false), or, while the crossing is held, by the lowest node on its path too. A path down its own stair and up again
     * elsewhere ends level, but going down the stair is going down (the Lookout case: "Explore west", its plan ending at
     * the top, walked it from 48 to 52 down its stair).
     */
    static boolean lookBelow(int endY, int lowestY, int anchorY, boolean held) {
        return endY < anchorY || held && lowestY < anchorY;
    }
}
