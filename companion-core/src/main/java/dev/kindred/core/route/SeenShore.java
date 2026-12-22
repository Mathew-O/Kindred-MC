package dev.kindred.core.route;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

/**
 * The shore a player afloat has seen, and the one it swims for (F-25c4ec). Afloat in water wider than its search for dry
 * ground reaches, with no dry ground it stood on to swim back to, it looks out over the water; the stands it sees are
 * handed in, and the nearest it can climb onto from a swim is the one it swims for. A stand whose feet are more than one
 * over the water's top cell is a step too high to climb onto from a swim (a cliff's top, or a rim one over the water as
 * F-25c4dz's first basin had), and is passed over.
 *
 * As {@link DryMemory}'s swim back: a swim for a stand that set out from no nearer than the last one for it, or that did not
 * get there, gives that stand up, so that it cannot loop; at most {@value #GIVEN_UP} stands are kept given up, the oldest
 * forgotten first. Everything is forgotten when it stands dry again, and at a death or a respawn. Its own sight only: the
 * stands handed in are what its eyes reached, nothing else is read.
 */
public final class SeenShore {
    /** How many stands given up are kept. */
    static final int GIVEN_UP = 16;

    private final ArrayDeque<Cell> givenUp = new ArrayDeque<>();
    private Cell target;
    private long from = -1;

    /** Whether a stand with its feet at {@code standY} can be climbed onto from a swim at the water's top cell {@code waterTopY}. */
    public static boolean climbable(int standY, int waterTopY) {
        return standY <= waterTopY + 1;
    }

    /**
     * The stand to swim for from {@code feet}, of those {@code seen}, or empty: the nearest climbable one from the water's top
     * cell {@code waterTopY}, not given up. The one it last set out for, asked again from no nearer than it set out, is given
     * up here, and the next nearest is offered.
     */
    public Optional<Cell> choose(Collection<Cell> seen, Cell feet, int waterTopY) {
        Objects.requireNonNull(seen, "seen");
        Objects.requireNonNull(feet, "feet");
        if (target != null && from >= 0 && seen.contains(target) && squared(target, feet) >= from) giveUp(target);
        Cell best = null;
        long bestFar = Long.MAX_VALUE;
        for (Cell stand : seen) {
            if (stand == null || !climbable(stand.y(), waterTopY) || givenUp.contains(stand)) continue;
            long far = squared(stand, feet);
            if (far < bestFar) {
                best = stand;
                bestFar = far;
            }
        }
        return Optional.ofNullable(best);
    }

    /** A swim for {@code stand} dispatched from {@code feet}: the next one for it must set out nearer. */
    public void setOut(Cell stand, Cell feet) {
        Objects.requireNonNull(stand, "stand");
        Objects.requireNonNull(feet, "feet");
        if (!stand.equals(target)) target = stand;
        from = squared(stand, feet);
    }

    /** The swim for the stand it last set out for did not get there: that stand given up. */
    public void swimFailed() {
        if (target != null) giveUp(target);
    }

    /** It stands dry, or it died or respawned: nothing given up, nothing set out for. */
    public void forget() {
        givenUp.clear();
        target = null;
        from = -1;
    }

    /** The stand it last set out for, if any (for logs and fixtures). */
    public Optional<Cell> target() {
        return Optional.ofNullable(target);
    }

    private void giveUp(Cell stand) {
        if (!givenUp.contains(stand)) {
            if (givenUp.size() >= GIVEN_UP) givenUp.removeFirst();
            givenUp.addLast(stand);
        }
        if (stand.equals(target)) {
            target = null;
            from = -1;
        }
    }

    private static long squared(Cell a, Cell b) {
        long dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return dx * dx + dy * dy + dz * dz;
    }
}
