package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirChoiceTest {
    @Test void elevenBlocksOffWithinItsBreathItSwims() {
        assertTrue(new AirChoice().swims(0, 142, 11), "132 ticks of swimming on 142 of breath");
        assertFalse(new AirChoice().swims(0, 131, 11));
        assertFalse(new AirChoice().swims(0, 300, Integer.MAX_VALUE), "No air known");
    }

    /** Under a sill, two down and eight on: the swim for air is set out on with breath the dive's own rule would refuse. */
    @Test void aSwimForAirWantsNoMarginAndADiveDoes() {
        assertTrue(new AirChoice().swims(0, 120, 10));
        assertFalse(new AirChoice().swims(0, 119, 10));
        assertFalse(DiveBreath.covers(167, 2, 8, true, 0));
        assertTrue(DiveBreath.covers(168, 2, 8, true, 0));
    }

    @Test void aDigBegunIsNotTakenBackByTheBreathItUses() {
        var choice = new AirChoice();
        assertTrue(choice.digs(0, 7, 57, 2, 101));
        choice.digging(0, 7, 57);
        assertTrue(choice.digs(40, 7, 57, 2, 61), "Begun with breath for it");
        assertFalse(choice.digs(40, 8, 57, 2, 300), "One block at a time");
        assertFalse(choice.swims(40, 300, 1), "It does not turn to a swim halfway");
        assertFalse(choice.digs(80, 7, 57, 2, 21), "Its time had");
    }

    @Test void aSwimBegunGoesOnAndThenLeavesTheDigItsTurn() {
        var choice = new AirChoice();
        choice.swimming(0, 5);
        assertTrue(choice.swims(100, 10, 5), "On its way, a little short");
        assertFalse(choice.swims(100, 140, 21), "Its way far longer than its breath now: settled again");
        choice.swimming(100, 5);
        assertFalse(choice.swims(121, 200, 5), "Twice its time and not there");
        assertTrue(choice.digs(121, 7, 57, 2, 200));
        assertTrue(choice.swims(121 + AirChoice.DIG_TURN, 200, 5));
    }

    @Test void itsHeadOutNothingIsSettled() {
        var choice = new AirChoice();
        choice.digging(0, 7, 57);
        choice.over();
        assertTrue(choice.swims(1, 200, 5));
    }
}
