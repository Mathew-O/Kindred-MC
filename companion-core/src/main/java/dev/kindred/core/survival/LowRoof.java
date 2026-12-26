package dev.kindred.core.survival;

/**
 * In plain terms: when a player losing to an enderman stops trading blows with it and gets under a low roof instead, where the
 * enderman, nearly three blocks tall, can't get at it, and strikes it from there.
 *
 * Technical: F-25c6i17a and b, one rule. With an enderman after it and under {@link #LOSING} health the player goes under its
 * roof, however little the enderman has left: finished in the open two blows from its end, STAGED, it killed 2 of 21 players and
 * left 4 at a blow's edge; from under the roof none. In the stage of looking for pearls it goes under one as well with an
 * enderman in sight and too little health to begin a hunt ({@link PearlHunt}). Pure: no Minecraft types, no state.
 */
public final class LowRoof {
    /** Under this health, with an enderman after it, it is losing. STAGED at 5, 9 and 13: 35 of 60 died as it was. */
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
