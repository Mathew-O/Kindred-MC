package dev.kindred.fabric;

/**
 * In plain terms: how long a player with nothing to eat holds at its portal to the Nether for food before it goes through anyway: a
 * whole day's light to look in. A climb out for food that gains no height is let be for a while, so it does something else meanwhile.
 *
 * Technical: F-25c4ea1, from F-25c6j1. The clocks of {@code StrongholdLeg}'s crossing hold, with no Minecraft types. It gives up after {@code light}
 * ticks of daylight held, read from the world's own clock, so a night, or one slept through, counts nothing. F-25c6j1's two other clocks, no step toward food
 * and a climb without gain, each {@code idle} ticks, ended 17 of e40c14's 18 holds that were given up. They no longer do: with no step toward food the hold's other work has the player,
 * once none has come for {@value #NO_LOOK} ticks, and keeps it for {@code rest}: turn and turn about, a climb out and a mine for iron undid each other. So too for {@code rest} ticks after {@code idle} ticks spent in climb steps since the hold's highest Y last rose (paused through any other step,
 * cleared only by a gain). It gives up early only once it gets nowhere (the lead's ruling): {@code nothing} ticks of daylight on end
 * with nothing gained by whatever it did, as {@link HoldGains} has it. And fed by a hunt whose meat is all eaten, it is over once one whole look begun after the meal has ended with no game, or its food
 * bar has fallen to {@value #BURNT_TO} ({@link #ate}, {@link #looked}, {@link #fedEnough}): more looking burns the food it ate. It counts the ticks it had no task, for the line at its end.
 */
final class CrossingHold {
    /** The kind of step the hold took on a pass: a climb out for food, that climb by night (F-25c4ea5), another step toward food, other work, or none. */
    enum Step { CLIMB, NIGHT_CLIMB, OTHER, WORK, NONE }

    /** A day of the world's clock, and how much of it from its start is light. */
    static final long DAY = 24_000, LIGHT = 12_000;

    /** How long there is no step toward food before its other work begins. */
    static final int NO_LOOK = 100;

    private final long light, nothing, idle, rest;
    private long since = -1, lastPass, lastClock, lit, idled, climbing, restUntil, litSinceGain;
    private Step last;
    private int topY;
    private boolean ate, looked;
    private long noLookSince = -1;
    /** The night, by the world's day, its climb by night was last begun in, and the highest its feet have been on it since (F-25c4ea5). */
    private long nightOf = -1;
    private int nightTop;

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

    /** Whether its other work may have it now: the look for food rests, or has given nothing for a while. {@code food}: it gives a step now. */
    boolean works(long now, boolean food) {
        if (food) {
            noLookSince = -1;
            return false;
        }
        if (since >= 0 && now < restUntil) return true;
        if (noLookSince < 0) noLookSince = now;
        return now - noLookSince >= NO_LOOK;
    }

    /** How long it has held as of its last pass, how much of that by day, and how much with no task. */
    long ticks() { return since < 0 ? 0 : lastPass - since; }
    long lit() { return lit; }
    long idled() { return idled; }

    /**
     * It has eaten in this hold, its bar {@code food} since: a look after this meal is wanted before it is let through. A meal that leaves the bar at {@value #BURNT_TO}
     * or less opens no way: let through on it, it would never have looked, and be a point from being called home.
     */
    void ate(int food) {
        if (since < 0 || food <= BURNT_TO) return;
        ate = true;
        looked = false;
    }

    /** From this on, unhurt, a meal in a hold is kept for the way through: the bar still heals and sprints without it. */
    static final int KEEPS_AT = 17;

    /**
     * Whether what it holds to eat is kept for the way through (F-25c4ea1), its bar {@code food}: with food in its bag it goes, and there the meal is worth most. Eaten at 17 it left a full bar, an empty bag and
     * the hold on again: 114 of the 178 meals in e40c15's holds.
     */
    boolean keepsMeal(int food, boolean hurt) { return held() && food >= KEEPS_AT && !hurt; }

    /** Its food bar at this or less after a meal, it looks no longer: one point more, and the way home would call it back (the lead's ruling). */
    static final int BURNT_TO = 8;

    /** One whole look begun after the meal has ended by itself, never one refused or cut short. */
    void looked() { looked = ate; }

    /** Fed by what it ate in this hold, and no more to be got by looking: a look since found nothing, or its bar has burnt down. Not at {@link StrongholdLeg#HUNGRY_CROSSING} or less. */
    boolean fedEnough(int food) { return since >= 0 && ate && food > StrongholdLeg.HUNGRY_CROSSING && (looked || food <= BURNT_TO); }

    /** The light there has been from the clock's start to {@code clock}. */
    static long lightTo(long clock) {
        return Math.floorDiv(clock, DAY) * LIGHT + Math.min(Math.floorMod(clock, DAY), LIGHT);
    }

    /** STAGED, for fixtures: this much light held already. */
    void litForFixtures(long ticks) { lit = ticks; }

    /**
     * A pass of the hold at tick {@code now}, the world's clock at {@code clock}, its feet at {@code y}, taking {@code step}, {@code gained} something since the last pass: why it gives up, or null to hold on. The
     * time since the last pass went to the step taken then.
     */
    String pass(long now, long clock, int y, Step step, boolean gained) {
        if (since < 0) {
            since = lastPass = now;
            lastClock = clock;
            lit = idled = climbing = litSinceGain = 0;
            ate = looked = false;
            restUntil = now;
            topY = y;
            nightOf = -1;
            last = null;
        }
        long spent = now - lastPass;
        if (last == Step.NONE) idled += spent;
        if (step == Step.CLIMB || step == Step.NIGHT_CLIMB) climbing += spent;
        // By night its gain is from where that climb began, that night or after its last rest: up by day and down again in the same hold, it
        // climbed block after block far below its old top, and rested all the same (F-25c4ea5). By day as it was.
        if (step == Step.NIGHT_CLIMB) {
            long night = Math.floorDiv(clock, DAY);
            if (nightOf != night) {
                nightOf = night;
                nightTop = y;
                climbing = 0;
            } else if (y > nightTop) {
                nightTop = y;
                climbing = 0;
            }
        }
        // No more than the ticks that passed: a night slept through, or a clock set on, is no light it had to look in.
        // A clock that keeps pace says how much of the time was light; one held still or set back, only whether it is light now.
        long day = clock - lastClock >= spent ? Math.min(lightTo(clock) - lightTo(lastClock), spent) : Math.floorMod(clock, DAY) < LIGHT ? spent : 0;
        lit += day;
        litSinceGain = gained ? 0 : litSinceGain + day;
        lastPass = now;
        lastClock = clock;
        last = step;
        if (y > topY) {
            topY = y;
            climbing = 0;
        }
        if (lit >= light) return light + " ticks of daylight held";
        if (litSinceGain >= nothing) return "nothing gained in " + nothing + " ticks of daylight";
        if (step == Step.WORK && now >= restUntil) restUntil = now + rest;
        if ((step == Step.CLIMB || step == Step.NIGHT_CLIMB) && climbing >= idle) {
            climbing = 0;
            nightOf = -1;
            restUntil = now + rest;
        }
        return null;
    }
}
