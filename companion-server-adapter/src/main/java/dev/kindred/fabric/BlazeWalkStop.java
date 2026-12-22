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

    /** The stop's reason, said through the shared cancellation barrier. */
    static final String REASON = "Hurt in a blaze's sight; out of it first";

    private BlazeWalkStop() {
    }

    /**
     * Whether {@code running} stops: in the hurt spell, a blaze in sight, the goal's latest step a blaze withdraw or blaze
     * cover, and the running task neither such a step nor a defence step.
     */
    static boolean stops(boolean hurtSpell, boolean blazeInSight, String latest, String running, boolean runningDefence) {
        return hurtSpell && blazeInSight && latest != null && blazeAway(latest) && running != null && !blazeAway(running) && !runningDefence;
    }

    /** A blaze withdraw or blaze cover step, by its label ({@link #WITHDRAW_STEPS}, F-25c6i3's cover and rest). */
    static boolean blazeAway(String label) {
        return WITHDRAW_STEPS.stream().anyMatch(label::startsWith)
                || label.startsWith("Take cover from blaze") || label.startsWith("Rest behind cover from blaze");
    }
}
