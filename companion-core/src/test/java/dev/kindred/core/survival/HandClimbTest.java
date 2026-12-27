package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HandClimbTest {
    private static final String LOGS = "Climb toward the surface for logs";
    private static final String BY_HAND = LOGS + ": clear 1, 2, 3 by hand";
    private final HandClimb climb = new HandClimb();

    @Test
    void itsFirstBlockByHandIsToldAndNoOther() {
        assertFalse(climb.first(LOGS + ": step up", 10));
        assertFalse(climb.first(LOGS + ": clear 1, 2, 3", 20));
        assertTrue(climb.first(BY_HAND, 30));
        assertFalse(climb.first(BY_HAND, 31));
        assertFalse(climb.first(LOGS + ": step up", 200));
        assertFalse(climb.first(LOGS + ": clear 1, 3, 3 by hand", 210));
    }

    @Test
    void anotherStepBetweenIsStillTheSameClimb() {
        assertTrue(climb.first(BY_HAND, 0));
        assertFalse(climb.first("Fight zombie", 400));
        assertFalse(climb.first(null, 700));
        assertFalse(climb.first("Climb to find another way: clear 1, 2, 3 by hand", HandClimb.GAP));
    }

    @Test
    void aWhileWithoutAStepOfItIsAnotherClimb() {
        assertTrue(climb.first(BY_HAND, 0));
        assertTrue(climb.first(BY_HAND, HandClimb.GAP + 1));
    }

    @Test
    void aDeathEndsIt() {
        assertTrue(climb.first(BY_HAND, 0));
        climb.died();
        assertTrue(climb.first(BY_HAND, 100));
    }

    @Test
    void outFromUnderTheWaterIsNotItsFirstBlock() {
        assertFalse(climb.first(LOGS + ": out from under the water: clear 1, 2, 3 by hand", 0));
        assertTrue(climb.first(BY_HAND, 100));
    }

    @Test
    void workOtherThanAClimbIsNone() {
        assertFalse(climb.first("Tunnel for coal: clear 1, 2, 3 by hand", 0));
        assertFalse(climb.first(null, 1));
    }

    @Test
    void itsPurposeIsHowItsLabelBegins() { assertEquals(LOGS, HandClimb.purpose(BY_HAND)); }
}
