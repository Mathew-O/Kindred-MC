package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kindred.core.survival.LowRoof.Why;
import org.junit.jupiter.api.Test;

/** F-25c6i17a and b: when a player goes under a low roof before an enderman. */
class LowRoofTest {
    @Test
    void losingUnderTenWithOneAfterIt() {
        assertEquals(Why.LOSING, LowRoof.why(true, 9.9f, false));
        assertEquals(Why.LOSING, LowRoof.why(true, 0.5f, false));
        assertEquals(Why.NOT, LowRoof.why(true, 10, false), "at ten the fight is as before");
        assertEquals(Why.NOT, LowRoof.why(false, 5, false), "none after it");
    }

    @Test
    void forItsPearlWhenAHuntIsHeldOff() {
        assertEquals(Why.FOR_ITS_PEARL, LowRoof.why(false, 13, true));
        assertEquals(Why.FOR_ITS_PEARL, LowRoof.why(true, 13, true), "already after it");
        assertEquals(Why.LOSING, LowRoof.why(true, 9, true), "losing comes first");
        assertEquals(Why.NOT, LowRoof.why(false, 13, false));
    }
}
