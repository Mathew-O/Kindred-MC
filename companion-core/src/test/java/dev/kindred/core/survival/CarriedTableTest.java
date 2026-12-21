package dev.kindred.core.survival;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c6q3: the carried table put down only when nothing else will make the craft. */
class CarriedTableTest {
    @Test
    void carriedWithNoneInReachAndNoCraftItIsPutDown() {
        assertTrue(CarriedTable.placeIt(false, false, 1));
    }

    @Test
    void aPlacedTableInReachSuppressesIt() {
        assertFalse(CarriedTable.placeIt(false, true, 1), "a table in reach: no second one put down");
        assertFalse(CarriedTable.placeIt(false, true, 3));
    }

    @Test
    void aCraftItCanStartOrNoneCarriedSuppressesIt() {
        assertFalse(CarriedTable.placeIt(true, false, 1), "a craft it can start");
        assertFalse(CarriedTable.placeIt(false, false, 0), "none carried");
    }
}
