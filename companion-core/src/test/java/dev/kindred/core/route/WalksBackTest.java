package dev.kindred.core.route;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6k42: the try of a walk that ended in reach of its block is given back, three times at most. */
class WalksBackTest {
    @Test
    void aWalkThatEndedWhereTheBlockCanBeMinedIsNoTry() {
        assertTrue(WalksBack.givesBack(1, 0));
        assertFalse(WalksBack.givesBack(0, 0), "none counted");
    }

    @Test
    void threeTimesAtMost() {
        int tries = 0, given = 0;
        for (int away = 0; away < 10; away++) {
            tries++; // It walked there, could mine it, and was called away.
            if (WalksBack.givesBack(tries, given)) { tries = 0; given++; }
        }
        assertEquals(3, given);
        assertEquals(7, tries, "then they count as ever");
    }
}
