package dev.kindred.core.route;

/**
 * In plain terms: on the way to a portal, whether to walk, to make a way, or to climb for another one, held to until that has had
 * its turn, rather than changed each time the question is asked.
 *
 * Technical: F-25c4fm. Before it, one mark was set by an ask that named the walk and cleared by the next, whatever had become of
 * the walk, so the asks went walk, made way, walk, made way every few ticks, and the climb took the turn of whichever had nothing
 * to give: one dig up and one along, by turns. Here only a step's end moves anything: {@link #ended}. A step cut off (a fight, a
 * meal, a hazard) has not ended and is given again.
 *
 * Pure: distances, cells and ticks only. The walk is judged once, as it ends: refused, or no nearer by {@link #NEARER} than when it
 * was first given. Then the made way has the turn, and after {@link #ROUNDS} rounds of it no nearer (a round ends as a step that moves the
 * player ends; a dig alone does not) the climb. With no pickaxe the climb has it at once, where the caller says so. The walk is
 * asked again {@link #AWAY} blocks from where it was refused, out under the sky, with a pickaxe since, or after a round of the made way
 * that cut ground; never for the climb's own cuts, or it would open again at each block the climb clears.
 */
public final class WalkOrClimb {
    /** What has the turn. */
    public enum Turn { WALK, MADE, CLIMB }

    /** How a step ended: done, refused outright, or cut off by something else. */
    public enum End { DONE, REFUSED, CUT }

    /** A walk is nearer by this or more, or it gained nothing: its own margin before this. */
    public static final double NEARER = 2;
    /** The made way is nearer than its best by this or more, or its round gained nothing: a round is often one block dug and one step. */
    public static final double MADE_NEARER = 0.5;
    /** Rounds of the made way running with no gain before the climb has the turn: so many steps to get round something. */
    public static final int ROUNDS = 6;
    /** Blocks from the refusal at which the walk is asked again. A choice: the logs give no figure (F-25c4fm's page). */
    public static final int AWAY = 8;
    /** Ticks the climb has nothing to give before all is asked afresh: in mid-step, or bobbing, it has none for a moment. */
    public static final int IDLE = 60;
    /** Ticks of the made way's turn with no gain before the climb has it: its steps can be replaced time and again before one ends. */
    public static final int MADE_FOR = 1_200;

    private Turn turn = Turn.WALK;
    /** How far off it was as the walk was first given, or -1; and as the made way's last gain was made. */
    private double walkFrom = -1, madeFrom = -1;
    /** The nearest any step to this portal has ended: a walk that only gets there again, from further off, has gained nothing. */
    private double nearest = Double.MAX_VALUE;
    private int rounds;
    /** The walk has been refused toward this portal, or ended no nearer, and has not gained since. */
    private boolean again;
    /** Since when the climb has had nothing to give, and when that was last said, or -1. */
    private long idleAt = -1, idleSeen = -1;
    /** When the made way's turn began or last gained. */
    private long madeAt;
    /** The made way has gained nothing toward this portal, or had nothing to give: kept till a walk or a made way gains. */
    private boolean futile;
    private Cell refusedAt;
    private boolean refusedCovered, refusedBare, cut;
    private String why = "";

    /**
     * Whose turn it is, from {@code feet}, {@code off} from the portal; {@code bare} with no pickaxe held; {@code climbFirst} where
     * a refused walk goes to the climb at once with none (the Overworld).
     */
    public Turn ask(long now, Cell feet, double off, boolean covered, boolean bare, boolean climbFirst) {
        if (turn != Turn.WALK && refusedAt != null) {
            if (refusedBare && !bare) walkAgain("a pickaxe since");
            else if (turn == Turn.CLIMB && refusedCovered && !covered) walkAgain("out under the sky");
            else if (turn == Turn.CLIMB && away(feet)) walkAgain(AWAY + " blocks from where it was refused");
        }
        if (turn == Turn.MADE && bare && climbFirst) climb("no pickaxe");
        if (turn == Turn.WALK && walkFrom < 0) walkFrom = off;
        if (turn == Turn.MADE) {
            if (madeFrom < 0) {
                madeFrom = off;
                madeAt = now;
            } else if (off <= madeFrom - MADE_NEARER) {
                gained(off);
                madeAt = now;
            } else if (now - madeAt > MADE_FOR) climb("the made way no nearer in " + MADE_FOR + " ticks");
        }
        return turn;
    }

