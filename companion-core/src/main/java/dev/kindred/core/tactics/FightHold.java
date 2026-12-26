package dev.kindred.core.tactics;

/**
 * The hold that keeps a badly hurt player in a fight it has no way off from (F-25c4dh7, F-25c4dh12): one predicate for the
 * fight the plan gives ({@code defend}) and for the running fight's break-off ({@code stopFor}), so the two cannot disagree.
 * Pure and deterministic.
 *
 * <p>Held while the hold lasts and a mob on foot is in reach or close behind (within four): a zombie its own punch knocked
 * to 3.0 to 4.0, or seen from the top of its jump for a critical, is still the fight. Two things start or extend it: a
 * back-off that ended with the mob still in reach (F-25c4dh7), and a back-off refused, for any reason, with a mob on foot in
 * reach (F-25c4dh12). A refusal with none in reach starts nothing: cover and the pinched hold stay as they were.
 */
public final class FightHold {
    /** How long a hold lasts from the back-off that started it, in ticks. */
    public static final long HOLD = 200;

    private FightHold() {
    }

    /**
     * The hold's end after a back-off refused at {@code now}: extended to {@code now + HOLD} when a mob on foot is in reach,
     * else {@code until} as it was.
     */
    public static long afterRefusal(long until, long now, boolean mobOnFootInReach) {
        return mobOnFootInReach ? Math.max(until, now + HOLD) : until;
    }

    /** Whether a refusal at {@code now} with a mob on foot in reach as given starts or extends the hold. */
    public static boolean holdsOnRefusal(long until, long now, boolean mobOnFootInReach) {
        return afterRefusal(until, now, mobOnFootInReach) != until;
    }

    /**
     * Held to fight at {@code now}: the hold not over, and a mob on foot in reach or one after it within four. Ends on
     * F-25c4dh7's terms: at {@code until}, or once none is in reach or within four.
     */
    public static boolean held(long now, long until, boolean onFootInReach, boolean huntedOnFootWithinFour) {
        return now < until && (onFootInReach || huntedOnFootWithinFour);
    }

    /**
     * Whether a hold set by a refused back-off is one still in its fight as it runs out: a blow given or taken within the hold, {@code blowAgo}
     * ticks back, a mob on foot in reach or after it within four, and no way out of its own making headway. Never one whose end has
     * already found a way off ({@code wayFound}): let go to back off, it is not held again a few steps on for the cell it has got to. The
     * caller asks besides that there is still no way off.
     */
    public static boolean goesOn(long blowAgo, boolean near, boolean wayOutUnderWay, boolean wayFound) {
        return !wayFound && blowAgo >= 0 && blowAgo < HOLD && near && !wayOutUnderWay;
    }
}
