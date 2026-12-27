package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way back to the air a player last had, by its own swim (F-25c4et). */
class AirMemoryTest {
    private static final String WORLD = "minecraft:overworld";

    private static Cell cell(int x) { return new Cell(x, 61, 0); }

    @Test
    void knowsTheWayItSwamAndShortensItAsItComesBack() {
        var memory = new AirMemory();
        memory.at(WORLD, cell(0), true);
        for (int x = 1; x <= 6; x++) memory.at(WORLD, cell(x), false);
        assertEquals(6, memory.blocks());
        assertTrue(memory.swam(cell(4)));
        memory.at(WORLD, cell(5), false);
        memory.at(WORLD, cell(4), false);
        assertEquals(4, memory.blocks());
        assertFalse(memory.swam(cell(6)));
        memory.at(WORLD, cell(4), true);
        assertEquals(cell(4), memory.air().orElseThrow());
        assertEquals(0, memory.blocks());
    }

    @Test
    void movedOtherwiseThanBySwimmingItKnowsNoWayBack() {
        var memory = new AirMemory();
        memory.at(WORLD, cell(0), true);
        memory.at(WORLD, cell(9), false);
        assertTrue(memory.air().isEmpty());
        memory.at(WORLD, cell(9), true);
        memory.at("minecraft:the_nether", cell(9), false);
        assertTrue(memory.air().isEmpty());
        assertEquals(Integer.MAX_VALUE, memory.blocks());
    }

    @Test
    void aBreathReachesOnlySoFar() {
        assertTrue(AirMemory.reaches(300, 3, 0));
        assertTrue(AirMemory.reaches(300, 23, 0));
        assertFalse(AirMemory.reaches(300, 24, 0));
        assertFalse(AirMemory.reaches(300, 1, 375), "dirt by hand, afloat with the head under");
        assertTrue(AirMemory.reaches(300, 1, 75), "the same standing on the bottom");
        assertFalse(AirMemory.reaches(300, Integer.MAX_VALUE, 0), "no way known");
    }
}
