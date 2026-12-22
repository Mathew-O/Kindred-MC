package dev.kindred.fabric;

/**
 * In plain terms: a block or bed an AI player went to set down, refused only because its own inventory changed while the
 * placement was being recorded (a drop picked up meanwhile), with nothing placed, is tried again a couple of times before
 * it is passed over, as a player whose hand was jogged just tries again.
 *
 * Technical: F-25c4eg. The two refusals here are raised before anything is taken or placed: {@link NativePlaceAction}'s
 * whole-inventory snapshot no longer matching when its admission came back ready, and {@link NativeBedAction}'s. Their
 * texts are these constants, used both where they are raised and where they are matched, so the two cannot drift apart.
 * A close whose outcome is uncertain carries another text and is never matched.
 */
final class StaleRetry {
    /** {@link NativePlaceAction}'s refusal with nothing placed. */
    static final String PLACE = "Placement preconditions, claim, or policy no longer valid";
    /** {@link NativeBedAction}'s refusal with nothing placed. */
    static final String BED = "Owned inventory changed before the bed was set down";

    /** Whether a refusal's reason is one of the two raised before anything was taken or placed. */
    static boolean stale(String why) {
        return why != null && (why.startsWith(PLACE) || why.startsWith(BED));
    }
}
