package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: a placement refused only because what the player held changed meanwhile is tried again a couple of
 * times and then passed over, never tried again without end; any other refusal is left as it was.
 *
 * Technical: F-25c4eg. {@link StaleRetry} matches its own two constants only, retries {@value StaleRetry#RETRIES} per
 * cell within {@value StaleRetry#WINDOW} ticks, sets the next aside, and starts again after a completion or the window.
 */
class StaleRetryTest {
    static final String PLACED = StaleRetry.PLACE + "; no block placed";
    static final String BED = StaleRetry.BED + "; nothing placed";

    @Test
    void onlyTheTwoRefusalsWithNothingPlacedAreStale() {
        assertTrue(StaleRetry.stale(PLACED));
        assertTrue(StaleRetry.stale(BED));
        assertFalse(StaleRetry.stale("Place close outcome uncertain"));
        assertFalse(StaleRetry.stale("Bed close outcome uncertain"));
        assertFalse(StaleRetry.stale("Durable place acknowledgement is uncertain; reconcile"));
        assertFalse(StaleRetry.stale("Another task holds this resource claim"));
        assertFalse(StaleRetry.stale(""));
        assertFalse(StaleRetry.stale(null));
    }

    @Test
    void anotherRefusalIsLeftToTheCaller() {
        var retry = new StaleRetry();
        for (int i = 0; i < 10; i++) assertEquals(StaleRetry.Verdict.OTHER, retry.refused(7, "Another task holds this resource claim", i));
    }

    @Test
    void twoRetriesThenSetAsideNeverWithoutEnd() {
        var retry = new StaleRetry();
        int retried = 0, asides = 0;
        for (long tick = 0; tick < 20_000; tick += 5) {
            switch (retry.refused(7, PLACED, tick)) {
                case RETRY -> retried++;
                case SET_ASIDE -> asides++;
                case OTHER -> throw new AssertionError("stale refusal read as another");
            }
        }
        assertEquals(StaleRetry.Verdict.RETRY, new StaleRetry().refused(7, PLACED, 0));
        // Refused every 5 ticks for 20,000 ticks: every third is set aside, so at most two in a row are retried.
        assertEquals(4000, retried + asides);
        assertTrue(asides >= 4000 / (StaleRetry.RETRIES + 1), asides + " set aside");
    }

    @Test
    void theThirdWithinTheWindowIsSetAside() {
        var retry = new StaleRetry();
        assertEquals(StaleRetry.Verdict.RETRY, retry.refused(7, PLACED, 100));
        assertEquals(StaleRetry.Verdict.RETRY, retry.refused(7, BED, 150));
        assertEquals(StaleRetry.Verdict.SET_ASIDE, retry.refused(7, PLACED, 299));
    }

    @Test
    void cellsAreCountedApart() {
        var retry = new StaleRetry();
        retry.refused(7, PLACED, 0);
        retry.refused(7, PLACED, 1);
        assertEquals(StaleRetry.Verdict.RETRY, retry.refused(8, PLACED, 2));
        assertEquals(StaleRetry.Verdict.SET_ASIDE, retry.refused(7, PLACED, 3));
    }

    @Test
    void aCompletionOrTheWindowStartsTheCountAgain() {
        var retry = new StaleRetry();
        retry.refused(7, PLACED, 0);
        retry.refused(7, PLACED, 1);
        retry.completed(7);
        assertEquals(StaleRetry.Verdict.RETRY, retry.refused(7, PLACED, 2));
        assertEquals(StaleRetry.Verdict.RETRY, retry.refused(7, PLACED, 3));
        assertEquals(StaleRetry.Verdict.RETRY, retry.refused(7, PLACED, 2 + StaleRetry.WINDOW));
    }

    /** Two retries, then a wait, three waits in all, whatever windows go by; then set aside, each third time (F-22c221). */
    @Test
    void aFramesBlockIsWaitedForThreeTimesAndNoMore() {
        var retry = new StaleRetry();
        long tick = 0;
        for (int wait = 0; wait < StaleRetry.STILLS; wait++) {
            assertEquals(StaleRetry.Verdict.RETRY, retry.refusedForFrame(1, 7, PLACED, tick += 5));
            assertEquals(StaleRetry.Verdict.RETRY, retry.refusedForFrame(1, 7, PLACED, tick += 5));
            assertEquals(StaleRetry.Verdict.WAIT, retry.refusedForFrame(1, 7, PLACED, tick += 5));
            tick += 2 * StaleRetry.WINDOW;
        }
        for (int n = 0; n < 4; n++) {
            assertEquals(StaleRetry.Verdict.RETRY, retry.refusedForFrame(1, 7, PLACED, tick += 5));
            assertEquals(StaleRetry.Verdict.RETRY, retry.refusedForFrame(1, 7, PLACED, tick += 5));
            assertEquals(StaleRetry.Verdict.SET_ASIDE, retry.refusedForFrame(1, 7, PLACED, tick += 5));
            tick += 2 * StaleRetry.WINDOW;
        }
    }

    @Test
    void theWaitsAreTheCellsAndTheSitesAndABlockSetClearsThem() {
        var retry = new StaleRetry();
        for (int n = 0; n < 3 * StaleRetry.STILLS; n++) retry.refusedForFrame(1, 7, PLACED, n);
        assertEquals(StaleRetry.Verdict.WAIT, third(retry, 1, 8, 20));
        assertEquals(StaleRetry.Verdict.SET_ASIDE, third(retry, 1, 7, 30));
        retry.completed(7);
        assertEquals(StaleRetry.Verdict.WAIT, third(retry, 1, 7, 40));
        for (int n = 50; n < 60; n++) retry.refusedForFrame(1, 7, PLACED, n);
        assertEquals(StaleRetry.Verdict.WAIT, third(retry, 2, 7, 1_000));
        assertEquals(StaleRetry.Verdict.OTHER, retry.refusedForFrame(2, 7, "Another task holds this resource claim", 1_010));
    }

    private static StaleRetry.Verdict third(StaleRetry retry, long site, long cell, long tick) {
        retry.refusedForFrame(site, cell, PLACED, tick);
        retry.refusedForFrame(site, cell, PLACED, tick + 1);
        return retry.refusedForFrame(site, cell, PLACED, tick + 2);
    }
}
