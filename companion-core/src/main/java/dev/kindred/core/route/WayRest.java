package dev.kindred.core.route;

/**
 * In plain terms: a player that found no walk to any way it knows down to its portal asks again later, not never. From a hole it could walk nowhere at all, so what it found there says
 * nothing of the way.
 *
 * Technical: pure (F-25c6k53). From {@value #SMALL} cells of ground or fewer, asked again {@value #AWAY} blocks from there and no sooner than {@value #SOON} ticks on, both, or two ends of
 * one pit would ask by turns; from more, or where the search ran out, {@value #LATER} ticks on, or {@value #SOON} where the way's far end lay too far off to be looked for: only its
 * cells in the rock were, which over open land nearly always runs out.
 */
public final class WayRest {
    public static final int SMALL = 400, AWAY = 8, SOON = 1_200, LATER = 6_000;

    private Cell from;
    private long notBefore = Long.MIN_VALUE;

    /** No whole walk from {@code feet}, whose search had seen {@code cells} of ground: whether that was a small ground. {@code far}: a far end was looked for. */
    public boolean refused(Cell feet, int cells, boolean far, long tick) {
        boolean small = cells <= SMALL;
        from = small ? feet : null;
        notBefore = tick + (small || !far ? SOON : LATER);
        return small;
    }

    public boolean mayAsk(Cell feet, long tick) { return tick >= notBefore && (from == null || from.squaredDistance(feet) >= AWAY * AWAY); }

    /** By its portal again, or another portal: asked at once. */
    public void over() {
        from = null;
        notBefore = Long.MIN_VALUE;
    }
}
