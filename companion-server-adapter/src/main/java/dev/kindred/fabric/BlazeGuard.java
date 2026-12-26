package dev.kindred.fabric;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * In plain terms: a blaze bursts into flame three seconds before it shoots, and a player can see that. This remembers which blazes
 * the player has seen aflame and since when, and says when a raised shield is due.
 *
 * Technical: F-25c6i3k. In the pinned 1.21.1 ({@code BlazeEntity.ShootFireballGoal}, read from its bytecode) a blaze with a target it
 * sees lights up ({@code isOnFire}) {@value #WIND_UP} ticks before the first of three fireballs, six ticks apart, goes dark six ticks
 * after the third and rests 100. Within two blocks it strikes every 20 ticks instead, aflame or not. Out of its target's sight it stays
 * aflame and its count runs on. Pure: what is seen is told to it, one tick at a time; nothing it is not told of counts.
 */
final class BlazeGuard {
    static final int WIND_UP = 60;
    /**
     * How long aflame before the shield is due: till then there is time to get out of its sight or put up a block. What is left covers
     * the stop, the new task and the five ticks a shield is up before it guards.
     */
    static final int LATE = 35;
    /** How long over a fireball's flight the shield stays up after it, and how long before it goes dark the last one is shot. */
    static final int LANDED = 6, SHOT_BEFORE_DARK = 6;

    /**
     * How long after it goes dark, seen {@code off} blocks away, the shield stays up: its last fireball may still be in the air. A small
     * fireball starts at 0.1 a tick, gains 0.1 and keeps 0.95 of it: 16 ticks for ten blocks. Ten ticks for any distance, four players
     * of 18 were killed ten off by the third fireball two ticks after the shield came down.
     */
    static int inTheAir(double off) {
        double at = 0, speed = 0.1;
        int ticks = 0;
        for (; at < off && ticks < 60; ticks++) {
            at += speed;
            speed = (speed + 0.1) * 0.95;
        }
        return Math.max(0, ticks - SHOT_BEFORE_DARK) + LANDED;
    }

    /** How long a blaze last seen aflame, out of sight since, counts as aflame: one whole round of its. Then nothing is known of it. */
    static final int UNKNOWN_AFTER = 180;
    /** How near a blaze strikes: its two blocks, and what it covers while a shield goes up. */
    static final double BLOW = 2.4;

    /** One blaze as last seen: when, whether aflame then, since when that is known ({@code dawn}: seen to light up), when last aflame, and how far off. */
    private record Seen(long at, boolean aflame, long since, boolean dawn, long lastAflame, double off, String before) { }

    /** After a blow, how long a blaze within {@link #BLOW} strikes no more: its 20 ticks less the five a shield takes to go up. */
    static final int BETWEEN_BLOWS = 15;

    /** How soon after a blow its own swing comes: the shield, down for it, is up and guarding again well before the next. */
    static final int SWING_AFTER = 4;

    private final Map<UUID, Seen> seen = new HashMap<>();
    private long blowAt = Long.MIN_VALUE / 2;
    private int wear = -1;

    /** The shield's wear this tick, and whether the player was hurt: more wear, or hurt, is a blow come. Whether one did. */
    boolean felt(long now, int shieldWear, boolean hurt) {
        boolean came = hurt || wear >= 0 && shieldWear > wear;
        wear = shieldWear;
        if (came) blowAt = now;
        return came;
    }

    /** What the player sees of a blaze this tick. */
    void saw(UUID blaze, long now, boolean aflame, double off) {
        note(blaze, now, aflame, off);
        second |= lately(now) > 1;
    }

    private void note(UUID blaze, long now, boolean aflame, double off) {
        Seen was = seen.get(blaze);
        boolean known = was != null && now - was.at() <= UNKNOWN_AFTER;
        if (!aflame) {
            seen.put(blaze, new Seen(now, false, now, false, known ? was.lastAflame() : Long.MIN_VALUE / 2, off, ""));
            return;
        }
        // Dark a tick or two ago and aflame now: it lit up before the player's eyes. Otherwise when it lit is not known.
        boolean dawn = known && (was.aflame() ? was.dawn() : now - was.at() <= 2);
        String before = known && was.aflame() ? was.before() : was == null ? "" : ", last seen dark " + (now - was.at()) + " ticks before";
        seen.put(blaze, new Seen(now, true, known && was.aflame() ? was.since() : now, dawn, now, off, before));
    }

    /**
     * Whether a second blaze is known of: two seen within {@value #ABOUT_FOR} ticks of each other, once in this hurt spell. For the rest of it, since a
     * shield keeps off one side: forgotten after those ticks, the shield came back with the second still about, and more of those plays ended in a death.
     */
    boolean second() { return second; }
    private boolean second;
    private int lately(long now) { return (int) seen.values().stream().filter(s -> now - s.at() <= ABOUT_FOR).count(); }
    static final int ABOUT_FOR = 100;

    /** Whether a blow has only just come, so that the shield may come down for a swing. */
    boolean mayStrike(long now) { return now - blowAt <= SWING_AFTER; }

    void forget() {
        seen.clear();
        second = false;
        blowAt = Long.MIN_VALUE / 2;
        wear = -1;
    }

    /** Whether it is aflame by what the player last saw of it, or was so lately that a fireball may still be coming. */
    boolean aflame(UUID blaze, long now) {
        Seen s = seen.get(blaze);
        if (s == null) return false;
        return s.aflame() ? now - s.at() <= UNKNOWN_AFTER : now - s.lastAflame() <= inTheAir(s.off());
    }

    /**
     * Whether a shield already up stays up for it, {@code off} blocks away: its shot due, or within a blow, dark or not; but dark and just
     * done striking, the ticks between its blows go to getting away. A dark one near puts no shield up of itself: a back-off stopped for
     * it stood still in its reach for the ticks a shield takes to guard, and was struck (6 of 12 plays died so, none with the back-off).
     */
    boolean holds(UUID blaze, long now, double off) {
        return due(blaze, now) || off <= BLOW && (aflame(blaze, now) || now - blowAt >= BETWEEN_BLOWS);
    }

    /** Whether the shield is due for it: its shot may be next. */
    boolean due(UUID blaze, long now) {
        Seen s = seen.get(blaze);
        if (s == null || !aflame(blaze, now)) return false;
        // When it lit was not seen, or it has gone dark a moment ago: its shot may be now.
        return !s.aflame() || !s.dawn() || now - s.since() >= LATE;
    }

    /** What is known of its fire now, for the log: seen to light up, lit when first or again seen, or dark. */
    String told(UUID blaze, long now) {
        Seen s = seen.get(blaze);
        if (s == null) return "not seen";
        return !s.aflame() ? "dark, lit " + (s.lastAflame() < 0 ? "never seen" : (now - s.lastAflame()) + " ticks ago")
                : s.dawn() ? "seen to light up " + (now - s.since()) + " ticks ago" : "lit as it came in sight " + (now - s.since()) + " ticks ago" + s.before();
    }

    /** Whether it was last seen aflame and is out of sight since: not to be stepped out before (F-25c6i3k). */
    boolean lurks(UUID blaze, long now) {
        Seen s = seen.get(blaze);
        return s != null && s.aflame() && now > s.at() && now - s.at() <= UNKNOWN_AFTER;
    }

    boolean anyLurks(long now) { return seen.keySet().stream().anyMatch(b -> lurks(b, now)); }
}
