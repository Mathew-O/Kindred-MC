package dev.kindred.fabric;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** F-25c6k10: a way that led a look to a fight or a death is passed over for a while, and with all four so, no look. */
class FoodLookTest {
    @Test
    void aWayThatLedToTroubleIsPassedOverForAWhile() {
        var look = new FoodLook();
        assertEquals(Set.of(), look.passedOver(0));
        look.trouble(FoodLook.Way.EAST, 100);
        assertEquals(Set.of(FoodLook.Way.EAST), look.passedOver(100 + FoodLook.PASSED_OVER - 1));
        assertEquals(Set.of(), look.passedOver(100 + FoodLook.PASSED_OVER));
    }

    @Test
    void troubleAgainThatWayCountsFromThen() {
        var look = new FoodLook();
        look.trouble(FoodLook.Way.NORTH, 0);
        look.trouble(FoodLook.Way.NORTH, 5_000);
        assertEquals(Set.of(FoodLook.Way.NORTH), look.passedOver(FoodLook.PASSED_OVER + 1));
    }

    @Test
    void withEveryWayPassedOverItIsSpent() {
        var look = new FoodLook();
        for (var way : FoodLook.Way.values()) {
            assertFalse(look.spent(10));
            look.trouble(way, 10);
        }
        assertTrue(look.spent(10));
        assertFalse(look.spent(10 + FoodLook.PASSED_OVER), "not for good");
    }

    @Test
    void theWayIsByTheLongerSide() {
        assertEquals(FoodLook.Way.EAST, FoodLook.way(0, 0, 28, 3));
        assertEquals(FoodLook.Way.WEST, FoodLook.way(0, 0, -28, 3));
        assertEquals(FoodLook.Way.SOUTH, FoodLook.way(0, 0, 3, 28));
        assertEquals(FoodLook.Way.NORTH, FoodLook.way(0, 0, 3, -28));
    }
}
