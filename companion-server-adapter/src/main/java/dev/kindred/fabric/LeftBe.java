package dev.kindred.fabric;

/**
 * F-25c6p25's rule without the world, for {@code PortalRunCampaign.leftBe}: a hoglin a treed spell gave up on is left be
 * beyond {@link PortalRunCampaign#HOGLIN_CLOSE} (main's rule), and within it only while neither can reach the other and the
 * player is fit to meet it, which is asked last.
 */
final class LeftBe {
    private LeftBe() {
    }

    static boolean leftBe(boolean givenUp, double squaredDistance, boolean outOfItsReach, boolean inArmsReach, java.util.function.BooleanSupplier fit) {
        if (!givenUp) return false;
        if (squaredDistance > PortalRunCampaign.HOGLIN_CLOSE * PortalRunCampaign.HOGLIN_CLOSE) return true;
        return outOfItsReach && !inArmsReach && fit.getAsBoolean();
    }

    /** The armour a player needs to walk down to it. */
    static final int ARMOUR = 7;

    /**
     * Fit to meet it: {@link PortalRunCampaign#LEFT_BE_HEALTH} health or more, armour {@value #ARMOUR} or more, an iron sword
     * or axe or better in its hotbar, no other hoglin (or zoglin) within 16. Drawn from e40c18 to e40c21: of the fights with
     * one hoglin alone begun at 14 health or more, 17 with iron or better and armour 7 or more, none dead and none under 6;
     * 8 with iron and armour 5 or 6, one dead; 18 with stone, two dead.
     */
    static boolean fitToMeet(float health, int armour, boolean ironArmed, int otherHoglins) {
        return health >= PortalRunCampaign.LEFT_BE_HEALTH && armour >= ARMOUR && ironArmed && otherHoglins == 0;
    }
}
