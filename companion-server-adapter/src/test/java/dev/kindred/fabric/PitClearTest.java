package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In plain terms: how far off a mob has to be before a player with nothing starts digging its pit, worked out from how
 * fast that mob moves and how wide it is.
 *
 * Technical: F-25c4di1h, the lead's bounded fix after the targeted spider run (branch 7 spider deaths of 10 against main's
 * 3). {@link PitClear#radius} for a zombie, a spider and a baby zombie (their 1.21.1 attributes and widths). A spider at 15
 * gives "no pit" on the fix; on main's R (the zombie constant, 12.6) it gave a pit.
 */
class PitClearTest {
    /** Main's R before the fix: the zombie constant. */
    private static final double MAIN_R = 12.6;

    @Test
    void aZombieKeepsTheOldConstant() {
        assertEquals(12.6, PitClear.radius(0.23, 0.6), 0.05);
    }

    @Test
    void aSpiderAtFifteenGivesNoPitOnTheFixAndAPitOnMainsR() {
        double r = PitClear.radius(0.3, 1.4);
        assertEquals(20.9, r, 0.1);
        double at = 15;
        assertTrue(at <= r, "the fix: a spider at 15 is within its R, so no pit");
        assertFalse(at <= MAIN_R, "main's R: a spider at 15 is beyond 12.6, so a pit was begun");
    }

    @Test
    void aBabyZombieIsFasterStill() {
        double r = PitClear.radius(0.345, 0.3);
        assertEquals(26.4, r, 0.1);
        assertTrue(r > PitClear.radius(0.3, 1.4), "faster than a spider");
    }
}
