package dev.kindred.core.survival;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** F-25c6k40: which mobs count toward the two a sealed passage takes. */
class SealsOnceTest {
    @Test
    void twoNewOnesAreSealedOff() {
        assertTrue(SealsOnce.seals(2, 0, 20, true, true));
        assertTrue(SealsOnce.seals(4, 2, 20, true, true), "Two new ones beside two old");
        assertFalse(SealsOnce.seals(1, 0, 20, true, true), "One alone is fought");
    }

    @Test
    void theSameTwoAreNot() {
        assertFalse(SealsOnce.seals(2, 2, 20, true, true));
        assertFalse(SealsOnce.seals(3, 3, 14, true, true));
    }

    @Test
    void oneOldWithOneNewIsNoSeal() {
        assertFalse(SealsOnce.seals(2, 1, 20, true, true));
        assertFalse(SealsOnce.seals(3, 2, 20, true, true));
    }

    @Test
    void hurtUnarmedOrWithoutAShieldAsBefore() {
        assertTrue(SealsOnce.seals(2, 2, 13.9f, true, true));
        assertTrue(SealsOnce.seals(2, 2, 20, false, true));
        assertTrue(SealsOnce.seals(2, 2, 20, true, false));
    }
}
