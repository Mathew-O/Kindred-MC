package dev.kindred.core.survival;

/**
 * In plain terms: a player about to go through to the Nether with no pickaxe makes one first, if that is soon done; if nothing comes of it, it goes.
 *
 * Technical: F-25c6n31. Asked on each pass on its way to its portal with no pickaxe held. It is on from the first step there is toward one, and over
 * when one is held, when there has been no step for {@value #NO_STEP} ticks, or when {@value #BOUND} ticks of daylight have passed with nothing gained
 * toward it, {@value #MOST} in all. Over, it is not begun again before {@link #reset}: a pickaxe held, a crossing or a death. Ticks between two passes
 * further apart than {@value #APART}, spent on something else, are not counted.
 */
public final class PickaxeWait {
    public static final int BOUND = 1200, MOST = 3600, NO_STEP = 100, APART = 40;

    /** What a pass came to: nothing to do with it, its step taken and begun just now, its step taken, held with no step just now, over just now. */
    public enum Verdict { NONE, BEGINS, STEP, HELD, OVER }

    private boolean on, over;
    private long last, noStepSince = -1;
    private int spent, all, best;

    /** A pass at {@code now}: whether there is a {@code step} toward it, whether it is {@code day}, and {@code has}, what it holds toward it, more being better. */
    public Verdict pass(long now, boolean step, boolean day, int has) {
        if (over) return Verdict.NONE;
        if (!on) {
            if (!step) return Verdict.NONE;
            on = true;
            last = now;
            best = has;
            spent = all = 0;
            noStepSince = -1;
            return Verdict.BEGINS;
        }
        int gap = (int) Math.min(APART + 1L, Math.max(0, now - last));
        last = now;
        if (day && gap <= APART) {
            spent += gap;
            all += gap;
        }
        if (has > best) {
            best = has;
            spent = 0;
        }
        if (step) noStepSince = -1;
        else if (noStepSince < 0) noStepSince = now;
        if (spent >= BOUND || all >= MOST || !step && now - noStepSince >= NO_STEP) {
            on = false;
            over = true;
            return Verdict.OVER;
        }
        return step ? Verdict.STEP : Verdict.HELD;
    }

    /** Whether it is on: no walk into the portal goes on meanwhile. */
    public boolean on() { return on; }

    /** The ticks of daylight it has taken so far. */
    public int spent() { return all; }

    /** A pickaxe held, a crossing or a death: the next time is another. Whether it was on. */
    public boolean reset() {
        boolean was = on;
        on = over = false;
        return was;
    }
}
