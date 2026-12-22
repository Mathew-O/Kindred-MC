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
    /** Fills placed, and fills refused, for the same feet and portal before it gives up; the most taken from the reserve a portal. */
    public static final int MAX_TRIES = 3;
    /** Fills handed out for the same feet and portal, placed, refused or never begun, before it gives up. */
    public static final int MAX_GIVEN = 2 * MAX_TRIES;

    private long feet = Long.MIN_VALUE, portal = Long.MIN_VALUE;
    private int placed, refused, given;
    private boolean saidGiveUp;
    /** Blocks taken from the trip's reserve for the current portal. */
    private int fromReserve;
    private final java.util.List<String> refusals = new java.util.ArrayList<>();

    /** What to do for {@code feet} and {@code portal} (packed positions): a fill, the one give-up line, or nothing. */
    public enum Turn { WAY_OUT, GIVE_UP, NOTHING }

    /**
     * The turn for these feet and this portal; new feet or a new portal start the count again (a new portal, the reserve's).
     * A fill while fewer than {@link #MAX_TRIES} were placed, fewer than {@link #MAX_TRIES} refused, and fewer than
     * {@link #MAX_GIVEN} handed out here; then the one give-up, then nothing: never a loop.
     */
    public Turn next(long feet, long portal) {
        if (portal != this.portal) fromReserve = 0;
        if (feet != this.feet || portal != this.portal) {
            this.feet = feet;
            this.portal = portal;
            placed = refused = given = 0;
            refusals.clear();
            saidGiveUp = false;
        }
        if (placed < MAX_TRIES && refused < MAX_TRIES && given < MAX_GIVEN) return Turn.WAY_OUT;
        if (!saidGiveUp) {
            saidGiveUp = true;
            return Turn.GIVE_UP;
        }
        return Turn.NOTHING;
    }

    /** A fill's task begun (its outcome to come): a decision that returns the fill while another task runs spends nothing. */
    public void given() { given++; }

    /** A fill placed; {@code fromTheReserve} when its block came out of the trip's reserve: a try, and then a dip. */
    public void placed(boolean fromTheReserve) {
        placed++;
        if (fromTheReserve) fromReserve++;
    }

    /** A fill refused, before it was handed out or where it was to go, and why: no try, no dip, but its own count. */
    public void refused(String why) {
        refused++;
        refusals.add(why);
    }

    /** Fills placed here so far (the tries). */
    public int tries() { return placed; }

    /** Fills refused here so far. */
    public int refusedCount() { return refused; }

    /** Why each fill here was refused, in order. */
    public java.util.List<String> refusals() { return java.util.List.copyOf(refusals); }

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

    /**
     * A cell beside its feet that might take the fill: open at its height and over it, allowed by {@link #mayFill}, its
     * support (the block under it, what the fill is placed against) solid now, and that support the target of a break in
     * flight or not.
     */
    public record Candidate(boolean open, boolean allowed, boolean supportSolid, boolean supportBreaking, boolean setAside) {
        /** As before, the cell not set aside (a choice with nothing set aside is as it was). */
        public Candidate(boolean open, boolean allowed, boolean supportSolid, boolean supportBreaking) {
            this(open, allowed, supportSolid, supportBreaking, false);
        }

        /**
         * Whether the fill may go here: open, allowed, on a support that is solid and not being dug out, and not a cell the
         * campaign has set aside (a fill refused there where it was to go): the choice moves to the next open side.
         */
        public boolean takes() { return open && allowed && supportSolid && !supportBreaking && !setAside; }
    }

    /** The first candidate that takes the fill, or -1 for none. */
    public static int choose(java.util.List<Candidate> candidates) {
        for (int i = 0; i < candidates.size(); i++) if (candidates.get(i).takes()) return i;
        return -1;
    }

    /** Where a fill goes: the side cell {@code index}, or the cell under it ({@code deeper}). */
    public record Choice(int index, boolean deeper) { }

    /**
     * A side cell that takes the fill first; with none, the cell under a side cell that is open and allowed and lacks only
     * its support, when that cell under it takes a fill itself (its own support solid, not the break in flight): one level
     * deeper only, never a chain. {@code under} is each side's cell under it, in the same order. Null for none.
     */
    public static Choice chooseWithSupport(java.util.List<Candidate> sides, java.util.List<Candidate> under) {
        int side = choose(sides);
        if (side >= 0) return new Choice(side, false);
        for (int i = 0; i < sides.size(); i++) {
            Candidate s = sides.get(i);
            if (s.open() && s.allowed() && !s.supportSolid() && under.get(i).takes()) return new Choice(i, true);
        }
        return null;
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
