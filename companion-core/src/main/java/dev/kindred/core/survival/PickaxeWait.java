package dev.kindred.core.survival;

/**
 * In plain terms: a player about to go through to the Nether with no pickaxe makes one first, if that is soon done; if nothing comes of it, it goes.
 *
 * Technical: F-25c6n31. Asked on each pass on its way to its portal with no pickaxe held. It is on from the first step there is toward one, and over
 * when one is held, when there has been no step for {@value #NO_STEP} ticks, or when {@value #BOUND} ticks have passed with nothing gained toward it,
 * {@value #MOST} in all, by day or night. Over, it is begun once more if its pack has since come to hold all a pickaxe takes, and else not before {@link #reset}: a
 * pickaxe held, a crossing or a death. Its own steps count
 * for as long as they take, a walk of 300 ticks between two passes as well; from {@link #elsewhere}, another's task begun, to the next pass nothing does.
 */
public final class PickaxeWait {
    public static final int BOUND = 1200, MOST = 3600, NO_STEP = 100;

    /** What a pass came to: nothing to do with it, its step taken and begun just now, its step taken, held with no step just now, over just now. */
    public enum Verdict { NONE, BEGINS, STEP, HELD, OVER }

    private boolean on, over, away, onceMore, hadAll;
    private long last, noStepSince = -1;
    private int spent, all, best;

    /** A pass at {@code now}: whether there is a {@code step} toward it, and {@code has}, what it holds toward it, more being better. */
    public Verdict pass(long now, boolean step, int has) { return pass(now, step, has, false); }

    /** As above; {@code makes}: its pack holds all that one takes, a table with it. */
    public Verdict pass(long now, boolean step, int has, boolean makes) {
        if (over) {
            // Given up for want of a table, 505 Echo came by one before its portal, and the craft and the walk in stopped each other till it was through.
            if (onceMore || hadAll || !makes || !step) return Verdict.NONE;
            onceMore = true;
            over = false;
        }
        if (!on) {
            if (!step) return Verdict.NONE;
            on = true;
            away = false;
            last = now;
            best = has;
            spent = all = 0;
            noStepSince = -1;
            return Verdict.BEGINS;
        }
        if (away && noStepSince >= 0) noStepSince += Math.max(0, now - last);
        count(now);
        away = false;
        if (has > best) {
            best = has;
            spent = 0;
        }
        if (step) noStepSince = -1;
        else if (noStepSince < 0) noStepSince = now;
        if (spent >= BOUND || all >= MOST || !step && now - noStepSince >= NO_STEP) {
            on = false;
            over = true;
            hadAll = makes;
            return Verdict.OVER;
        }
        return step ? Verdict.STEP : Verdict.HELD;
    }

    /** Something else begun at {@code now}, a fight, a meal, the way on: what its own step took until then counts, and from then to the next pass nothing. */
    public void elsewhere(long now) {
        if (!on) return;
        count(now);
        away = true;
    }

    private void count(long now) {
        int gap = (int) Math.min(MOST, Math.max(0, now - last));
        last = Math.max(last, now);
        if (away) return;
        spent += gap;
        all += gap;
    }

    /** Whether it is on: no walk into the portal goes on meanwhile. */
    public boolean on() { return on; }

    /** Whether it was given up once since the last {@link #reset}: from then on only what its pack holds counts, no walk for wood. */
    public boolean gaveUp() { return over || onceMore; }

    /** The ticks it has taken so far. */
    public int spent() { return all; }

    /** A pickaxe held, a crossing or a death: the next time is another. Whether it was on. */
    public boolean reset() {
        boolean was = on;
        on = over = away = onceMore = hadAll = false;
        return was;
    }
}
