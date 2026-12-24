package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: when the player turns back on the fortress search, only the walks out its search gave before the turn are
 * stopped, even one that sets off a moment later; its walk back, its step out of the portal, and its next trip never are.
 *
 * Technical: F-25c6v, {@link OwnSearchWalks}. Told by the task object, so an equal task with the same label is not one.
 */
class OwnSearchWalksTest {
    private final OwnSearchWalks walks = new OwnSearchWalks();

    private static PortalRunCampaign.Task walk(String label) {
        return new PortalRunCampaign.Task("native_goto", Map.of(), label);
    }

    private static PortalRunCampaign.Task out() { return walk("Explore north for a fortress"); }

    @Test
    void nothingIsEndedBeforeTheTurn() {
        var out = out();
        walks.given(out);
        walks.started(out);
        assertFalse(walks.toEnd(out));
    }

    @Test
    void theWalkRunningAtTheTurnIsEnded() {
        var out = out();
        walks.given(out);
        walks.started(out);
        walks.turnedBack();
        assertTrue(walks.toEnd(out));
    }

    @Test
    void oneGivenBeforeTheTurnAndDispatchedAfterIsEnded() {
        var out = out();
        walks.given(out);
        walks.turnedBack();
        assertFalse(walks.toEnd(null), "nothing runs yet");
        walks.started(out);
        assertTrue(walks.toEnd(out));
    }

    @Test
    void theWalkRunningIsKeptHoweverManyAreGivenWhileItRuns() {
        var out = out();
        walks.given(out);
        walks.started(out);
        for (int i = 0; i < 3 * OwnSearchWalks.KEPT; i++) walks.given(out());
        walks.turnedBack();
        assertTrue(walks.toEnd(out));
    }

    @Test
    void neverAnotherTaskWhateverItsLabel() {
        walks.given(out());
        walks.turnedBack();
        for (var other : new PortalRunCampaign.Task[] {walk(StrongholdLeg.TO_PORTAL), walk("Make a way to the portal"),
                walk("Step out of the portal to cross back"), walk("Look round for a way back to the portal"), out()}) {
            walks.started(other);
            assertFalse(walks.toEnd(other), other.label());
        }
    }

    @Test
    void neverAWalkGivenAfterTheTurn() {
        walks.turnedBack();
        var on = out();
        walks.given(on);
        walks.started(on);
        assertFalse(walks.toEnd(on));
    }

    @Test
    void acrossOrDeadItsNextTripsWalksAreItsOwn() {
        var old = out();
        walks.given(old);
        walks.started(old);
        walks.turnedBack();
        walks.forget();
        assertFalse(walks.toEnd(old), "left behind");
        var next = out();
        walks.given(next);
        walks.started(next);
        assertFalse(walks.toEnd(next), "the second trip's first");
        walks.turnedBack();
        assertTrue(walks.toEnd(next), "its own turn ends it");
    }
}
