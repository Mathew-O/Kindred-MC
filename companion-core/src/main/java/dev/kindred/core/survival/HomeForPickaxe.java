package dev.kindred.core.survival;

/**
 * In plain terms: a player searching the Nether that has got stuck with no pickaxe, and nothing to make one of, goes home through its portal rather than
 * off somewhere else, where all it can do is climb by hand. If home gets no nearer, it does as it did before.
 *
 * Technical: F-25c6n50, part 1. It takes the place of one move elsewhere of a crossing, the first the watchdog begins while this applies ({@link #turns}). At the
 * next spell, home not {@value #NEARER} nearer since, it is over ({@link #keeps}) and the moves elsewhere are as before. A pickaxe in hand ends it too.
 * Pure: what it sees in, a verdict out.
 */
public final class HomeForPickaxe {
    public static final int NEARER = 8;

    /** {@code makes}: its pack makes a pickaxe, a table at hand counted. {@code portal}: its way home is known, not guessed. {@code mob}: one after it near by. */
    public record Look(boolean nether, boolean searching, boolean pickaxe, boolean makes, boolean portal, boolean mob) { }

    private boolean on, spent;
    private double from;

    /** Asked as a spell falls due, home {@code off} away: whether it turns back in place of its move elsewhere. True once a crossing. */
    public boolean turns(Look look, double off) {
        if (on || spent || !look.nether() || !look.searching() || look.pickaxe() || look.makes() || !look.portal() || look.mob()) return false;
        on = spent = true;
        from = off;
        return true;
    }

    public boolean on() { return on; }

    /** How far off home was when it turned, or at its last spell since. */
    public double from() { return from; }

    /** A spell with it on, home now {@code off} away: whether it still goes home. False once, as it ends. */
    public boolean keeps(double off) {
        if (!on) return false;
        if (off > from - NEARER) {
            on = false;
            return false;
        }
        from = off;
        return true;
    }

    /** It has a pickaxe again: true if that ends it. Not another of this crossing. */
    public boolean over() {
        boolean was = on;
        on = false;
        return was;
    }

    /** Through a portal, or dead: the next crossing is another. */
    public void reset() { on = spent = false; }
}
