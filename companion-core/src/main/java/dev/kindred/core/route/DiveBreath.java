package dev.kindred.core.route;

/** Whether a breath covers a swim down and on under water (F-25c4eo). */
public final class DiveBreath {
    /**
     * Ticks a block takes, swimming down and swimming along or up with the head under. Down, the push of a held sneak
     * reaches 0.24 blocks a tick in falling water, some 4.4 ticks a block from a standing start over 15 (measured on the
     * staged fall), and 0.19 by vanilla's figures in still water, 5.4; without it a body sinks at 0.09.
     */
    public static final int DOWN_TICKS = 6, ALONG_TICKS = 12;
    /**
     * Two blocks down falling water, in ticks: 4.4 a block measured, from a standing start and all. A fall 47 high costs some 210 of the
     * 300 so; reckoned as still water it was out of reach, and 8675309 Echo floated at its top for three hours.
     */
    public static final int DOWN_FALLING_TWO = 9;
    /** Breath kept back, in ticks. */
    public static final int KEPT = 60;

    private DiveBreath() { }

    /**
     * @param air the breath left, in ticks
     * @param down blocks of the way that go down, {@code along} the rest, up to where the head is next out of the water
     * @param out whether the way comes to such a place at all; if not, the way back is counted too
     * @param back blocks it has swum under water since its last air: part of that way back. Without it, a way down made a leg at
     *             a time was within its breath at every leg, and the swim up from its foot was not
     */
    public static boolean covers(int air, int down, int along, boolean out, int back) {
        return covers(air, down, 0, along, out, back);
    }

    /** As {@link #covers(int, int, int, boolean, int)}, {@code falling} of the blocks down in falling water. */
    public static boolean covers(int air, int down, int falling, int along, boolean out, int back) {
        int need = (down - falling) * DOWN_TICKS + (falling * DOWN_FALLING_TWO + 1) / 2 + along * ALONG_TICKS;
        if (!out) need += (down + along + Math.max(0, back)) * ALONG_TICKS;
        return need + KEPT <= air;
    }

    /** Whether {@code air} ticks of breath cover the way back, {@code blocks} long, with the same kept. */
    public static boolean back(int air, int blocks) {
        return blocks * ALONG_TICKS + KEPT <= air;
    }

    /** Ticks a point of health lasts once the breath is gone: 2 go every 20 ticks. */
    public static final int HEALTH_TICKS = 10;

    /**
     * Ticks a block takes on a swim for air of five blocks or more, its head under: the median of 19 such swims in the fixtures and on 505 Sol,
     * 9.95, rounded up; along a passage 19 blocks took 189 (F-25c4fw). A figure on the safe side, as {@link #ALONG_TICKS} is for a dive, is not
     * safe here: it calls air out of reach that it would live to. Shorter swims took some 12, the setting off in them.
     */
    public static final int TO_AIR_TICKS = 10;

    /** Whether it goes on to air it remembers {@code ahead} blocks on, not back to its last {@code behind}: its breath alone gets there, or that is no farther (F-25c4fw). */
    public static boolean on(int air, int ahead, int behind) {
        return (long) ahead * TO_AIR_TICKS <= Math.max(0, air) || ahead <= behind;
    }

    /** Whether it is alive when it has swum {@code blocks} with its head under, on its breath and then on its health (F-25c4fw). */
    public static boolean alive(int air, float health, int blocks) {
        return (long) blocks * TO_AIR_TICKS <= Math.max(0, air) + (long) (HEALTH_TICKS * health);
    }
}
