package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WoodSearchTest {
    private static WoodSearch out(boolean nearMiss) {
        var trip = new WoodSearch();
        trip.begin(0, 60, 100, nearMiss);
        return trip;
    }

    @Test void withNoTreeAnywhereItDigsWithWhatItHas() {
        var trip = out(false);
        trip.pass(WoodSearch.AFTER - 1, false);
        assertFalse(trip.givenUp(true));
        trip.pass(WoodSearch.AFTER, false);
        assertTrue(trip.givenUp(true));
        assertFalse(trip.on());
    }

    @Test void givenUpItIsNotSentAgainForTheSamePortal() {
        var trip = out(false);
        trip.pass(WoodSearch.AFTER, false);
        assertTrue(trip.givenUp(true));
        trip.begin(7_000, 60, 100, false);
        assertFalse(trip.on());
        assertTrue(trip.givenUp(true));
        trip.reset();
        trip.begin(8_000, 60, 100, false);
        assertTrue(trip.on(), "another portal");
        assertFalse(trip.givenUp(true));
    }

    @Test void whateverItDoesOnTheWayCounts() {
        var trip = out(false);
        trip.pass(100, false);
        trip.pass(5_900, false); // A long fight, an errand: no pass between.
        assertEquals(5_900, trip.spent());
    }

    @Test void aNightDugInDoesNotCount() {
        var trip = out(false);
        trip.pass(3_000, true);
        trip.pass(9_000, true);
        trip.pass(13_000, false);
        assertEquals(3_000, trip.spent());
        trip.pass(13_100, false);
        assertEquals(3_100, trip.spent());
    }

    @Test void withNoPickaxeItGoesOnAndItsClockBeginsWithOneInHand() {
        var trip = out(false);
        trip.pass(60_000, false);
        assertFalse(trip.givenUp(false));
        assertFalse(trip.givenUp(true));
        trip.pass(60_000 + WoodSearch.AFTER, false);
        assertTrue(trip.givenUp(true));
        assertFalse(trip.givenUp(false), "broken since: it needs one");
    }

    @Test void aSecondTripHasAClockOfItsOwn() {
        var trip = out(false);
        trip.pass(5_000, false);
        trip.got(200);
        trip.pass(9_000, false);
        trip.begin(9_000, 60, 100, false);
        trip.pass(9_500, false);
        assertEquals(500, trip.spent());
    }

    @Test void aNearMissStaysOneAndEndsWithNoTreeNear() {
        var trip = out(true);
        trip.begin(500, 60, 100, false);
        assertTrue(trip.nearMiss());
        assertFalse(trip.noneNear(600, false, false));
        assertFalse(trip.noneNear(700, true, false), "in sight again");
        assertFalse(trip.noneNear(800, false, false));
        assertFalse(trip.noneNear(799 + WoodSearch.NONE_NEAR, false, false));
        assertTrue(trip.noneNear(800 + WoodSearch.NONE_NEAR, false, false));
        assertTrue(trip.givenUp(true));
    }

    @Test void aNearMissDoesNotSetOutForATreeFarOff() {
        var trip = out(true);
        assertTrue(trip.noneNear(10, true, true));
        assertTrue(trip.givenUp(true));
    }

    @Test void aTripThatMustHaveWoodGoesAsFarAsItTakes() {
        var trip = out(false);
        assertFalse(trip.noneNear(0, false, false));
        assertFalse(trip.noneNear(5_000, false, true));
    }

    /** Two ways down ask in the same pass, for 60 levels and for 84, and no wood is to be had: it is up all the same. */
    @Test void askedForTwoDepthsInOnePassItsTimeStillRunsOut() {
        var trip = new WoodSearch();
        int has = 185;
        boolean over = false;
        long t = 0;
        for (; t <= 2 * WoodSearch.AFTER && !over; t += 5) {
            trip.pass(t, false);
            for (int asked : new int[] {60, 84}) {
                if (DigBudget.verdict(trip.levels(asked), has) == DigBudget.Verdict.BEGIN) {
                    trip.got(has);
                    continue;
                }
                over |= trip.givenUp(true);
                trip.begin(t, asked, has, false);
            }
        }
        assertTrue(over, "given up in the end");
        assertTrue(t <= WoodSearch.AFTER + 20, "at its bound: " + t);
    }

    /** Begun on a hill, over in the valley with nothing gained, begun again on the hill: one time for all of it. */
    @Test void aTripOverWithNothingGainedLeavesItsTimeToTheNext() {
        var trip = out(false);
        trip.pass(4_000, false);
        trip.got(100);
        trip.begin(4_100, 60, 100, false);
        trip.pass(6_100, false);
        assertTrue(trip.givenUp(true));
    }

    @Test void theLegsClockStandsStillOnlyWhileItsTimeRuns() {
        var trip = out(false);
        assertTrue(trip.holdsTheLeg(true));
        assertFalse(trip.holdsTheLeg(false), "with no pickaxe it has no bound of its own");
        trip.pass(WoodSearch.AFTER - 1, false);
        assertTrue(trip.holdsTheLeg(true));
        trip.pass(WoodSearch.AFTER, false);
        assertFalse(trip.holdsTheLeg(true), "and nobody has asked whether it is given up");
    }
}
