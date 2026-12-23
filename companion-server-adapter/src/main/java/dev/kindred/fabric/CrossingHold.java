package dev.kindred.fabric;

/**
 * In plain terms: how long a player with nothing to eat holds at its portal to the Nether for food before it goes through anyway: a
 * whole day's light to look in. A climb out for food that gains no height is let be for a while, so it does something else meanwhile.
 *
 * Technical: F-25c4ea1, from F-25c6j1. The clocks of {@code StrongholdLeg}'s crossing hold, with no Minecraft types. It gives up after {@code light}
 * ticks of daylight held, read from the world's own clock, so a night, or one slept through, counts nothing. F-25c6j1's two other clocks, no step toward food
 * and a climb without gain, each {@code idle} ticks, ended 17 of e40c14's 18 holds that were given up. They no longer do: with no step toward food the hold's other work has the player,
 * and so for {@code rest} ticks after {@code idle} ticks spent in climb steps since the hold's highest Y last rose (paused through any other step,
 * cleared only by a gain). It gives up early only with nothing at all to do (the lead's ruling): {@code nothing} ticks of daylight on end with no task, a climb that
 * gains no height being none. And fed by a hunt whose meat is all eaten, it is over once a look after the meal has ended with no game ({@link #ate},
 * {@link #looked}). It counts the ticks it had no task, for the line at its end.
 */
final class CrossingHold {
    /** The kind of step the hold took on a pass: a climb out for food, another step toward food, other work, or none. */
    enum Step { CLIMB, OTHER, WORK, NONE }

    /** A day of the world's clock, and how much of it from its start is light. */
    static final long DAY = 24_000, LIGHT = 12_000;

    private final long light, nothing, idle, rest;
    private long since = -1, lastPass, lastClock, lit, idled, climbing, restUntil, litSinceTask;
    private Step last;
    private int topY;
    private boolean ate, looked;

    CrossingHold(long light, long nothing, long idle, long rest) {
        this.light = light;
        this.nothing = nothing;
        this.idle = idle;
        this.rest = rest;
    }

    /** Whether a hold is on. */
    boolean held() { return since >= 0; }

    /** The hold over: fed, out of the Overworld or not going through. */
    void reset() { since = -1; }

    /** The highest Y its feet reached in this hold. */
    int topY() { return topY; }

    /** Whether to look for food now: not while its climb out rests. */
    boolean looks(long now) { return since < 0 || now >= restUntil; }

    /** How long it has held as of its last pass, how much of that by day, and how much with no task. */
    long ticks() { return since < 0 ? 0 : lastPass - since; }
    long lit() { return lit; }
    long idled() { return idled; }

    /** It has eaten in this hold: a look after this meal is wanted before a full bar lets it through. */
    void ate() {
        if (since < 0) return;
        ate = true;
        looked = false;
    }

    /** A look for food has ended, or there was none to take by day. */
    void looked() { looked = ate; }

    /** Fed by what it ate in this hold, and a look since found nothing more. */
    boolean fedAndLooked() { return since >= 0 && ate && looked; }

    /** The light there has been from the clock's start to {@code clock}. */
    static long lightTo(long clock) {
        return Math.floorDiv(clock, DAY) * LIGHT + Math.min(Math.floorMod(clock, DAY), LIGHT);
    }

    /** STAGED, for fixtures: this much light held already. */
    void litForFixtures(long ticks) { lit = ticks; }

    /**
     * A pass of the hold at tick {@code now}, the world's clock at {@code clock}, its feet at {@code y}, taking {@code step}: why it gives up, or null to hold on. The
     * time since the last pass went to the step taken then.
     */
    String pass(long now, long clock, int y, Step step) {
        if (since < 0) {
            since = lastPass = now;
            lastClock = clock;
            lit = idled = climbing = litSinceTask = 0;
            ate = looked = false;
            restUntil = now;
            topY = y;
            last = null;
        }
        long spent = now - lastPass;
        if (last == Step.NONE) idled += spent;
        if (step == Step.CLIMB) climbing += spent;
        // No more than the ticks that passed: a night slept through, or a clock set on, is no light it had to look in.
        long day = Math.clamp(lightTo(clock) - lightTo(lastClock), 0, spent);
        lit += day;
        // The daylight since it last had something to do.
        litSinceTask = last == Step.NONE || last == Step.CLIMB ? litSinceTask + day : 0;
        lastPass = now;
        lastClock = clock;
        last = step;
        if (y > topY) {
            topY = y;
            climbing = 0;
            if (step == Step.CLIMB) litSinceTask = 0;
        }
        if (lit >= light) return light + " ticks of daylight held";
        if (litSinceTask >= nothing && (step == Step.NONE || step == Step.CLIMB)) return "nothing to do in " + nothing + " ticks of daylight";
        if (step == Step.CLIMB && climbing >= idle) {
            climbing = 0;
            restUntil = now + rest;
        }
        return null;
    }
}
