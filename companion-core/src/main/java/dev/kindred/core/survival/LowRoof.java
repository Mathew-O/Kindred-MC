package dev.kindred.core.survival;

/**
 * In plain terms: when a player losing to an enderman stops trading blows with it and gets under a low roof instead, where the
 * enderman, nearly three blocks tall, can't get at it, and strikes it from there.
 *
 * Technical: F-25c6i17a and b, one rule. With an enderman after it and under {@link #LOSING} health the player goes under its
 * roof; but it finishes one that {@link #FINISH_BLOWS} blows end, if it can itself take one more. In the stage of looking for
 * pearls it goes under one as well with an enderman in sight and too little health to begin a hunt ({@link PearlHunt}).
 * Pure: no Minecraft types, no state.
 */
public final class LowRoof {
    /** Under this health, with an enderman after it, it is losing. STAGED at 5, 9 and 13: 35 of 60 died as it was. */
    public static final float LOSING = 10;
    /** An enderman this many blows from its end is finished where it stands. */
    public static final int FINISH_BLOWS = 2;
    /** What an enderman's blow takes with none felt yet: seven, its strength on normal, before armour. */
    public static final float BLOW = 7;

    /** Why it goes under a roof, or that it doesn't. */
    public enum Why { NOT, LOSING, FOR_ITS_PEARL }

    /**
     * @param after      an enderman is after the player
     * @param lastBlow   the health its last blow took, or {@link #BLOW} with none felt yet
     * @param foeHealth  the enderman's health as the player believes it
     * @param lastLanded what the player's last blow on it took, or 0 with none landed yet
     * @param wanted     one in sight whose pearl is wanted, in the stage of looking for them, the hunt held off for its health
     */
    public static Why why(boolean after, float health, float lastBlow, double foeHealth, double lastLanded, boolean wanted) {
        if (after && health < LOSING) return finishes(health, lastBlow, foeHealth, lastLanded) ? Why.NOT : Why.LOSING;
        return wanted ? Why.FOR_ITS_PEARL : Why.NOT;
    }

    /** Two blows from its end, and the player able to take one more of its own. */
    static boolean finishes(float health, float lastBlow, double foeHealth, double lastLanded) {
        return lastLanded > 0 && health > lastBlow && blows(foeHealth, lastLanded) <= FINISH_BLOWS;
    }

    /** How many blows of {@code each} end {@code health}. */
    public static int blows(double health, double each) {
        return each <= 0 ? Integer.MAX_VALUE : (int) Math.ceil(health / each - 1.0E-6);
    }

    private LowRoof() {}
}
