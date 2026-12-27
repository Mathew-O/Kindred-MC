package dev.kindred.fabric;

/**
 * The fortress search's own walks, for the turn back to end (F-25c6v): the very tasks the search gave out before it turned
 * back, told by the object and never by its label. A walk is dispatched some ticks before it runs, so one chosen before the
 * turn can begin after it: whichever tick it begins, it is still one of these until the player has crossed, or died. A walk
 * given out after the turn is not. No world access.
 */
final class OwnSearchWalks {
    /** How many of the last given are kept: the plan is asked again while a walk waits or runs, each asking a new object. */
    static final int KEPT = 8;

    private final java.util.ArrayDeque<PortalRunCampaign.Task> given = new java.util.ArrayDeque<>();
    /** The one dispatched last, if it is one of these: kept however many are given while it runs. */
    private PortalRunCampaign.Task started;
    private boolean turnedBack;

    /** The search gave {@code task} out. */
    void given(PortalRunCampaign.Task task) {
        if (turnedBack) return;
        if (given.size() >= KEPT) given.removeFirst();
        given.addLast(task);
    }

    /** {@code task} was dispatched. */
    void started(PortalRunCampaign.Task task) {
        started = null;
        for (var own : given) if (own == task) started = own;
    }

    /** It turned back: from here its search walks are to end. */
    void turnedBack() { turnedBack = true; }

    /** It has crossed, or died: nothing left to end, and the next trip's walks are its own. */
    void forget() {
        given.clear();
        started = null;
        turnedBack = false;
    }

    /** Whether {@code running} is a search walk given before it turned back, still to be ended. */
    boolean toEnd(PortalRunCampaign.Task running) {
        return turnedBack && running != null && running == started;
    }
}
