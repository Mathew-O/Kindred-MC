package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: after a death, the Nether trip waits for a shield and an iron chestplate again, as the first crossing
 * had from the Iron stage, but never for long (F-25c6k7). The shield (with a weapon and the trip's food) is firm: it is
 * waived only once {@link #FIRM_TICKS} have passed since the gate opened after the death, counted straight through. The
 * chestplate is soft: it is waived once its iron, ore or ingots, has gained nothing for {@link FollowUps#STALL_TICKS} since the
 * shield was there, and at the firm deadline at the latest. So one respawn's re-arm costs at most {@link #FIRM_TICKS}.
 *
 * F-25c6k7c: the soft clock used to start as the gate opened, and to count ingots alone. The shield is asked for first and took 18
 * to 21 minutes where it was made, so in 40 of the 48 crossings with no armour on main-t72c and main-t73 the chestplate was given
 * up before it was begun; one player gave it up with eleven raw iron in its bag.
 *
 * Technical: the lead's tiers, from e40c11 and e40c12's measurement (a respawn to a shield: median about 7.9 wall minutes,
 * p90 about 17, at about 2,000 ticks a wall minute). Inactive until a death; a first crossing's gate is as before. No
 * Minecraft types, for its JUnit.
 */
final class KitHold {
    /** The firm tier's deadline: the p90 from a respawn to a shield, counted from the gate's opening, never restarted. */
    static final long FIRM_TICKS = 36_000;

    /** The most that one gap between two passes counts as passed over (F-25c4gg): longer, and it was away from the gate, not at its chestplate. */
    static final long PASSED_GAP = 1_200;

    static final String SHIELD = "shield";
    static final String CHESTPLATE = "iron_chestplate";

    /**
     * What a pass came to: the kit still wanted, what it gives up now and why. {@code kept}: at this pass the clock as it was before
     * F-25c6k7c would have given the chestplate up, and it is still wanted; once a re-arm, for its line.
     */
    record Verdict(List<String> wanted, List<String> waived, String why, boolean deadline, boolean kept) {
        static final Verdict NONE = new Verdict(List.of(), List.of(), null, false, false);
    }

    private final long stallTicks;
    private int deathsSeen;
    private boolean active, softOver, over;
    /** The shield was passed over at the last pass for want of day (F-25c4gg), and when that pass was. */
    private boolean passedOver;
    private long lastPass;
    /** The shield has been there since the re-arm, so the soft clock runs; the shield lost again does not stop it. */
    private boolean softBegun;
    private long firmSince, softSince;
    private int iron;
    /** The soft clock as it was before F-25c6k7c, from the gate's opening and by ingots alone: for the line only, it decides nothing. */
    private long oldSince;
    private int oldIngots;
    private boolean oldOver;

    KitHold(long stallTicks) {
        this.stallTicks = stallTicks;
    }

    /**
     * A pass at the Nether trip's gate: {@code deaths} the player's own count so far; what it lacks; the iron it holds, ingots and
     * raw, whose gain together restarts the soft clock. A new death since the last starts the re-arm: its clocks from now.
     *
     * Both counts take in what lies in the furnace near it. Walked away from a loaded furnace and back, or its iron fetched, the same
     * iron counts as a gain again; the firm deadline bounds that.
     */
    Verdict pass(long now, int deaths, boolean shieldMissing, boolean chestMissing, int ingotsHeld, int rawHeld) {
        if (deaths > deathsSeen) {
            deathsSeen = deaths;
            active = true;
            softOver = false;
            over = false;
            softBegun = false;
            firmSince = now;
            softSince = now;
            iron = ingotsHeld + rawHeld;
            oldSince = now;
            oldIngots = ingotsHeld;
            oldOver = false;
            passedOver = false; // Passed over before the death: not taken off the new clock.
        }
        if (passedOver && now > lastPass) firmSince += Math.min(now - lastPass, PASSED_GAP);
        passedOver = false;
        lastPass = now;
        if (!active || over) return Verdict.NONE;
        if (!softBegun && !shieldMissing) {
            softBegun = true;
            softSince = now;
        }
        if (ingotsHeld + rawHeld > iron) softSince = now;
        iron = ingotsHeld + rawHeld;
        if (ingotsHeld > oldIngots) oldSince = now;
        oldIngots = ingotsHeld;
        boolean chest = chestMissing && !softOver;
        if (now - firmSince > FIRM_TICKS) {
            over = true;
            var left = new ArrayList<String>();
            if (shieldMissing) left.add(SHIELD);
            if (chest) left.add(CHESTPLATE);
            return new Verdict(List.of(), left, "its kit and food not had in " + FIRM_TICKS + " ticks since its gate opened after its death", true, false);
        }
        boolean oldEnds = chest && !oldOver && now - oldSince > stallTicks;
        oldOver |= oldEnds;
        if (chest && softBegun && now - softSince > stallTicks) {
            softOver = true;
            return new Verdict(shieldMissing ? List.of(SHIELD) : List.of(), List.of(CHESTPLATE), "its iron chestplate's iron has stalled", false, false);
        }
        var wanted = new ArrayList<String>();
        if (shieldMissing) wanted.add(SHIELD);
        if (chest) wanted.add(CHESTPLATE);
        return new Verdict(wanted, List.of(), null, false, oldEnds);
    }

    /**
     * The shield waits for day and the chestplate has its turn (F-25c4gg): the firm clock stands from this pass to the next. So a re-arm
     * may last longer than {@link #FIRM_TICKS} by the nights in which it did that, and no more.
     */
    void passOver() {
        passedOver = true;
    }

    /** While the firm tier holds: the trip's food is not given up by the gate's stall or idle clocks. */
    boolean firm() {
        return active && !over;
    }

    /** Over there, the trip begun: the re-arm ends. A later death starts it again. */
    void reset() {
        active = false;
        softOver = false;
        over = false;
    }

    /** An item in the words of a "goes on without" line. */
    static String words(String item) {
        return item.equals(SHIELD) ? "a shield" : item.equals(CHESTPLATE) ? "an iron chestplate" : item.replace('_', ' ');
    }
}
