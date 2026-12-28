package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4hq: which refusals of a frame's block are tried again, and how often. */
class FramePlaceTakenTest {
    private static final String OWN = NativePlaceAction.NO_EFFECT + NativePlaceAction.OWN_BODY, BAT = NativePlaceAction.NO_EFFECT + NativePlaceAction.IN_THE_WAY + "bat)";

    @Test void itsOwnBodyIsSteppedOffAndAnothersWaitedFor() {
        var taken = new FramePlaceTaken();
        assertEquals(FramePlaceTaken.Verdict.STEP_OFF, taken.refused(1, 7, OWN));
        assertEquals(FramePlaceTaken.Verdict.WAIT, taken.refused(1, 7, BAT));
    }

    @Test void everyOtherRefusalIsAsBefore() {
        var taken = new FramePlaceTaken();
        for (String why : new String[]{null, "", NativePlaceAction.NO_EFFECT, NativePlaceAction.NO_EFFECT + " (the cell will not take this block)",
                NativePlaceAction.NO_EFFECT + NativePlaceAction.IN_THE_WAY + "neither its own body nor another's)", StaleRetry.PLACE})
            assertEquals(FramePlaceTaken.Verdict.OTHER, taken.refused(1, 7, why));
    }

    @Test void theTenthTryIsTheLast() {
        var taken = new FramePlaceTaken();
        for (int i = 1; i < FramePlaceTaken.TRIES; i++) assertEquals(FramePlaceTaken.Verdict.WAIT, taken.refused(1, 7, BAT), "try " + i);
        assertEquals(FramePlaceTaken.Verdict.OTHER, taken.refused(1, 7, BAT));
    }

    @Test void aBlockSetOrAnotherSiteStartsTheCountAgain() {
        var taken = new FramePlaceTaken();
        for (int i = 1; i < FramePlaceTaken.TRIES; i++) taken.refused(1, 7, BAT);
        taken.completed(7);
        assertEquals(FramePlaceTaken.Verdict.WAIT, taken.refused(1, 7, BAT));
        for (int i = 2; i < FramePlaceTaken.TRIES; i++) taken.refused(1, 7, BAT);
        assertEquals(FramePlaceTaken.Verdict.WAIT, taken.refused(2, 7, BAT));
    }

    @Test void aFrameHasOneLine() {
        var taken = new FramePlaceTaken();
        assertTrue(taken.say(1));
        assertFalse(taken.say(1));
        assertTrue(taken.say(2));
    }
}
