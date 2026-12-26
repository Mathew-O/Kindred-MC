package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kindred.core.survival.PearlHunt.Told;
import org.junit.jupiter.api.Test;

/** F-25c6i17: a pearl hunt is begun, and begun again, only at sixteen health; the lines that say so, once a meeting. */
class PearlHuntTest {
    @Test
    void begunAtSixteenAndNeverCutOnceUnderWay() {
        assertTrue(PearlHunt.may(16, false));
        assertTrue(PearlHunt.may(20, false));
        assertFalse(PearlHunt.may(15.9f, false), "e40c14 606 Kindred began one at 12.3, e40c13 20261030 Echo at 14.2, 10.4, 10.4 and 6.5");
        assertTrue(PearlHunt.may(3, true), "a fight under way is not this rule's to end");
    }

    @Test
    void heldOffIsSaidOnceAMeetingAndBegunAfterAllOnce() {
        var hunt = new PearlHunt();
        assertEquals(Told.HELD, hunt.pass(100, true, false, false));
        for (long t = 101; t < 400; t++) assertEquals(Told.NOTHING, hunt.pass(t, true, false, false), "at " + t);
        assertEquals(Told.NOTHING, hunt.pass(400, true, true, false), "well again, the hunt given but its fight not begun");
        assertEquals(Told.BEGUN_AFTER_ALL, hunt.pass(401, true, true, true));
        assertEquals(Told.NOTHING, hunt.pass(402, true, true, true));
        assertEquals(Told.NOTHING, hunt.pass(402 + PearlHunt.OVER + 1, false, true, false), "it was begun: nothing to say as the meeting ends");
    }

    @Test
    void aMeetingNeverBegunIsSaidAsItEnds() {
        var hunt = new PearlHunt();
        assertEquals(Told.HELD, hunt.pass(0, true, false, false));
        assertEquals(Told.NOTHING, hunt.pass(PearlHunt.OVER, false, false, false), "out of sight, not yet over");
        assertEquals(Told.NEVER_BEGUN, hunt.pass(PearlHunt.OVER + 1, false, false, false));
        assertEquals(Told.NOTHING, hunt.pass(PearlHunt.OVER + 2, false, false, false), "once");
        assertEquals(Told.HELD, hunt.pass(PearlHunt.OVER + 3, true, false, false), "the next meeting has its own line");
    }

    @Test
    void aMeetingThatEndsAsTheNextBeginsGetsBothLines() {
        var hunt = new PearlHunt();
        assertEquals(Told.HELD, hunt.pass(0, true, false, false));
        // Not asked in between (a rest, a fight back): the next pass is long after, with one in sight.
        assertEquals(Told.NEVER_BEGUN, hunt.pass(5000, true, false, false));
        assertEquals(Told.HELD, hunt.pass(5001, true, false, false));
    }

    @Test
    void heldOffAfterARoundIsSaidToo() {
        var hunt = new PearlHunt();
        assertEquals(Told.NOTHING, hunt.pass(0, true, true, true), "begun well: no line");
        assertEquals(Told.HELD, hunt.pass(200, true, false, false), "the second enderman, hurt from the first");
        assertEquals(Told.BEGUN_AFTER_ALL, hunt.pass(900, true, true, true));
    }

    @Test
    void aMeetingItWasWellForSaysNothing() {
        var hunt = new PearlHunt();
        for (long t = 0; t < 50; t++) assertEquals(Told.NOTHING, hunt.pass(t, true, true, t > 5));
        assertEquals(Told.NOTHING, hunt.pass(5000, false, true, false));
    }
}
