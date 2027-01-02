package dev.kindred.core.experience;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WantNeedsTest {
    @Test
    void theNeedsOfTheDesignsWorkedCases() {
        assertEquals(0.75, WantNeeds.food(10, 20, 12), 1e-9);
        assertEquals(0, WantNeeds.food(20, 20, 20), 1e-9);
        assertEquals(0.5, WantNeeds.food(20, 20, 7), 1e-9);
        assertEquals(0.5, WantNeeds.night(9000, false), 1e-9);
        assertEquals(1, WantNeeds.night(18000, false), 1e-9);
        assertEquals(0, WantNeeds.night(18000, true), 1e-9);
        assertEquals(0, WantNeeds.night(1000, false), 1e-9);
        assertEquals(0.3, WantNeeds.defence(false, false), 1e-9);
        assertEquals(0.7, WantNeeds.defence(false, true), 1e-9);
        assertEquals(0, WantNeeds.defence(true, true), 1e-9);
    }
}
