package dev.kindred.core.route;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F-25c4eo3: by a step's own line, never on past its end. */
class LegLineTest {
    /** Where 101 Kindred stood: half in the channel's southern arm, its way east. */
    @Test
    void wellOffTheLineItIsNearlyStraightAcross() {
        assertEquals(0.485, LegLine.off(0, 0, 1, 0.7, 0.985), 1e-9);
        // North is 180 either way round, east -90.
        assertEquals(-162.8, LegLine.facing(0, 0, 1, 0, 0.7, 0.985), 0.1);
    }

    @Test
    void onTheLineItIsStraightOn() {
        assertEquals(-90, LegLine.facing(0, 0, 1, 0, 0.7, 0.5), 1e-3);
        assertEquals(90, LegLine.facing(0, 0, -1, 0, 0.3, 0.5), 1e-3);
        assertEquals(0, LegLine.facing(-3, -5, -3, -4, -2.5, -4.5), 1e-3);
        assertEquals(180, Math.abs(LegLine.facing(-3, -5, -3, -6, -2.5, -4.6)), 1e-3);
    }

    /** From the next block's middle on it gives no way at all: the ordinary walk brings it to rest there. */
    @Test
    void fromTheNextMiddleOnItLeadsNowhere() {
        assertTrue(Float.isFinite(LegLine.facing(0, 0, 1, 0, 1.49, 0.8)));
        assertTrue(Float.isNaN(LegLine.facing(0, 0, 1, 0, 1.5, 0.8)));
        assertTrue(Float.isNaN(LegLine.facing(0, 0, 1, 0, 1.9, 0.2)));
        assertTrue(Float.isNaN(LegLine.facing(0, 0, 0, -1, 0.5, -0.7)));
    }
}
