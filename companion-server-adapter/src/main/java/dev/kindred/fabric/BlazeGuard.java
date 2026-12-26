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
     * Whether a second blaze is known of (the lead's rule): two different ones seen alive in this hurt spell, however far apart in time, or a fireball come
     * from elsewhere than the ones in sight; until it has seen one die. A shield keeps off one side, and its own blocks hiding one is just when a player
     * remembers it. Forgotten after 100 ticks out of sight, the shield came back with the second still about.
     */
    boolean second() { return seen.size() > 1 || elsewhere; }
    private boolean elsewhere;
    private final java.util.Set<UUID> fallen = new java.util.HashSet<>();

    /** A fireball seen to come, or felt, that no blaze in its sight shot. */
    void shotFromElsewhere() { elsewhere = true; }

    /** It sees {@code blaze} die: one fewer to know of. */
    void fell(UUID blaze) {
        if (!fallen.add(blaze)) return;
        seen.remove(blaze);
        elsewhere = false;
    }

    /**
     * Whether a fireball at {@code ball}, {@code age} ticks out and going along {@code way}, can have come from a blaze whose middle is at {@code from} now: a small
     * fireball flies straight, so back along its way, with what the blaze can have moved since.
     */
    static boolean from(net.minecraft.util.math.Vec3d ball, net.minecraft.util.math.Vec3d way, int age, net.minecraft.util.math.Vec3d from) {
        if (way.lengthSquared() < 1.0E-6) return true;
        var back = way.normalize().multiply(-1);
        double along = Math.max(0, from.subtract(ball).dotProduct(back));
        return ball.add(back.multiply(along)).distanceTo(from) <= FROM_NEAR + MOVES * age;
    }
    private static final double FROM_NEAR = 2, MOVES = 0.3;

    /** Whether a blow has only just come, so that the shield may come down for a swing. */
    boolean mayStrike(long now) { return now - blowAt <= SWING_AFTER; }

    void forget() {
        seen.clear();
        elsewhere = false;
        fallen.clear();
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
