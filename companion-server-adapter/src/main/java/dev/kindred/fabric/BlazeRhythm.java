package dev.kindred.fabric;

/**
 * In plain terms: a blaze burns for three seconds before it shoots three fireballs, then rests for five. A player close to one swings while it is dark, and
 * has its shield up for the shots.
 *
 * Technical: F-25c6i15. In the pinned 1.21.1 ({@code BlazeEntity.ShootFireballGoal}) a blaze with its target in sight lights up ({@code isOnFire}) 60 ticks
 * before the first of three fireballs, six ticks apart, goes dark six ticks after the third and rests 100. Pure: it is told what the player sees of one blaze,
 * a tick at a time, and nothing else counts.
 */
final class BlazeRhythm {
    /** How long aflame before the shield is due. Till then there is time for a blow or two; what is left covers the ticks a shield is up before it guards. */
    static final int LATE = 50;
    /** Aflame longer than this, its shots kept back, it only burns: then it is fought as before. */
    static final int GIVEN_UP = 160;
    private static final int SHOT_BEFORE_DARK = 6, LANDED = 4;

    /** After a shot is seen, how long another of the same round may still come, or this one land. */
    static final int BETWEEN = 12;
    private long shotAt = Long.MIN_VALUE / 2;
    private long seenAt = Long.MIN_VALUE / 2, litAt = Long.MIN_VALUE / 2, darkAt = Long.MIN_VALUE / 2;
    private boolean aflame, dawn;
    private double darkOff, seenOff;
    /** The way a shot takes as long over as the shield's {@link #LATE} is reckoned for: from further off it comes later, and there is time to close in. */
    private static final int NEAR = 3;

    /** The blaze seen at {@code now}, aflame or dark, {@code off} blocks away. */
    void saw(long now, boolean lit, double off) {
        if (lit && !aflame) {
            litAt = now;
            dawn = now - seenAt <= 2; // Seen dark a moment ago: it lit up before the player's eyes. Otherwise since when is not known.
        }
        if (!lit && aflame) {
            darkAt = now;
            darkOff = off;
        }
        aflame = lit;
        seenOff = off;
        seenAt = now;
    }

    /** When it was seen to light up last: of two due, the one lit first shoots first (F-25c6i23). */
    long litAt() { return litAt; }

    /** A small fireball seen in the air and near at {@code now}. */
    void shot(long now) { shotAt = now; }

    /**
     * Whether the shield is due: its shots may be next, or the last one still in the air. Met already alight, how far its round has gone is not known: then only
     * from the first shot seen. Nor out of its sight, but for a shot already on its way: a blaze shoots at nothing it can't see, and one that lit up and went behind a
     * pillar had the player stand there till the fight was lost. A shot takes eight ticks over three blocks, a shield five to guard; waited out from the start, a fight was 75 ticks longer.
     */
    boolean due(long now) {
        if (aflame) return now - litAt <= GIVEN_UP && (now - shotAt <= BETWEEN || dawn && now - litAt >= LATE + Math.max(0, flight(seenOff) - flight(NEAR)) && now - seenAt <= 1);
        return now - darkAt <= inTheAir(darkOff);
    }

    /** How long after it goes dark, {@code off} blocks away, its last fireball may still land: one starts at 0.1 a tick, gains 0.1 and keeps 0.95 of it. */
    static int inTheAir(double off) {
        return Math.max(0, flight(off) - SHOT_BEFORE_DARK) + LANDED;
    }

    /** Ticks a fireball takes over {@code off} blocks. */
    static int flight(double off) {
        double at = 0, speed = 0.1;
        int ticks = 0;
        for (; at < off && ticks < 60; ticks++) {
            at += speed;
            speed = (speed + 0.1) * 0.95;
        }
        return ticks;
    }
}
