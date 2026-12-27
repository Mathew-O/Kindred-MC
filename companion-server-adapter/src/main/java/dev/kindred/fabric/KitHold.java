package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: after a death, the Nether trip waits for a shield and an iron chestplate again, as the first crossing
 * had from the Iron stage (F-25c6k7), and never goes on without them (F-25c4gt). The trip's food keeps its deadline: it is
 * held from the gate's own stall and idle clocks until {@link #FIRM_TICKS} have passed since the gate opened after the death,
 * counted straight through but for the nights its shield waited for day (F-25c4gg), and then given up as before; the
 * shield and the chestplate are not given up with it.
 *
 * F-25c4gt: the trial (RUNNER 2's twenty games, the same seeds) met the lead's three marks: deaths 64 against 87, a portal lit
 * in 10 of 10, stuck 71 minutes a game against 105. Before it, the shield was given up at the firm deadline and the chestplate
 * once its iron had gained nothing for {@link FollowUps#STALL_TICKS} since the shield was there (F-25c6k7c); after a death,
 * players crossing without a chestplate died 5.0 times an hour, against 0.87 with one.
 *
 * Technical: those clocks are kept alongside, deciding nothing, for the line said once a life at the moment they would have
 * let it go ({@link Verdict#wouldHaveCrossed}); and once a life it says when it has both ({@link Verdict#hasBoth}). Inactive
 * until a death; a first crossing's gate is as before. No Minecraft types, for its JUnit.
 */
final class KitHold {
    /** The trip's food deadline after a death, counted from the gate's opening, never restarted; and the old firm deadline the line names. */
    static final long FIRM_TICKS = 36_000;

    /** The most that one gap between two passes counts as passed over (F-25c4gg): longer, and it was away from the gate, not at its chestplate. */
    static final long PASSED_GAP = 1_200;

    static final String SHIELD = "shield";
    static final String CHESTPLATE = "iron_chestplate";

    /**
     * What a pass came to: the kit still wanted; at the food's deadline, why, once; what it lacked at the moment the old clocks
     * would have let it go, once a life (else null); and whether it has just come to have both, once a life.
     */
    record Verdict(List<String> wanted, String why, boolean deadline, List<String> wouldHaveCrossed, boolean hasBoth) {
        static final Verdict NONE = new Verdict(List.of(), null, false, null, false);
    }

    private final long stallTicks;
    private int deathsSeen;
    private boolean active, foodOver;
    /** The shield was passed over at the last pass for want of day (F-25c4gg), and when that pass was. */
    private boolean passedOver;
    private long lastPass;
    private long firmSince;
    /** The old chestplate clock, for the line only: from the shield's coming, restarted by a gain of iron, ore or ingots. */
    private boolean softBegun, oldOver;
    private long softSince;
    private int iron;
    /** Its lines said this life. */
    private boolean wouldSaid, bothSaid;

    KitHold(long stallTicks) {
        this.stallTicks = stallTicks;
    }

    /**
     * A pass at the Nether trip's gate: {@code deaths} the player's own count so far; what it lacks; the iron it holds, ingots and
     * raw, for the old chestplate clock the line reads. A new death since the last starts the re-arm: its clocks from now.
     */
    Verdict pass(long now, int deaths, boolean shieldMissing, boolean chestMissing, int ingotsHeld, int rawHeld) {
        if (deaths > deathsSeen) {
            deathsSeen = deaths;
            active = true;
            foodOver = false;
            softBegun = false;
            oldOver = false;
            wouldSaid = false;
            bothSaid = false;
            firmSince = now;
            softSince = now;
            iron = ingotsHeld + rawHeld;
            passedOver = false; // Passed over before the death: not taken off the new clock.
        }
        if (passedOver && now > lastPass) firmSince += Math.min(now - lastPass, PASSED_GAP);
        passedOver = false;
        lastPass = now;
        if (!active) return Verdict.NONE;
        if (!softBegun && !shieldMissing) {
            softBegun = true;
            softSince = now;
        }
        if (ingotsHeld + rawHeld > iron) softSince = now;
        iron = ingotsHeld + rawHeld;
        boolean deadline = now - firmSince > FIRM_TICKS;
        if (chestMissing && softBegun && now - softSince > stallTicks) oldOver = true;
        var wanted = new ArrayList<String>();
        if (shieldMissing) wanted.add(SHIELD);
        if (chestMissing) wanted.add(CHESTPLATE);
        List<String> would = null;
        if (!wouldSaid && !wanted.isEmpty() && (deadline || !shieldMissing && oldOver)) {
            wouldSaid = true;
            would = List.copyOf(wanted);
        }
        boolean both = false;
        if (!bothSaid && wanted.isEmpty()) {
            bothSaid = true;
            both = true;
        }
        if (deadline && !foodOver) {
            foodOver = true;
            return new Verdict(wanted, "its trip's food not had in " + FIRM_TICKS + " ticks since its gate opened after its death; its shield and chestplate still held",
                    true, would, both);
        }
        return new Verdict(wanted, null, false, would, both);
    }

    /** Ticks since its gate opened after its death, nights passed over for its shield not counted: for its lines. */
    long sinceOpened(long now) {
        return now - firmSince;
    }

    /**
     * The shield waits for day and the chestplate has its turn (F-25c4gg): the firm clock stands from this pass to the next. So the
     * food's deadline may come later than {@link #FIRM_TICKS} by the nights in which it did that, and no more.
     */
    void passOver() {
        passedOver = true;
    }

    /** Until the food's deadline: the trip's food is not given up by the gate's stall or idle clocks. */
    boolean firm() {
        return active && !foodOver;
    }

    /** Over there, the trip begun: the re-arm ends. A later death starts it again. */
    void reset() {
        active = false;
        foodOver = false;
    }

    /** An item in the words of a line. */
    static String words(String item) {
        return item.equals(SHIELD) ? "a shield" : item.equals(CHESTPLATE) ? "an iron chestplate" : item.replace('_', ' ');
    }
}
