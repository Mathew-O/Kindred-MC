package dev.kindred.fabric;

/**
 * In plain terms: whether a step is a walk out to look for animals, or back to where some were seen.
 *
 * Technical: F-25c4ey. Such a walk has a target its way can be planned to; a wait, a dig or a placement on the same errand has
 * none, or another, and planning to it threw. Its own class, without the game's, so that it is tested by itself.
 */
final class LookWalk {
    /** The walk back to where it saw animals, by its label. */
    static final String TO_HERD = "Back to where it saw animals";

    /** The walk to water it has seen, to fish there, by its label (F-25c4ey3). */
    static final String TO_WATER = "To water it has seen, to fish";

    private LookWalk() { }

    static boolean is(String skill, String label) {
        return "native_goto".equals(skill) && (label.startsWith("Explore ") || label.startsWith(TO_HERD) || label.startsWith(TO_WATER));
    }
}
