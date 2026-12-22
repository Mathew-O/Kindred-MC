package dev.kindred.fabric;

/**
 * The night-shelter line's words and when it is said again (F-22c135a, F-22c135a1). Pure: no world, no player.
 */
final class NightShelterLine {
    private NightShelterLine() { }

    /** The line's answer, as it is said (F-22c135a). */
    static String answer(boolean shallow, boolean dugIn) {
        return shallow ? "within a night shelter's depth" : dugIn ? "by where it dug in tonight" : "not a night's shelter";
    }

    /**
     * What the line is said again on (F-22c135a1): a change of its depth's source or of its answer, not of the place it is
     * asked from nor of the depth, so a body walking under ground does not say it at each cell (about 760 lines a corpus
     * run when keyed by place) on a server that runs for a month.
     */
    static String key(String source, String answer) {
        return source + "; " + answer;
    }
}
