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
