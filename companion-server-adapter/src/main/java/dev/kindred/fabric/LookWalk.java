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

    private LookWalk() { }

    static boolean is(String skill, String label) {
        return "native_goto".equals(skill) && (label.startsWith("Explore ") || label.startsWith(TO_HERD));
    }

    /** Whether a hunt's step is for an animal in its sight or for food lying there (F-22c207), and not back to where it last saw some. */
    static boolean foodAtHand(String label) {
        return label.startsWith("Hunt ") || label.startsWith("Approach ") || label.startsWith("Pick up food");
    }
}
