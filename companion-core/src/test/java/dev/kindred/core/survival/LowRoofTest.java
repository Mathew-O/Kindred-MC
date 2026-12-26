package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kindred.core.survival.LowRoof.Why;
import org.junit.jupiter.api.Test;

/** F-25c6i17a and b: when a player goes under a low roof before an enderman, and when it finishes it instead. */
class LowRoofTest {
    @Test
    void losingUnderTenWithOneAfterIt() {
        assertEquals(Why.LOSING, LowRoof.why(true, 9.9f, 3.8f, 40, 0, false));
        assertEquals(Why.NOT, LowRoof.why(true, 10, 3.8f, 40, 0, false), "at ten the fight is as before");
        assertEquals(Why.NOT, LowRoof.why(false, 5, 3.8f, 40, 0, false), "none after it");
    }

    @Test
    void twoBlowsFromItsEndItFinishesItIfItCanTakeOneMore() {
        assertEquals(Why.NOT, LowRoof.why(true, 9, 3.8f, 15, 7.5, false), "two blows, and two of its own in hand");
        assertEquals(Why.LOSING, LowRoof.why(true, 9, 3.8f, 15.1, 7.5, false), "three blows");
        assertEquals(Why.LOSING, LowRoof.why(true, 3.8f, 3.8f, 5, 7.5, false), "one blow from its end, but so is the player");
        assertEquals(Why.LOSING, LowRoof.why(true, 6, LowRoof.BLOW, 5, 7.5, false), "none felt yet: its full strength is reckoned with");
        assertEquals(Why.LOSING, LowRoof.why(true, 9, 3.8f, 5, 0, false), "none landed yet: nothing to count by");
    }

    @Test
    void forItsPearlWhenAHuntIsHeldOff() {
        assertEquals(Why.FOR_ITS_PEARL, LowRoof.why(false, 13, LowRoof.BLOW, 40, 0, true));
        assertEquals(Why.FOR_ITS_PEARL, LowRoof.why(true, 13, 3.8f, 40, 0, true), "already after it");
        assertEquals(Why.LOSING, LowRoof.why(true, 9, 3.8f, 40, 0, true), "losing comes first");
        assertEquals(Why.NOT, LowRoof.why(false, 13, LowRoof.BLOW, 40, 0, false));
    }

    @Test
    void blowsAreCountedWhole() {
        assertEquals(6, LowRoof.blows(40, 7.5));
        assertEquals(2, LowRoof.blows(15, 7.5));
        assertEquals(1, LowRoof.blows(0.5, 7.5));
        assertEquals(Integer.MAX_VALUE, LowRoof.blows(40, 0));
    }
}
