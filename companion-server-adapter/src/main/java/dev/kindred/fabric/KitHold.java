package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;

/**
 * In plain terms: after a death, the Nether trip waits for a shield and an iron chestplate again, as the first crossing
 * had from the Iron stage, but never for long (F-25c6k7). The shield (with a weapon and the trip's food) is firm: it is
 * waived only once {@link #FIRM_TICKS} have passed since the gate opened after the death, counted straight through. The
 * chestplate is soft: it is waived once its iron has gained nothing for {@link FollowUps#STALL_TICKS}, and at the firm
 * deadline at the latest. So one respawn's re-arm costs at most {@link #FIRM_TICKS}.
 *
 * Technical: the lead's tiers, from e40c11 and e40c12's measurement (a respawn to a shield: median about 7.9 wall minutes,
 * p90 about 17, at about 2,000 ticks a wall minute). Inactive until a death; a first crossing's gate is as before. No
 * Minecraft types, for its JUnit.
 */
final class KitHold {
    /** The firm tier's deadline: the p90 from a respawn to a shield, counted from the gate's opening, never restarted. */
    static final long FIRM_TICKS = 36_000;

    static final String SHIELD = "shield";
    static final String CHESTPLATE = "iron_chestplate";

    /** What a pass came to: the kit still wanted, what it gives up now and why. */
    record Verdict(List<String> wanted, List<String> waived, String why, boolean deadline) {
        static final Verdict NONE = new Verdict(List.of(), List.of(), null, false);
    }

    private final long stallTicks;
    private int deathsSeen;
    private boolean active, softOver, over;
    private long firmSince, softSince;
    private int ingots;

    KitHold(long stallTicks) {
        this.stallTicks = stallTicks;
    }

    /**
     * A pass at the Nether trip's gate: {@code deaths} the player's own count so far; what it lacks; the iron ingots it
     * holds, whose gain restarts the soft clock. A new death since the last starts the re-arm: its clocks from now.
     */
    Verdict pass(long now, int deaths, boolean shieldMissing, boolean chestMissing, int ingotsHeld) {
        if (deaths > deathsSeen) {
            deathsSeen = deaths;
            active = true;
            softOver = false;
            over = false;
            firmSince = now;
            softSince = now;
            ingots = ingotsHeld;
        }
        if (!active || over) return Verdict.NONE;
        if (ingotsHeld > ingots) softSince = now;
        ingots = ingotsHeld;
        boolean chest = chestMissing && !softOver;
        if (now - firmSince > FIRM_TICKS) {
            over = true;
            var left = new ArrayList<String>();
            if (shieldMissing) left.add(SHIELD);
            if (chest) left.add(CHESTPLATE);
            return new Verdict(List.of(), left, "its kit and food not had in " + FIRM_TICKS + " ticks since its gate opened after its death", true);
        }
        if (chest && now - softSince > stallTicks) {
            softOver = true;
            return new Verdict(shieldMissing ? List.of(SHIELD) : List.of(), List.of(CHESTPLATE), "its iron chestplate's iron has stalled", false);
        }
        var wanted = new ArrayList<String>();
        if (shieldMissing) wanted.add(SHIELD);
        if (chest) wanted.add(CHESTPLATE);
        return new Verdict(wanted, List.of(), null, false);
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
