package dev.kindred.core.route;

/**
 * In plain terms: a player on its way to a far place keeps to the way it has begun. It walks, and only when that walk has ended or
 * gone nowhere for a while does it dig or bridge its way; and then it keeps at that until it gets nearer or gives it up.
 *
 * Technical: F-35c2. The walk to a portal and the way made to it were chosen between at every ask, by whether the portal was
 * nearer than at the last one; but it is asked many times while one walk runs, so the two took turns whatever the walk did, and
 * where they lead opposite ways a player went to and fro (505 Sol, 89 minutes in one pool). Here a walk is judged when it ends,
 * or after {@link #WALK_NO_NEARER} ticks without coming nearer, and a made way after {@link #MADE_NO_NEARER} or when a step of
 * it fails. Nearer is against the nearest it has been at all, so a walk back into the pool it was just helped out of gains nothing.
 * Asks further apart than {@link #PASS} had something else between them, a swim ashore say: that time is left out, and the way and
 * what was found of it stay. It is never for good: a gain, {@link #MADE_NO_NEARER} ticks at a made way, {@link #FORGET} ticks at
 * something else, and {@link #reset} (another place, a death) each let the walk be judged afresh.
 */
public final class KeptWay {
    /** What to ask for. */
    public enum Way { WALK, MAKE }

    /** Ticks a walk under way may come no nearer before a way is made instead. */
    public static final int WALK_NO_NEARER = 200;
    /** Ticks a made way may come no nearer before the walk is asked for again. */
    public static final int MADE_NO_NEARER = 600;
    /** Asks further apart than this had something else between them. */
    static final int PASS = 100;
    /** And further apart than this, it is another try. */
    static final int FORGET = 1_200;
    /** Nearer counts from this many blocks. */
    static final double NEARER = 2;

    private Way way;
    /** The nearest it has been, and that as this way was begun. */
    private double nearest = Double.MAX_VALUE, from;
    private long since, last = Long.MIN_VALUE / 2;
    /** Whether a step of this way is running, whether one has ended, whether the way itself has, and whether the last ask began it. */
    private boolean running, stepDone, ended, begun;
    /** Climbed out from where neither was found: the made way first (F-35c3). */
    private boolean makeFirst;

    /** Which way at tick {@code now}, the place {@code off} away. */
    public Way ask(long now, double off) {
        long gap = now - last;
        last = now;
        begun = false;
        if (makeFirst) { // However long the climb was, and nearer counts from up here: farther off than the bottom, it was never beaten.
            makeFirst = false;
            nearest = off;
            return begin(Way.MAKE, now);
        }
        if (way == null || gap > FORGET && !running) {
            nearest = off;
            return begin(Way.WALK, now);
        }
        if (gap > PASS && !running) since += gap;
        if (off <= nearest - NEARER) {
            nearest = off;
            since = now;
        }
        if (way == Way.WALK) {
            // A walk that got it nearer is followed by its next leg; one that did not, by a way made.
            if (ended) return begin(nearest <= from - NEARER ? Way.WALK : Way.MAKE, now);
            return now - since >= WALK_NO_NEARER ? begin(Way.MAKE, now) : Way.WALK;
        }
        if (ended) return begin(Way.WALK, now);
        if (now - since < MADE_NO_NEARER) return Way.MAKE;
        // Long enough at it: the walk has its chance again, and nearer counts from here.
        nearest = off;
        return begin(Way.WALK, now);
    }

    private Way begin(Way next, long now) {
        way = next;
        from = nearest;
        since = now;
        running = stepDone = ended = false;
        begun = true;
        return next;
    }

    /** A step of {@code which} was set out on. */
    public void started(Way which) { running = which == way; }

    /**
     * A step of {@code which} ended, or was refused before it set out. A walk is over with it, and judged at the next ask. A made
     * way goes on step by step: only a step that did not go ends it. A step of the way before this one says nothing.
     */
    public void ended(Way which, boolean completed) {
        if (which != way) return;
        running = false;
        stepDone = true;
        if (way == Way.WALK || !completed) ended = true;
    }

    /** It has climbed out from where neither way was found (F-35c3): a way made from up there is asked for first, since the walk leads back down. */
    public void climbed() { makeFirst = true; }

    /** Something else was set out on, a fight say, or that step was cut short for it: no verdict on the way. */
    public void cutShort() { running = false; }

    /** Whether a step of this way is running. */
    public boolean running() { return running; }

    /** Whether the last ask began this way. */
    public boolean begun() { return begun; }

    /** Whether a step of this way has ended since it was begun. */
    public boolean stepDone() { return stepDone; }

    /** Forget it: another place, a death, beside it, or something else begun toward it. The next ask is for a walk. */
    public void reset() {
        way = null;
        nearest = Double.MAX_VALUE;
        running = stepDone = ended = begun = makeFirst = false;
        last = Long.MIN_VALUE / 2;
    }
}
