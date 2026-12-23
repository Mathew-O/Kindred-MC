package dev.kindred.fabric;

/**
 * In plain terms: hurt with a blaze in sight, once the player has decided to get out of the blaze's sight, a walk or other
 * work still under way stops, so the move out of its sight starts at once; a defence under way is never stopped by it.
 *
 * Technical: F-25c6i3f3, the lead's design (A). A running skill goes on until `stopFor` stops it, and with a blaze the only
 * threat below six health nothing did: in the ×40's main-3/run-5 "Explore east for blazes" went on about 6 cells toward
 * the blaze after the withdraw was decided, and it was fireballed. Pure: the campaign reads the world and passes the facts.
 */
final class BlazeWalkStop {
    /** The hurt spell's steps out of a blaze's sight and behind cover from it (F-25c6i3f), here so the rule stays pure. */
    static final java.util.List<String> WITHDRAW_STEPS = java.util.List.of("Withdraw out of the blaze's sight", "Keep behind cover from blaze", "Out of the blaze's sight");

    /**
     * Its steps home through the portal, by how their labels begin: the hurt spell's walk home for food (F-25c6i3a), and the
     * trip's own way back, with rods and pearls too ({@code StrongholdLeg.enterPortal}: its walks, ways made and climb to the
     * portal, and the crossing itself). The plan's "Back through the portal with rods and pearls" is its reason, not a label.
     */
    static final java.util.List<String> HOME_STEPS = java.util.List.of("Back through the portal", StrongholdLeg.TO_PORTAL, "Make a way to the portal",
            "Make a way into the portal", StrongholdLeg.CLIMB_TO_PORTAL, StrongholdLeg.STEP_UP_INTO, PortalRunCampaign.INTO_PORTAL,
            PortalRunCampaign.IN_PORTAL, "Step out of the portal to cross back");

    /** The stop's reason, said through the shared cancellation barrier. */
    static final String REASON = "Hurt in a blaze's sight; out of it first";

    /** The stop's reason for any other mob it has decided to get away from (F-25c4ey2). */
    static final String MOB_REASON = "Badly hurt and in a mob's sight; what it decided first";
    /** Ticks the same mob does not stop a second walk for, so that work and getting away cannot take turns (F-25c4ey2). */
    static final int MOB_HOLD = 100;
    private static final java.util.regex.Pattern AWAY_FROM = java.util.regex.Pattern.compile("^(?:Back off|Take cover|Run) from (\\w+)");

    private BlazeWalkStop() {
    }

    /**
     * Whether {@code running} stops: in the hurt spell, a blaze in sight, the goal's latest step a blaze withdraw, blaze cover
     * or a step home through its portal, and the running task neither such a step nor a defence step.
     */
    static boolean stops(boolean hurtSpell, boolean blazeInSight, String latest, String running, boolean runningDefence) {
        return hurtSpell && blazeInSight && latest != null && blazeAway(latest) && running != null && !blazeAway(running) && !runningDefence;
    }

    /**
     * The kind of mob whose sight ends a running walk, or null (F-25c4ey2): badly hurt, the goal's latest step gets away from it by
     * name, and the walk is work. Under six health a walk ended only for a mob on foot in reach: with a skeleton shooting, the plan
     * said take cover and the walk out to look for animals went on, 8 to 145 ticks, to the player's death in 9 of 163 deaths. A walk
     * alone: a break, a placement, a stair and a meal under way are never ended, nor a step home through its portal, a climb's step up,
     * or a defence. In the Overworld the walk to the portal is work, often a hundred blocks of it, and ends as any other: home is
     * on this side. The last steps into it and the ways made to it do not. A blaze has its own rule ({@link #stops}).
     */
    static String stopsForMob(boolean badlyHurt, boolean nether, String latest, String runningSkill, String running, boolean runningDefence) {
        if (!badlyHurt || latest == null || running == null || runningDefence || !"native_goto".equals(runningSkill)) return null;
        boolean toWork = !nether && running.startsWith(StrongholdLeg.TO_PORTAL);
        if (blazeAway(running) && !toWork || running.endsWith(": step up")) return null;
        var from = AWAY_FROM.matcher(latest);
        return from.find() && !from.group(1).equals("blaze") ? from.group(1) : null;
    }

    /**
     * A blaze withdraw or blaze cover step, by its label ({@link #WITHDRAW_STEPS}, F-25c6i3's cover and rest), or a step home
     * through its portal ({@link #HOME_STEPS}). Without the last, the walk home was stopped for a cell out of the blaze's
     * sight on its way, in 15 of 20 runs of the withdraw fixture, and two players were fireballed waiting there.
     */
    static boolean blazeAway(String label) {
        return WITHDRAW_STEPS.stream().anyMatch(label::startsWith) || HOME_STEPS.stream().anyMatch(label::startsWith)
                || label.startsWith("Take cover from blaze") || label.startsWith("Rest behind cover from blaze");
    }
}
