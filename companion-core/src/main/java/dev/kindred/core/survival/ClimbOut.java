package dev.kindred.core.survival;

/**
 * F-25c6j7: the climb up to a portal out of a pit with no step up. When the climb's staircase finds nothing to step onto on
 * any side (a trench its own gather and its move elsewhere dug along the floor), a block is placed on an open side beside
 * its feet, so the staircase has a step: at most {@link #MAX_TRIES} times for the same feet and portal, then one "cannot
 * climb out" line and the turn back to the walk and the leg's clock, never a loop. Only the step fill: no pillar (a pit that
 * boxes the player in is its own row). Pure and deterministic.
 *
 * <p>The block comes from what is not the trip's own first, then from the trip's own (cobblestone, cobbled deepslate,
 * netherrack) above what the trip still needs, and then, getting into the portal coming before the trip's stock, from the
 * trip's reserve itself: at most {@link #MAX_TRIES} blocks for one portal.
 */
public final class ClimbOut {
    /** Fills asked for the same feet and portal before it gives up; and the most it takes from the trip's reserve, a portal. */
    public static final int MAX_TRIES = 3;

    private long feet = Long.MIN_VALUE, portal = Long.MIN_VALUE;
    private int tries;
    private boolean saidGiveUp;
    /** Blocks taken from the trip's reserve for the current portal. */
    private int fromReserve;

    /** What to do for {@code feet} and {@code portal} (packed positions): a fill, the one give-up line, or nothing. */
    public enum Turn { WAY_OUT, GIVE_UP, NOTHING }

    /** The turn for these feet and this portal; new feet or a new portal start the count again (a new portal, the reserve's). */
    public Turn next(long feet, long portal) {
        if (portal != this.portal) fromReserve = 0;
        if (feet != this.feet || portal != this.portal) {
            this.feet = feet;
            this.portal = portal;
            tries = 0;
            saidGiveUp = false;
        }
        if (tries < MAX_TRIES) {
            tries++;
            return Turn.WAY_OUT;
        }
        if (!saidGiveUp) {
            saidGiveUp = true;
            return Turn.GIVE_UP;
        }
        return Turn.NOTHING;
    }

    /** Fills asked so far for the current feet and portal. */
    public int tries() { return tries; }

    /** Blocks taken from the trip's reserve for the current portal. */
    public int fromReserve() { return fromReserve; }

    /**
     * Whether a block may go into the fill: one that is not the trip's own always; one of the trip's own while it holds more
     * than the trip still needs; and below that, from the reserve, while fewer than {@link #MAX_TRIES} have been taken from it
     * for this portal.
     */
    public boolean mayFillWith(boolean tripBlock, int tripBlocksHeld, int tripBlocksNeeded) {
        return !tripBlock || tripBlocksHeld > tripBlocksNeeded || fromReserve < MAX_TRIES;
    }

    /** Whether a fill with one of the trip's own blocks, holding {@code held} of {@code needed}, dips into the reserve. */
    public static boolean dipsIntoReserve(boolean tripBlock, int tripBlocksHeld, int tripBlocksNeeded) {
        return tripBlock && tripBlocksHeld <= tripBlocksNeeded;
    }

    /** A fill was placed; {@code fromTheReserve} when its block came out of the trip's reserve. */
    public void filled(boolean fromTheReserve) {
        if (fromTheReserve) fromReserve++;
    }

    /** A box of cells, inclusive on every side. */
    public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(int x, int y, int z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }
    }

    /**
     * Whether the trench's open cell at (x, y, z) may be filled to climb out of it toward the portal: never a cell of the
     * portal's protected surround ({@code surround}: its blocks, frame and floor, and two more each way), never one of the
     * portal's own cells, never one the walk into the portal crosses ({@code approach}), each as packed positions.
     */
    public static boolean mayFill(int x, int y, int z, Box surround, java.util.Set<Long> portalCells, java.util.Set<Long> approach) {
        long cell = pack(x, y, z);
        if (surround != null && surround.contains(x, y, z)) return false;
        return !portalCells.contains(cell) && !approach.contains(cell);
    }

    /** As {@code BlockPos.asLong}: x 26 bits, z 26 bits, y 12 bits. */
    public static long pack(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (long) y & 0xFFFL;
    }
}
