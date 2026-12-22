package dev.kindred.fabric;

/**
 * In plain terms: after a death, or once it has had a weapon and has none left, a player arms itself before any other errand, but not for ever (F-25c6k11):
 * {@link #BOUND_TICKS} of daylight in a life, then its plan goes on without. A tree it has seen or been told of is walked
 * to up to {@link #KNOWN_TREE} from where it woke, ground it does not know looked over up to {@link #UNKNOWN_GROUND}.
 *
 * A player that has never had one, in its first life, is as before.
 *
 * Technical: the bound is about the median of the ticks from waking to a first log over 39 respawned lives (5,966); night
 * pauses it, and only a new death starts it again. {@link #KNOWN_TREE} is the lead's cap: over 26 armed lives on seeds 101, 202
 * and 303 the first log cut stood a median of 179 from where they woke. No Minecraft types, for its JUnit.
 */
final class ArmFirst {
    static final long BOUND_TICKS = 6_000;
    static final int KNOWN_TREE = 160, UNKNOWN_GROUND = 64;

    /** What a pass came to: nothing to do for it, arming comes first, or its weapon given up on this very pass. */
    enum Verdict { NONE, FIRST, WITHOUT }

    private int deathsSeen;
    private boolean had, active, over;
    private long spent, last = -1;
    /** For its lines only: when it began, the ticks of it spent looking for a tree, and the farthest out. */
    private long began, looked, lookedAt = -1;
    private double farthest;
    private boolean told;
    private int wokeX, wokeZ;

    /** A pass by day in the Overworld, or not ({@code day}): {@code deaths} its count so far, at {@code x, z}. */
    Verdict pass(long now, int deaths, boolean armed, boolean day, int x, int z) {
        if (deaths > deathsSeen) {
            deathsSeen = deaths;
            active = true;
            over = false;
            spent = 0;
            last = -1;
            begins(now);
            wokeX = x;
            wokeZ = z;
        }
        if (armed) had = true;
        else if (had && !active) {
            // Its weapon gone with no death (worn out, thrown, left behind): from here.
            active = true;
            begins(now);
            wokeX = x;
            wokeZ = z;
        }
        if (active && !told) farthest = Math.max(farthest, Math.hypot(x - wokeX, z - wokeZ));
        if (!active || over) return Verdict.NONE;
        if (armed || !day) {
            last = -1;
            return Verdict.NONE;
        }
        if (last >= 0) spent += now - last;
        last = now;
        if (spent < BOUND_TICKS) return Verdict.FIRST;
        over = true;
        return Verdict.WITHOUT;
    }

    /** Whether a step to {@code (x, z)} is near enough where it woke: {@code look}, over ground it does not know. */
    boolean near(int x, int z, boolean look) {
        long dx = x - wokeX, dz = z - wokeZ, most = look ? UNKNOWN_GROUND : KNOWN_TREE;
        return dx * dx + dz * dz <= most * most;
    }

    long spent() {
        return spent;
    }

    private void begins(long now) {
        began = now;
        looked = 0;
        lookedAt = -1;
        farthest = 0;
        told = false;
    }

    /** Its step this pass, {@code look} a look for a tree over ground it does not know: counted for its lines, nothing else. */
    void step(long now, boolean look) {
        if (lookedAt >= 0) looked += now - lookedAt;
        lookedAt = look ? now : -1;
    }

    /** What it cost, for the line as it ends: once for each start; empty when already told or never begun. */
    java.util.Optional<String> cost(long now) {
        if (!active || told) return java.util.Optional.empty();
        step(now, false);
        told = true;
        return java.util.Optional.of((now - began) + " ticks in all, " + spent + " of daylight, " + looked + " looking for a tree, up to "
                + Math.round(farthest) + " from where it began");
    }
}
