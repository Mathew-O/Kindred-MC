package dev.kindred.fabric;

/**
 * In plain terms: remembers whether a blaze fight is running, and whether the player has found it has nothing to heal behind.
 * Finding that out never lets a fight already running go on longer than it should.
 *
 * Technical: F-25c4fh, after its first count: a healing spell given up during a running fight ruled out breaking that fight
 * off by the counted health for the rest of it, in 12 of 40 runs. Whether a fight may be broken off so is now fixed as it
 * starts ({@link #started}), and nothing but its end changes it. Pure: ticks are passed in.
 */
final class BlazeFightRule {
    private boolean on, breakable = true, notTillWell;
    private long notBefore = Long.MIN_VALUE, openSince = Long.MIN_VALUE;

    /** A blaze fight starts. Begun with healing ruled out, it is not broken off by the counted health: it would only be given again. */
    void started(long tick) {
        on = true;
        breakable = !ruledOut(tick);
        openSince = Long.MIN_VALUE;
    }

    void ended() { on = false; }

    /** Whether a blaze fight runs: no healing spell is begun or gone on with meanwhile. */
    boolean on() { return on; }

    /** Nothing to get behind: it fights, and is not asked again for {@link BlazeWorn#NEITHER_FOR} ticks. */
    void nothingToGetBehind(long tick) {
        notBefore = tick + BlazeWorn.NEITHER_FOR;
        openSince = Long.MIN_VALUE;
    }

    /** Healing brought it nothing: not again till it is well. */
    void noGain() { notTillWell = true; }

    /** At or over {@link BlazeWorn#BEGIN} counted. */
    void well() { notTillWell = false; }

    /** Whether healing first is ruled out now. */
    boolean ruledOut(long tick) { return notTillWell || tick < notBefore; }

    /** Whether the running fight is broken off for the fire to come. */
    boolean breaksOff(float counted, boolean blazeInReach) {
        return on && breakable && BlazeWorn.breaksOff(counted, blazeInReach);
    }

    /** Out of the blaze's sight, a block going up or a hidden cell found: the clock of {@link #openTooLong} stops. */
    void sheltered() { openSince = Long.MIN_VALUE; }

    /** In its sight with a block in hand and no cover found: whether for {@link BlazeWorn#OPEN_FOR} ticks on end by now. */
    boolean openTooLong(long tick) {
        if (openSince == Long.MIN_VALUE) openSince = tick;
        return tick - openSince >= BlazeWorn.OPEN_FOR;
    }
}
