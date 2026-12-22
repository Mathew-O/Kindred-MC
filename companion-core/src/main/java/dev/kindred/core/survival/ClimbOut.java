package dev.kindred.core.survival;

/**
 * F-25c6j5b: the climb up to a portal out of a pit it cannot stair out of. When the climb's staircase has no step up (a pit
 * whose sides it dug away, as #733's spare-stone fallback leaves one), the campaign's own way out of a hole is asked
 * ({@code wayUp}: its climb, then a pillar), at most {@link #MAX_TRIES} times for the same feet and portal; after that one
 * "cannot climb out" line and the climb gives the turn back, never a loop. The pillar spends no block the trip has
 * reserved: blocks that are not the trip's (dirt, stone and its kinds) first, and the trip's own (cobblestone, cobbled
 * deepslate, netherrack) only beyond what the trip still needs.
 */
public final class ClimbOut {
    /** Ways out asked for the same feet and portal before it gives up. */
    public static final int MAX_TRIES = 3;

    private long feet = Long.MIN_VALUE, portal = Long.MIN_VALUE;
    private int tries;
    private boolean saidGiveUp;

    /** What to do for {@code feet} and {@code portal} (packed positions): a way out, the one give-up line, or nothing. */
    public enum Turn { WAY_OUT, GIVE_UP, NOTHING }

    /** The turn for these feet and this portal; new feet or a new portal start the count again. */
    public Turn next(long feet, long portal) {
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

    /** Ways out asked so far for the current feet and portal. */
    public int tries() { return tries; }

    /** A box of cells, inclusive on every side. */
    public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public boolean contains(int x, int y, int z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }
    }

    /**
     * Whether the trench's open cell at (x, y, z) may be filled to climb out of it toward the portal (F-25c6j5c): never a
     * cell of the portal's protected surround ({@code surround}: its blocks, frame and floor, and two more each way), never one
     * of the portal's own cells, never one the walk into the portal crosses ({@code approach}), each as packed positions.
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

    /**
     * Whether a block may go into the pillar: one that is not the trip's own always; one of the trip's own ({@code tripBlock})
     * only while it holds more of them than the trip still needs.
     */
    public static boolean mayPillarWith(boolean tripBlock, int tripBlocksHeld, int tripBlocksNeeded) {
        return !tripBlock || tripBlocksHeld > tripBlocksNeeded;
    }
}
