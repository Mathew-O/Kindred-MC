package dev.kindred.core.survival;

import java.util.HashSet;
import java.util.Set;

/**
 * In plain terms: a player about to go through to the Nether with no pickaxe makes one first, if that is soon done; if nothing comes of it, it goes.
 *
 * Technical: F-25c6n31. Asked on each pass on its way to its portal with no pickaxe held. It is on from the first step there is toward one, and over
 * when one is held, when there has been no step for {@value #NO_STEP} ticks, or when {@value #BOUND} ticks have passed with nothing gained toward it,
 * {@value #MOST} in all, by day or night. Over, it is begun again before {@link #reset}, a pickaxe held, a crossing or a death, only at a table that has come to
 * hand since, once a table: never by turns at one it was given up at. Its own steps count
 * for as long as they take, a walk of 300 ticks between two passes as well; from {@link #elsewhere}, another's task begun, to the next pass nothing does.
 */
public final class PickaxeWait {
    /** The table in its pack, among those at hand; one that stands somewhere goes by its place. */
    public static final long IN_PACK = Long.MAX_VALUE;

    public static final int BOUND = 1200, MOST = 3600, NO_STEP = 100;

    /** What a pass came to: nothing to do with it, its step taken and begun just now, its step taken, held with no step just now, over just now. */
    public enum Verdict { NONE, BEGINS, STEP, HELD, OVER }

    private final Set<Long> tables = new HashSet<>();
    private boolean on, over, away, again;
    private long last, noStepSince = -1;
    private int spent, all, best;

    /** A pass at {@code now}: whether there is a {@code step} toward it, and {@code has}, what it holds toward it, more being better. */
    public Verdict pass(long now, boolean step, int has) { return pass(now, step, has, Set.of()); }

    /** As above; {@code atHand}: the tables it could make one at as it stands, each by its place, or {@link #IN_PACK}. */
    public Verdict pass(long now, boolean step, int has, Set<Long> atHand) {
        if (over) {
            if (!step || tables.containsAll(atHand)) return Verdict.NONE;
            over = false;
            again = true;
        }
        if (on || step) tables.addAll(atHand);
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

    /** Whether it was given up since the last {@link #reset} and has begun again since. */
    public boolean again() { return again; }

    /** The ticks it has taken so far. */
    public int spent() { return all; }

    /** A pickaxe held, a crossing or a death: the next time is another. Whether it was on. */
    public boolean reset() {
        boolean was = on;
        on = over = away = again = false;
        tables.clear();
        return was;
    }
}