    /** The walk cannot be given at all now (set aside after refusals): its turn is over as if refused. */
    public void walkRefused(Cell feet, boolean covered, boolean bare) {
        if (turn == Turn.WALK) refused(feet, covered, bare, "the walk refused");
    }

    /** A step of {@code whose} turn ended at {@code feet}, {@code off} from the portal; {@code dug} when it broke or placed a block, {@code moved} when it took the player on. */
    public void ended(Turn whose, End end, Cell feet, double off, boolean covered, boolean bare, boolean dug, boolean moved) {
        if (end == End.CUT || whose != turn) return;
        if (whose == Turn.WALK) {
            if (end == End.REFUSED) refused(feet, covered, bare, "the walk refused");
            else {
                boolean gained = off <= Math.min(walkFrom, nearest) - NEARER;
                nearest = Math.min(nearest, off);
                if (gained) {
                    walkFrom = -1; // The next leg is judged from here.
                    again = false;
                    futile = false;
                }
                else refused(feet, covered, bare, "the walk no nearer");
            }
        } else if (whose == Turn.MADE) {
            nearest = Math.min(nearest, off);
            cut |= dug && end == End.DONE;
            if (end == End.DONE && !moved) return;
            if (off <= madeFrom - MADE_NEARER) gained(off);
            else if (++rounds >= ROUNDS) {
                climb("the made way no nearer " + ROUNDS + " times");
                return;
            }
            if (cut && end == End.DONE) {
                int kept = rounds;
                double from = madeFrom;
                walkAgain("ground its made way has cut");
                rounds = kept;
                madeFrom = from;
            }
        }
    }

    /** The made way has no step to give from here: the climb's turn. */
    public void nothingMade() {
        if (turn == Turn.MADE) climb("no way to be made");
    }

    /** The made way it has to give only walks, where the walk has just failed: given if there is nothing better, but no way to wait for. */
    public void onlyWalks() {
        if (turn == Turn.MADE) futile = true;
    }

    /** The climb has nothing to give either: everything is asked afresh, so that it never stands with no step. */
    public void nothingToClimb(long now) {
        if (turn != Turn.CLIMB) return;
        if (idleAt < 0 || now - idleSeen > IDLE / 2) idleAt = now; // Asked for something in between: from now again.
        idleSeen = now;
        if (now - idleAt >= IDLE) walkAgain("nothing to climb");
    }

    /** The climb gave a step: it is not idle. */
    public void climbs() { idleAt = -1; }

    /** Another portal, or there: all of it forgotten. */
    public void reset() {
        nearest = Double.MAX_VALUE;
        futile = false;
        again = false;
        idleAt = -1;
        turn = Turn.WALK;
        walkFrom = madeFrom = -1;
        rounds = 0;
        refusedAt = null;
        cut = false;
        why = "";
    }

    public Turn turn() { return turn; }

    /** Whether the made way has had a round, or its turn, without getting nearer: what a dig down to the portal waits for. */
    public boolean madeWayFutile() { return futile || rounds > 0; }

    /**
     * Whether a walk is to be taken only if it goes the whole way: asked again under cover after a refusal. One that may stop short goes
     * to the nearest place it can reach, which is back down where the climb began, and undid it every {@link #AWAY} blocks.
     */
    public boolean wholeWayOnly(boolean covered) { return again && covered; }

    /** Why it has the turn, for its line. */
    public String why() { return why; }

    private void refused(Cell feet, boolean covered, boolean bare, String reason) {
        refusedAt = feet;
        refusedCovered = covered;
        refusedBare = bare;
        cut = false;
        turn = Turn.MADE;
        again = true;
        walkFrom = -1;
        why = reason;
    }

    private void gained(double off) {
        madeFrom = off;
        rounds = 0;
        futile = false;
    }

    private void climb(String reason) {
        turn = Turn.CLIMB;
        futile = true;
        why = why.isEmpty() ? reason : why + ", " + reason;
        rounds = 0;
        madeFrom = -1;
    }

    private void walkAgain(String reason) {
        double kept = nearest;
        boolean none = futile, was = again;
        reset();
        again = was;
        nearest = kept;
        futile = none;
        why = reason;
    }

    private boolean away(Cell feet) {
        long x = feet.x() - refusedAt.x(), y = feet.y() - refusedAt.y(), z = feet.z() - refusedAt.z();
        return x * x + y * y + z * z >= (long) AWAY * AWAY;
    }
}
