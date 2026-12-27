package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: with nothing to eat and too hungry to heal, a player in the Nether goes home, unless it knows no way, was let in hungry on purpose, or
 * gets no nearer.
 *
 * Technical: F-25c4ea1, {@link HungryTrip} on scripted passes.
 */
class HungryTripTest {
    @Test
    void withTheSignItGoesHomeHoweverFar() {
        var trip = new HungryTrip();
        assertFalse(trip.home(0, false, false, 20, 60));
        assertTrue(trip.home(20, true, false, 17, 400));
        assertFalse(trip.home(40, true, false, 17, -1), "no portal known");
    }

    @Test
    void letInHungryItStaysUntilFoodSix() {
        var trip = new HungryTrip();
        assertFalse(trip.home(0, true, true, 12, 10));
        assertFalse(trip.home(20, true, true, 7, 10));
        assertTrue(trip.home(40, true, true, 6, 10));
    }

    /** 404 Echo and 707 Kindred on e40c17: in once and home, in again long after, at the portal itself. */
    @Test
    void theNextTripInHasAClockOfItsOwn() {
        var trip = new HungryTrip();
        assertTrue(trip.home(1000, true, true, 5, 0));
        long again = 1000 + 14_000;
        trip.forget();
        assertTrue(trip.home(again, true, true, 3, 0), "home at once");
        assertTrue(trip.home(again + HungryTrip.STALLED - 1, true, true, 3, 0));
        assertFalse(trip.home(again + HungryTrip.STALLED, true, true, 3, 0), "its own time is as long as ever");
        assertTrue(trip.resting(again + HungryTrip.STALLED + 1));
        trip.forget();
        assertFalse(trip.resting(again + HungryTrip.STALLED + 1), "nor does a rest outlive the trip");
        assertTrue(trip.home(again + HungryTrip.STALLED + 2, true, true, 3, 12));
    }

    @Test
    void gettingNoNearerItRestsAndThenTriesAgain() {
        var trip = new HungryTrip();
        long t = 0;
        for (double off = 200; off > 150; off--, t += 100) assertTrue(trip.home(t, true, false, 10, off));
        long last = t - 100;
        assertTrue(trip.home(last + HungryTrip.STALLED - 1, true, false, 10, 151));
        assertFalse(trip.home(last + HungryTrip.STALLED, true, false, 10, 151));
        assertTrue(trip.resting(last + HungryTrip.STALLED + HungryTrip.REST - 1));
        assertFalse(trip.home(last + HungryTrip.STALLED + HungryTrip.REST - 1, true, false, 10, 151));
        assertTrue(trip.home(last + HungryTrip.STALLED + HungryTrip.REST, true, false, 10, 151));
    }
}
