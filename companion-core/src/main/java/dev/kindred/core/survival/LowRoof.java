package dev.kindred.core.survival;

/**
 * In plain terms: when a player losing to an enderman stops trading blows with it and gets under a low roof instead, where the
 * enderman, nearly three blocks tall, can't get at it, and strikes it from there.
 *
 * Technical: F-25c6i17a and b, one rule. With an enderman after it and under {@link #LOSING} health the player goes under its
 * roof, however little the enderman has left. In the stage of looking for pearls it goes under one as well with an enderman in
 * sight and too little health to begin a hunt ({@link PearlHunt}). STAGED and counted: 280 of 280 endermen killed so and no
 * player dead; before it 9 of 70, and 30 players dead. Pure: no Minecraft types, no state.
 */
public final class LowRoof {
    /** Under this health, with an enderman after it, it is losing: some three of its blows on easy in an iron chestplate. */
    public static final float LOSING = 10;

    /** Why it goes under a roof, or that it doesn't. */
    public enum Why { NOT, LOSING, FOR_ITS_PEARL }

    /**
     * @param after  an enderman is after the player
     * @param wanted one in sight whose pearl is wanted, in the stage of looking for them, the hunt held off for its health
     */
    public static Why why(boolean after, float health, boolean wanted) {
        if (after && health < LOSING) return Why.LOSING;
        return wanted ? Why.FOR_ITS_PEARL : Why.NOT;
    }

    private LowRoof() {}
}
