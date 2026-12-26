package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a player that sees a blaze burn and go dark waits for (F-25c6i15). */
class BlazeRhythmTest {
    private static BlazeRhythm seen(int darkUntil, int litUntil, int to, double off) {
        var rhythm = new BlazeRhythm();
        for (int t = 0; t <= to; t++) rhythm.saw(t, t >= darkUntil && t < litUntil, off);
        return rhythm;
    }

    @Test
    void seenToLightUpItsShotsAreDueLate() {
        assertFalse(seen(10, 1000, 10 + BlazeRhythm.LATE - 1, 3).due(10 + BlazeRhythm.LATE - 1), "time for a blow yet");
        assertTrue(seen(10, 1000, 10 + BlazeRhythm.LATE, 3).due(10 + BlazeRhythm.LATE));
    }

    @Test
    void fromFurtherOffTheyAreDueLaterByTheirWay() {
        int more = BlazeRhythm.flight(13) - BlazeRhythm.flight(3), at = 10 + BlazeRhythm.LATE + more;
        assertTrue(more >= 8, "time for two or three steps nearer");
        assertFalse(seen(10, 1000, at - 1, 13).due(at - 1));
        assertTrue(seen(10, 1000, at, 13).due(at));
    }

    @Test
    void litAsItIsFirstSeenOnlyAShotTells() {
        var rhythm = seen(0, 1000, 70, 5);
        assertFalse(rhythm.due(70), "how far its round has gone is not known");
        rhythm.shot(70);
        assertTrue(rhythm.due(70));
        assertTrue(rhythm.due(76), "the next of its round is six ticks on");
        assertFalse(rhythm.due(70 + BlazeRhythm.BETWEEN + 1));
    }

    @Test
    void darkAgainTheLastOneIsWaitedForAndNoLonger() {
        int dark = 88, lands = BlazeRhythm.inTheAir(10);
        assertTrue(seen(10, dark, dark + lands, 10).due(dark + lands));
        assertFalse(seen(10, dark, dark + lands + 1, 10).due(dark + lands + 1), "its hundred ticks of rest are for the sword");
        assertTrue(BlazeRhythm.inTheAir(20) > BlazeRhythm.inTheAir(3), "from further off it flies longer");
    }

    @Test
    void goneBehindSomethingAlightNothingIsDueButAShotOnItsWay() {
        var rhythm = seen(10, 1000, 65, 3);
        assertTrue(rhythm.due(65));
        assertFalse(rhythm.due(68), "it shoots at nothing it can't see");
        rhythm.shot(66);
        assertTrue(rhythm.due(68), "one in the air still lands");
        assertFalse(rhythm.due(66 + BlazeRhythm.BETWEEN + 1));
        rhythm.saw(120, true, 3);
        assertTrue(rhythm.due(120), "in sight again, it may shoot at once");
    }

    @Test
    void neverSeenNothingIsDue() {
        assertFalse(new BlazeRhythm().due(0));
        assertFalse(seen(1000, 1001, 50, 5).due(50), "dark all along");
    }

    @Test
    void onlyBurningItIsFoughtInTheEnd() {
        assertFalse(seen(10, 1000, 10 + BlazeRhythm.GIVEN_UP + 1, 5).due(10 + BlazeRhythm.GIVEN_UP + 1));
    }
}
