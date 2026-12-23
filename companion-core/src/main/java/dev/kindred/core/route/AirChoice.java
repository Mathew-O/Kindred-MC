package dev.kindred.core.route;

/**
 * Its head under and rock straight over it, swim for the air it knows or dig (F-25c4et): settled once, on the breath it has at that
 * moment, and kept until it is done or has had its time, twice what the swim takes. The breath a dig itself uses up does not take it
 * back halfway, nor does a swim turn to a dig on its way. A swim that has had its time leaves the dig its turn.
 */
public final class AirChoice {
    private long digging = Long.MIN_VALUE, digUntil = Long.MIN_VALUE, swimUntil = Long.MIN_VALUE, swimSpent = Long.MIN_VALUE;
    /** How long a swim that got nowhere leaves the dig its turn, in ticks. */
    static final int DIG_TURN = 200;
    /** Ticks of breath a swim begun may fall short of its way before it is settled again. */
    static final int SLACK = 60;

    /** Its head out of the water, or its breath not short: nothing is settled. */
    public void over() { digging = digUntil = swimUntil = swimSpent = Long.MIN_VALUE; }

    /** Whether it swims for air it knows {@code blocks} off: on its way already, or {@code air} ticks of breath swim that far. */
    public boolean swims(long now, int air, int blocks) {
        if (blocks <= 0 || blocks >= AirMemory.LONGEST || now < digUntil) return false;
        // As it swims its breath and its way shorten together: a good deal less breath than its way wants is something else.
        if (now < swimUntil && blocks * AirMemory.SWIM_TICKS <= air + SLACK) return true;
        if (now >= swimUntil && now < swimSpent) return false;
        return blocks * AirMemory.SWIM_TICKS <= air;
    }

    /** It sets out for air {@code blocks} off, or goes on. */
    public void swimming(long now, int blocks) {
        if (now < swimUntil) return;
        swimUntil = now + 2L * Math.min(blocks, AirMemory.LONGEST) * AirMemory.SWIM_TICKS;
        swimSpent = swimUntil + DIG_TURN;
    }

    /** Whether it digs {@code block}: begun on already, or {@code air} covers its {@code ticks} and then a swim of {@code blocks}. */
    public boolean digs(long now, long block, int ticks, int blocks, int air) {
        if (now < digUntil) return block == digging;
        return AirMemory.reaches(air, blocks, ticks);
    }

    /** It begins on {@code block}, or goes on. */
    public void digging(long now, long block, int ticks) {
        if (now < digUntil && block == digging) return;
        digging = block;
        digUntil = now + ticks + AirMemory.KEPT;
    }
}
