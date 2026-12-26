package dev.kindred.core.construction;

import java.util.Objects;

/**
 * In plain terms (F-22c201): what a builder remembers of its last walks over to place a block, to catch it walking to and
 * fro between two spots. It is told only when a walk to place ends, with that walk's own block and spot, never when it is
 * merely asked for its next step: the runtime asks in mid-walk, and an ask past the middle, naming the other block, once
 * moved the record on, so that the check never fired on arrival and a cabin was left with 1,396 walks between two spots.
 *
 * Technical: F-22c10's guard, its record moved here. Planned again for the block it walked over for two walks ago, while
 * standing at the spot it walked to for the one between, it places that one from where it stands ({@link #between}).
 * {@code S} is the step the walk was planned as. Pure.
 */
public final class PlaceWalks<S> {
    private Pos lastTo, before, lastStance;
    private S lastStep;

    /**
     * A walk to place {@code target} from {@code stance} ended, planned as {@code step}. Its block becomes the last walked
     * for; the one before it moves back only when this is another block. The same block walked for again from another spot
     * renews the spot: kept, the record named a spot it had since left.
     */
    public void walked(Pos target, Pos stance, S step) {
        Objects.requireNonNull(target);
        Objects.requireNonNull(stance);
        Objects.requireNonNull(step);
        if (!target.equals(lastTo)) before = lastTo;
        lastTo = target;
        lastStance = stance;
        lastStep = step;
    }

    /**
     * Planned for {@code target} while standing at {@code standing}: the step last walked for, to be placed from here, when
     * {@code target} is the block walked for before that one and it stands where that walk ended. Else null.
     */
    public S between(Pos target, Pos standing) {
        if (before == null || lastStep == null || !before.equals(target) || !standing.equals(lastStance)) return null;
        return lastStep;
    }

    /** Whether {@code target} is the block walked for before the last walk's: a walk for it now is a walk back. */
    public boolean walkedBefore(Pos target) {
        return before != null && before.equals(target);
    }

    /** Forgotten: after a placement from the record, or a build begun again. */
    public void clear() {
        lastTo = before = lastStance = null;
        lastStep = null;
    }
}
