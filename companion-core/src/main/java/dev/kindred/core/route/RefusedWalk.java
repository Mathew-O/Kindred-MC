package dev.kindred.core.route;

/**
 * In plain terms: a player told "no way from here" remembers it for a minute, but only about here.
 *
 * Technical: a walk that found no way, remembered with the place it was refused from (F-25c6n24): it says there is no way from about there, and
 * nothing of anywhere else. So it holds for a while and near that place only, and away from it the walk is to be asked again. A way made on from
 * there takes it along ({@link #goesOn}), for no longer: 8 up its own pillar the walk was asked again, and led back down.
 */
public final class RefusedWalk {
    /** How long a refusal holds, in ticks, and how far from where it was given, in blocks. */
    public static final int HOLDS = 1200, NEAR = 8;

    private Cell from;
    private long at;

    /** The walk refused from {@code feet} at {@code tick}; the latest one is what counts. */
    public void refused(Cell feet, long tick) {
        from = feet;
        at = tick;
    }

    /** Whether there is still taken to be no way by that walk from {@code feet}. */
    public boolean holds(Cell feet, long tick) {
        return from != null && tick - at <= HOLDS && off(feet) <= NEAR;
    }

    /** It goes on from there by a way it makes, now at {@code feet}: no way by a walk from here either, while that refusal holds. */
    public void goesOn(Cell feet, long tick) {
        if (holds(feet, tick)) from = feet;
    }

    /** How far {@code feet} is from where it was last refused; -1 when it never was. */
    public double off(Cell feet) {
        if (from == null) return -1;
        double x = feet.x() - from.x(), y = feet.y() - from.y(), z = feet.z() - from.z();
        return Math.sqrt(x * x + y * y + z * z);
    }
}
