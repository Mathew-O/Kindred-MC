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

    private BlazeWalkStop() {
    }

    /**
     * Whether {@code running} stops: in the hurt spell, a blaze in sight, the goal's latest step a blaze withdraw, blaze cover
     * or a step home through its portal, and the running task neither such a step nor a defence step.
     */
    static boolean stops(boolean hurtSpell, boolean blazeInSight, String latest, String running, boolean runningDefence) {
        return hurtSpell && blazeInSight && latest != null && blazeAway(latest) && running != null && !blazeAway(running) && !runningDefence;
    }

    /** How long after a wait was ended for a blaze in sight the next may be, with no withdraw given, in ticks. */
    static final int ASK_AGAIN = 20;

    /** The goal's step to a cell out of a blaze's sight, by how its label begins. */
    static final String WITHDRAW = "Withdraw out of the blaze's sight";

    /**
     * Whether a second's wait behind cover ends now (F-25c6i3f4): in the hurt spell, the blaze in sight again, and the goal's
     * latest step the withdraw or, {@code sinceEnded} ticks after a wait last ended so, that long enough for the goal to be asked
     * anew. Before, the wait ran out first: seen, a player stood still 13 ticks at the median. With nowhere to go the goal gives
     * the wait again, so no more often than {@value #ASK_AGAIN} ticks: a wait's own length.
     */
    static boolean endsWait(boolean hurtSpell, boolean blazeInSight, String latest, String running, long sinceEnded) {
        return hurtSpell && blazeInSight && (latest != null && latest.startsWith(WITHDRAW) || sinceEnded >= ASK_AGAIN) && running != null
                && (running.startsWith("Keep behind cover from blaze") || running.startsWith("Out of the blaze's sight"));
    }

    /**
     * Whether a back-off from a blaze may end now for the withdraw (F-25c6i3f4), if the way there keeps clear of the blaze
     * ({@link BlazeClearWay}), which the caller asks. Before, it ran to its end in the blaze's sight, out past the cover.
     */
    static boolean endsBackOff(boolean hurtSpell, boolean blazeInSight, String latest, String running) {
        return hurtSpell && blazeInSight && latest != null && latest.startsWith(WITHDRAW) && running != null && running.startsWith("Back off from blaze");
    }

    /**
     * Whether {@code running} goes on with only blazes after the player, all in its sight and none in reach (F-25c6i27): in the hurt spell it is a step away from
     * them, behind cover from them or home, and the spell gives no fight with one. Healed to six within the spell, it was stopped each tick to fight back and
     * given again: in twenty full games some 300 times, nearly all in four spells, three of which the player did not live through.
     */
    static boolean goesOn(boolean hurtSpell, String running, boolean onlyBlazes, boolean inReach, boolean creeper) {
        return hurtSpell && running != null && onlyBlazes && !inReach && !creeper && blazeAway(running);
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
