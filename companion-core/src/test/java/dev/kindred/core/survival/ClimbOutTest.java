package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClimbOutTest {
    @Test
    void threeWaysOutThenOneGiveUpThenNothingAndNoFourthTry() {
        var climb = new ClimbOut();
        for (int i = 1; i <= ClimbOut.MAX_TRIES; i++) {
            assertEquals(ClimbOut.Turn.WAY_OUT, climb.next(10, 20), "try " + i);
            assertEquals(i, climb.tries());
        }
        assertEquals(ClimbOut.Turn.GIVE_UP, climb.next(10, 20), "one give-up line");
        for (int i = 0; i < 5; i++) assertEquals(ClimbOut.Turn.NOTHING, climb.next(10, 20), "no fourth try, no second line");
        assertEquals(ClimbOut.MAX_TRIES, climb.tries());
    }

    @Test
    void newFeetOrANewPortalStartTheCountAgain() {
        var climb = new ClimbOut();
        for (int i = 0; i < ClimbOut.MAX_TRIES + 2; i++) climb.next(10, 20);
        assertEquals(ClimbOut.Turn.WAY_OUT, climb.next(11, 20), "new feet");
        assertEquals(1, climb.tries());
        for (int i = 0; i < ClimbOut.MAX_TRIES + 2; i++) climb.next(11, 20);
        assertEquals(ClimbOut.Turn.WAY_OUT, climb.next(11, 21), "a new portal");
        assertEquals(1, climb.tries());
    }

    @Test
    void thePillarSpendsNoBlockTheTripHasReserved() {
        assertTrue(ClimbOut.mayPillarWith(false, 0, 48), "dirt or stone: not the trip's");
        assertFalse(ClimbOut.mayPillarWith(true, 48, 48), "cobblestone the trip still needs");
        assertFalse(ClimbOut.mayPillarWith(true, 10, 48));
        assertTrue(ClimbOut.mayPillarWith(true, 49, 48), "beyond what the trip needs");
    }
}
