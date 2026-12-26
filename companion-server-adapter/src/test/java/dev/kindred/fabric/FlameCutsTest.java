package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6i20: a fight cut for a flame at its feet is let off twenty times a spell. */
class FlameCutsTest {
    @Test
    void theTwentyFirstCutOfASpellCounts() {
        var cuts = new FlameCuts();
        for (int i = 0; i < FlameCuts.MOST; i++) assertTrue(cuts.letOff(1000 + i), "cut " + (i + 1));
        assertFalse(cuts.letOff(1020));
        assertFalse(cuts.letOff(1020 + FlameCuts.OVER), "still the same spell");
        assertEquals(22, cuts.cuts());
    }

    @Test
    void aHundredTicksWithoutACutEndASpell() {
        var cuts = new FlameCuts();
        for (int i = 0; i < 30; i++) cuts.letOff(i);
        assertTrue(cuts.letOff(29 + FlameCuts.OVER + 1));
        assertEquals(1, cuts.cuts());
    }
}
