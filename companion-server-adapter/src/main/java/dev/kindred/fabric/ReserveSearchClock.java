package dev.kindred.fabric;

/**
 * In plain terms: how long a player has spent looking for wood for its reserve, counting only the time it could actually
 * be looking. Daylight time under the open sky counts. Time spent on a climb up toward the trees that is still gaining
 * height does not count. A climb that has stopped gaining height does count, so a climb going nowhere is still bounded.
 *
 * Technical: F-25c4cr2, a child of F-25c4cr1. Pure: no Minecraft object. Before this, the bound counted every daylight
 * tick at which the reserve step was chosen, the climb included. On e40c10's 31102026, Kindred set its reserve aside
 * at Y=15, 47 blocks below the surface, after a 41-second climb from "depth 53 from its way in"; it had made no wood
 * search.
 *
 * {@link #credit} is called once a planning pass, with the ticks since the last pass at the reserve step (0 after a gap)
 * and what the player observes:
 * <ul>
 * <li>whether it is day;</li>
 * <li>whether it is below ground (the campaign's {@code underground}: no open sky over its head, below the surface of its
 * own column);</li>
 * <li>where it stands.</li>
 * </ul>
 *
 * A daylight tick is counted:
 * <ul>
 * <li>while it is up. Up means not below ground, or below ground but within {@value #BAND} blocks under where it last
 * had open sky and within {@value #BAND_REACH} of it. That is F-25c4ag's band, as for the hungry climb: on a hillside the
 * sky opens and closes over its head cell by cell.</li>
 * <li>below ground, once its climb has made no new best height for {@value #CLIMB_STALL} daylight ticks. The climb's own
 * headway is what bounds it: those {@value #CLIMB_STALL} ticks are not themselves counted.</li>
 * </ul>
 * The night counts toward neither.
 */
final class ReserveSearchClock {
    /** Daylight ticks below ground with no new best height before the time counts as search: a climb that stopped. */
    static final int CLIMB_STALL = 400;
    /** How far below where it last had open sky still counts as up, and within how far of it (F-25c4ag's band). */
    static final int BAND = 3, BAND_REACH = 32;

    private long counted;
    private long stalled;
    private int bestY = Integer.MIN_VALUE;
    private boolean up;
    private int upX, upY, upZ;
    private boolean counting;

    /** The descent's reserve over (its lava found, or the wood in hand): the next spell starts afresh. */
    void reset() {
        counted = 0;
        stalled = 0;
        bestY = Integer.MIN_VALUE;
        up = false;
        counting = false;
    }

    /** Daylight ticks counted as search so far. */
    long counted() {
        return counted;
    }

    /**
     * A pass at the reserve step, {@code ticks} after the last one: what it counts, given whether it is {@code day}, whether
     * it stands {@code below} ground, and where. Returns why counting began on this pass ("under the sky" or "its climb made
     * no height"), when a pass that counts follows one that did not, else null.
     */
    String credit(long ticks, boolean day, boolean below, int x, int y, int z) {
        if (!below) {
            up = true;
            upX = x;
            upY = y;
            upZ = z;
        }
        boolean inBand = up && y >= upY - BAND && (long) (x - upX) * (x - upX) + (long) (y - upY) * (y - upY) + (long) (z - upZ) * (z - upZ)
                <= (long) BAND_REACH * BAND_REACH;
        boolean higher = y > bestY;
        if (higher) {
            bestY = y;
            stalled = 0;
        }
        if (!day || ticks <= 0) return null;
        String why = null;
        if (!below || inBand) {
            why = "under the sky";
        } else if (!higher) {
            stalled += ticks;
            if (stalled > CLIMB_STALL) why = "its climb made no height in " + CLIMB_STALL + " ticks";
        }
        boolean was = counting;
        counting = why != null;
        if (!counting) return null;
        counted += ticks;
        return was ? null : why;
    }
}
