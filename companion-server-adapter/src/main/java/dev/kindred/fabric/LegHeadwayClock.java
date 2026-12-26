package dev.kindred.fabric;

/**
 * In plain terms: on the way to the End, how long the step under way has gone without getting any nearer (F-25c6k3).
 * The campaign's watchdog is off for the whole leg; this is the leg's own. A step with somewhere to get to says on every
 * pass what it is getting to and how far off it is; time spent working at it with no new best distance is time stuck.
 *
 * Technical: F-25c6k3 (slices a, b and e). Pure: no Minecraft object. {@link #pass} is called once a planning pass with
 * the step's key (what it is getting to, in which dimension: the walk to a portal keeps one key on both sides of the
 * near walk's reach, so crossing it neither starts a second clock nor resets this one), its distance, and whether it is
 * waiting; {@link #elapsed} credits the game time since the last pass to what that pass was doing. Time is credited to
 * the clock only while the last pass was working at the step and nothing else ran in between ({@link #elsewhere}): a
 * task of the runtime's own (eating, a fight under the arbiter) or another step of the plan (gathering for the way,
 * the follow-up gates) pauses it, never resets it. A wait (in the portal, dug in for the night, a passive step) is
 * timed apart, for the log only.
 */
final class LegHeadwayClock {
    /** How much nearer than its best a step must get for headway: a new best at least this far below the last one. */
    static final double HEADWAY = 0.5;

    private String key;
    private double best = Double.MAX_VALUE;
    private long worked;
    private long waited;
    private boolean waitLogged;
    private boolean working;
    private boolean waiting;
    private boolean elsewhere;
    /** A spell was counted at this key and no headway made since: one spell a stall (slice e). */
    private boolean spent;
    private boolean spentLogged;
    /** The further moves elsewhere this stall has had since its spell (F-25c4fu). */
    private int movesAgain;
    /** On one of those moves: still stuck time, though not time at the step (F-25c4fu). */
    private boolean moving;

    /**
     * A pass at the step {@code key}, {@code off} from what it is getting to: a new key starts afresh, and a new best at
     * least {@link #HEADWAY} below the last is headway, the clock back to 0. A wait never moves the best. A null key is
     * a pass with no such step (another step of the plan): it pauses the clock, which keeps its key and best.
     */
    void pass(String key, double off, boolean waiting) {
        this.elsewhere = false;
        this.moving = false;
        if (key == null) {
            this.working = false;
            this.waiting = false;
            return;
        }
        if (!key.equals(this.key)) {
            this.key = key;
            this.best = off;
            this.worked = 0;
            this.waited = 0;
            this.waitLogged = false;
            this.spent = false;
            this.spentLogged = false;
            this.movesAgain = 0;
        } else if (!waiting && off <= best - HEADWAY) {
            this.best = off;
            this.worked = 0;
            this.spent = false;
            this.spentLogged = false;
            this.movesAgain = 0;
        }
        this.working = !waiting;
        this.waiting = waiting;
    }

    /**
     * The game time since the last pass, credited to what that pass was doing unless something else ran meanwhile. Returns
     * the ticks of it worked at a step spent by its spell (slice e): latched time, which is still stuck time.
     */
    long elapsed(long ticks) {
        if (ticks <= 0 || elsewhere) return 0;
        if (moving) return ticks;
        if (working) worked += ticks;
        else if (waiting) waited += ticks;
        return working && spent ? ticks : 0;
    }

    /** Something other than the step ran since the last pass (the runtime's own task, a fight): that time is not the step's. */
    void elsewhere() {
        elsewhere = true;
    }

    /** The step has gone {@code bound} ticks of work with no headway, and no spell has been counted on this stall. */
    boolean spell(long bound) {
        return working && !spent && worked > bound;
    }

    /** A spell was counted: the clock starts again from where it stands. */
    void spellCounted(double off) {
        worked = 0;
        best = off;
    }

    /**
     * A spell was counted at a step whose spell is one a stall (slice e: the travel to the stronghold, the dig down to
     * it): the clock starts again from where it stands, and no further spell is counted at this key until headway.
     */
    void spellCountedOnce(double off) {
        // The stall's best is kept, never put back to where it stands now (F-25c6k3e1): reset to a worse distance, a body
        // jostled half a block back toward its old best "made headway", re-armed the clock and earned a second spell for
        // one stall (the dig's fixture: train 23, job 156492073506, best 88.1 then 88.5).
        worked = 0;
        best = Math.min(best, off);
        spent = true;
        spentLogged = false;
        movesAgain = 0;
    }

    /** True once a stall, when a step spent by its spell has gone {@code bound} more ticks with no headway: logged, never counted. */
    boolean spentToLog(long bound) {
        if (!spent || spentLogged || !working || worked <= bound) return false;
        spentLogged = true;
        return true;
    }

    /**
     * True each time a step spent by its spell has gone {@code bound} more ticks of work with no headway: another move
     * elsewhere is due, and no spell (F-25c4fu). The move itself pauses the clock, so its own time brings no next one nearer.
     */
    boolean moveAgain(long bound) {
        if (!spent || !working || worked <= bound * (movesAgain + 1)) return false;
        movesAgain++;
        return true;
    }

    /**
     * A pass on one of those further moves (F-25c4fu; the lead's): the clock stands, as on any move elsewhere, so its time brings no next
     * move nearer, but it is latched time still. The stall is not over for it, and up to half of a long one would drop out of the stuck minutes.
     */
    void movingAgain() {
        pass(null, 0, false);
        moving = spent;
    }

    /** The further moves elsewhere this stall has had since its spell: each takes the next heading (F-25c4fu). */
    int movesAgain() { return movesAgain; }

    boolean spent() { return spent; }

    /** True once a key, when a wait has gone past {@code bound}: the wait is logged, never counted. */
    boolean waitToLog(long bound) {
        if (!waiting || waitLogged || waited <= bound) return false;
        waitLogged = true;
        return true;
    }

    /** Off the leg (another goal, the leg not under way): everything forgotten. */
    void reset() {
        key = null;
        best = Double.MAX_VALUE;
        worked = 0;
        waited = 0;
        waitLogged = false;
        working = false;
        waiting = false;
        elsewhere = false;
        moving = false;
        spent = false;
        spentLogged = false;
        movesAgain = 0;
    }

    String key() { return key; }
    double best() { return best; }

    /**
     * The best so far, in words for the leg's lines (F-25c6k3). For a step with somewhere to get to it is a distance:
     * "best 2.4 off". For a fight (slice d) there is no distance: its off is minus what the fight has gained (an item
     * newly held, a blow taking the mob to a new low), so it reads "best 2 gains", never a negative distance. No pass
     * yet reads "no best yet".
     */
    static String bestText(boolean fight, double best) {
        if (best == Double.MAX_VALUE) return "no best yet";
        if (fight) {
            long gains = Math.max(0, Math.round(-best));
            return "best " + gains + (gains == 1 ? " gain" : " gains");
        }
        return "best " + String.format(java.util.Locale.ROOT, "%.1f", best) + " off";
    }
    long worked() { return worked; }
    long waited() { return waited; }
    boolean working() { return working; }
    boolean waiting() { return waiting; }
}
