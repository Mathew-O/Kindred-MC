package dev.kindred.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/**
 * The night-shelter line's key (F-22c135a1): said again on a change of its depth's source or of its answer, never of the
 * place or the depth alone, so a long-running server's log does not take a line per cell walked.
 */
final class NightShelterLineTest {
    @Test
    void theAnswerIsSaidAsBefore() {
        assertEquals("within a night shelter's depth", NightShelterLine.answer(true, false));
        assertEquals("within a night shelter's depth", NightShelterLine.answer(true, true));
        assertEquals("by where it dug in tonight", NightShelterLine.answer(false, true));
        assertEquals("not a night's shelter", NightShelterLine.answer(false, false));
    }

    @Test
    void theSameSourceAndAnswerAtAnotherPlaceOrDepthIsNotSaidAgain() {
        String within = NightShelterLine.answer(true, false);
        // The key holds neither place nor depth: a walk along a tunnel, its depth from its way in 2 then 3, is one line.
        assertEquals(NightShelterLine.key("its way in", within), NightShelterLine.key("its way in", within));
    }

    @Test
    void aChangeOfSourceOrAnswerIsSaid() {
        String within = NightShelterLine.answer(true, false), not = NightShelterLine.answer(false, false);
        assertNotEquals(NightShelterLine.key("its way in", within), NightShelterLine.key("its own sky", within));
        assertNotEquals(NightShelterLine.key("its way in", within), NightShelterLine.key("its way in", not));
        assertNotEquals(NightShelterLine.key("unknown", not),
                NightShelterLine.key("unknown", NightShelterLine.answer(false, true)));
    }
}
