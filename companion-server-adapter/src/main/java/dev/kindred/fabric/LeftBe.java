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

    /** Fit to meet it: {@link PortalRunCampaign#LEFT_BE_HEALTH} health or more, a sword or an axe in its hotbar, no other hoglin (or zoglin) within 16. */
    static boolean fitToMeet(float health, boolean armed, int otherHoglins) {
        return health >= PortalRunCampaign.LEFT_BE_HEALTH && armed && otherHoglins == 0;
    }
}
