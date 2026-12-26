package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** E-40u: where the crossing line says a player's shield is. */
class CrossingShieldTest {
    @Test
    void aShieldInEitherHandIsInHandWhateverElseIsCarried() {
        assertEquals("in hand", CrossingShield.at(true, true));
    }

    @Test
    void oneCarriedAndNotHeldIsInTheBag() {
        assertEquals("in the bag", CrossingShield.at(false, true));
    }

    @Test
    void noneCarriedIsNone() {
        assertEquals("none", CrossingShield.at(false, false));
    }
}
